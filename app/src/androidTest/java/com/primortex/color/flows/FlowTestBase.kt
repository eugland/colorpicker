package com.primortex.color.flows

import android.app.LocaleManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.primortex.color.MainActivity
import com.google.firebase.analytics.FirebaseAnalytics
import com.primortex.color.data.enums.AppLanguage
import com.primortex.color.data.enums.ThemeMode
import com.primortex.color.ui.TestTags
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.rules.ExternalResource

/**
 * Base of the flow tests: the app opens on MainActivity with the starter data (one palette,
 * five colors in history and saved), the system theme, and an empty clipboard.
 *
 * All tests run in one app process, so the data is reset through the app's own services, not by
 * deleting files under a database that is open.
 */
abstract class FlowTestBase {
    protected val targetContext: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule(order = 0)
    val beforeLaunch = object : ExternalResource() {
        override fun before() = prepareTheAppForATest(targetContext)
    }

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    protected val seedService get() = composeRule.activity.seedService
    protected val picks get() = seedService.recentPicksService
    protected val palettes get() = seedService.paletteService

    @Before
    fun startFromTheStarterData() {
        val seedFlags = targetContext.getSharedPreferences("seed_flags", Context.MODE_PRIVATE)
        // The activity starts its own seed check when it is first composed. Let it run, and on the
        // first start of a clean install let its seed finish, so that it cannot seed a second time
        // after the flag is cleared below.
        composeRule.waitForIdle()
        composeRule.waitUntil(TIMEOUT_MS) { seedFlags.getBoolean("seeded_v2", false) }

        // A failed earlier test can leave another language or theme.
        val settings = composeRule.activity.settingsService
        if (settings.appLanguage.value != AppLanguage.SystemDefault) {
            onMain { settings.setAppLanguage(AppLanguage.SystemDefault) }
            val systemLanguage = phoneLocales[0].language
            composeRule.waitUntil(TIMEOUT_MS) {
                composeRule.activity.resources.configuration.locales[0].language == systemLanguage
            }
        }
        settings.setThemeMode(ThemeMode.SYSTEM)
        clearAllData()
        seedFlags.edit().putBoolean("seeded_v2", false).commit()
        runBlocking { seedService.seedOnInit() }
        composeRule.waitUntil(TIMEOUT_MS) {
            picks.saved.value.size == 5 && picks.history.value.size == 5 && palettes.palettes.value.size == 1
        }

        onMain { clipboard().clearPrimaryClip() }
        composeRule.waitForIdle()
    }

    private var giveBackTheIntent: (() -> Unit)? = null

    /** Gives [intent] to the open activity, as Android does with a new intent (`onNewIntent`). */
    protected fun deliverToOpenActivity(intent: Intent) {
        val activity = composeRule.activity
        val started = activity.intent
        // The app keeps the new intent (setIntent). The test rule finds its activity by the intent
        // it started it with, and cannot close it otherwise, so that intent is given back after.
        if (giveBackTheIntent == null) giveBackTheIntent = { onMain { activity.intent = started } }
        onMain { InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(activity, intent) }
    }

    @After
    fun giveBackTheStartIntent() {
        giveBackTheIntent?.invoke()
        giveBackTheIntent = null
    }

    /** Clears palettes, history and saved colors, and waits until they stay empty. */
    private fun clearAllData() {
        repeat(5) {
            picks.clear()
            picks.clearSaved()
            palettes.clear()
            composeRule.waitUntil(TIMEOUT_MS) { isEmpty() }
            // A write that was still on its way would show up now.
            Thread.sleep(300)
            if (isEmpty()) return
        }
        throw AssertionError("The app data did not stay empty")
    }

    private fun isEmpty() =
        picks.saved.value.isEmpty() && picks.history.value.isEmpty() && palettes.palettes.value.isEmpty()

    /**
     * The phone's own languages. From Android 13 the app's own language also changes
     * `Resources.getSystem()` in the app's process, so that cannot tell them.
     */
    protected val phoneLocales: LocaleList
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            targetContext.getSystemService(LocaleManager::class.java).systemLocales
        } else {
            Resources.getSystem().configuration.locales
        }

    /**
     * A text in the phone's language. Not from the app's context: while the app's own language
     * changes, that context can still be in the old one.
     */
    protected fun string(@StringRes id: Int, vararg args: Any): String {
        val config = Configuration(targetContext.resources.configuration)
            .apply { setLocales(phoneLocales) }
        return targetContext.createConfigurationContext(config).getString(id, *args)
    }

    protected fun clipboardText(): String? {
        var text: String? = null
        onMain { text = clipboard().primaryClip?.getItemAt(0)?.text?.toString() }
        return text
    }

    protected fun waitForClipboard(expected: String) {
        composeRule.waitUntil(TIMEOUT_MS) { clipboardText() == expected }
    }

    protected fun openPaletteTab() {
        waitForTag(TestTags.TAB_PALETTE).performClick()
        composeRule.waitForIdle()
    }

    /** Waits until there are more nodes with [text] than [before], for example when a sheet opens. */
    protected fun waitForMoreTexts(text: String, before: Int) {
        composeRule.waitUntil(TIMEOUT_MS) { countTexts(text) > before }
    }

    protected fun countTexts(text: String): Int =
        composeRule.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().size

    protected fun waitForTag(tag: String): SemanticsNodeInteraction {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        return composeRule.onNodeWithTag(tag, useUnmergedTree = true)
    }

    protected fun waitForDescription(description: String): SemanticsNodeInteraction {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
        }
        return composeRule.onNodeWithContentDescription(description)
    }

    protected fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = substring, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun clipboard() = targetContext.getSystemService(ClipboardManager::class.java)

    protected fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    companion object {
        const val TIMEOUT_MS = 10_000L

        /**
         * Before the activity starts: no Google Play rating request over the screen, and no
         * analytics events from test runs (debug builds on this branch still send them).
         */
        fun prepareTheAppForATest(context: Context) {
            context.getSharedPreferences("review_prompt", Context.MODE_PRIVATE)
                .edit().putBoolean("asked_v1", true).commit()
            FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(false)
        }
    }
}
