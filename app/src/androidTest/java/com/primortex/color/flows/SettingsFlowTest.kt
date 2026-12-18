package com.primortex.color.flows

import android.content.res.Configuration
import android.os.Build
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.runner.lifecycle.ActivityLifecycleCallback
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.primortex.color.MainActivity
import com.primortex.color.R
import com.primortex.color.data.enums.AppLanguage
import com.primortex.color.data.enums.ThemeMode
import com.primortex.color.ui.TestTags
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/** Settings: the theme stays after the screen is rebuilt; the language changes the texts and back. */
@RunWith(AndroidJUnit4::class)
class SettingsFlowTest : FlowTestBase() {

    @After
    fun backToTheSystemSettings() {
        val settings = composeRule.activity.settingsService
        settings.setThemeMode(ThemeMode.SYSTEM)
        if (settings.appLanguage.value != AppLanguage.SystemDefault) {
            onMain { settings.setAppLanguage(AppLanguage.SystemDefault) }
        }
    }

    @Test
    fun aChosenTheme_staysAfterTheActivityIsRecreated() {
        openSettings()
        composeRule.onNodeWithText(string(R.string.theme)).performClick()
        waitForText(string(R.string.theme_light))
        // Light first, so the dark check below cannot pass because the phone itself is dark.
        composeRule.onNodeWithText(string(R.string.theme_light)).performClick()
        composeRule.waitUntil(TIMEOUT_MS) { composeRule.activity.settingsService.themeMode.value == ThemeMode.LIGHT }
        composeRule.waitForIdle()
        assertTrue("screen brightness ${screenBrightness()}", screenBrightness() > 0.65)

        composeRule.onNodeWithText(string(R.string.theme_dark)).performClick()
        composeRule.waitUntil(TIMEOUT_MS) { composeRule.activity.settingsService.themeMode.value == ThemeMode.DARK }

        composeRule.activityRule.scenario.recreate()

        waitForText(string(R.string.theme_dark))
        // The app draws its own dark colors; the screen is mostly dark.
        assertTrue("screen brightness ${screenBrightness()}", screenBrightness() < 0.35)
    }

    /** Mean brightness of the screen from 0 (black) to 1 (white). */
    private fun screenBrightness(): Double {
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        var sum = 0.0
        var count = 0
        for (x in 0 until pixels.width step 16) {
            for (y in 0 until pixels.height step 16) {
                sum += pixels[x, y].luminance()
                count++
            }
        }
        return sum / count
    }

    @Test
    fun spanish_changesTheTitles_andSystemDefault_bringsEnglishBack() {
        // On a Spanish phone nothing would change, and the test could not fail.
        assumeFalse("the phone is in Spanish", phoneLocales[0].language == "es")
        openSettings()
        composeRule.onNodeWithText(string(R.string.language)).performClick()
        waitForText(string(R.string.language_spanish))
        composeRule.onNodeWithText(string(R.string.language_spanish)).performClick()

        // The list is now in Spanish.
        waitForText(spanishString(R.string.language_system_default))
        composeRule.onNodeWithText(spanishString(R.string.language_system_default)).performClick()

        // The activity is rebuilt in the phone's language; then the list shows its texts again
        // ("Español" is shown in every language, so the check uses another text).
        val phoneLanguage = phoneLocales[0].language
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.activity.resources.configuration.locales[0].language == phoneLanguage
        }
        waitForText(string(R.string.language_system_default))
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.activity.settingsService.appLanguage.value == AppLanguage.SystemDefault
        }
    }

    @Test
    fun aLanguageChange_rebuildsTheScreenOnce() {
        // From Android 13 the system rebuilds the activity when the app's language changes.
        assumeTrue("Android 13 or later", Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        assumeFalse("the phone is in Spanish", phoneLocales[0].language == "es")
        val created = AtomicInteger()
        val counter = ActivityLifecycleCallback { activity, stage ->
            if (activity is MainActivity && stage == Stage.CREATED) created.incrementAndGet()
        }
        ActivityLifecycleMonitorRegistry.getInstance().addLifecycleCallback(counter)
        try {
            openSettings()
            composeRule.onNodeWithText(string(R.string.language)).performClick()
            waitForText(string(R.string.language_spanish))
            composeRule.onNodeWithText(string(R.string.language_spanish)).performClick()

            composeRule.waitUntil(TIMEOUT_MS) {
                composeRule.activity.resources.configuration.locales[0].language == "es"
            }
            waitForText(spanishString(R.string.language_system_default))
            // Long enough for a further rebuild to show.
            Thread.sleep(1_500)
            assertEquals(1, created.get())
        } finally {
            ActivityLifecycleMonitorRegistry.getInstance().removeLifecycleCallback(counter)
        }
    }

    private fun openSettings() {
        openPaletteTab()
        waitForTag(TestTags.SHELF_SETTINGS_BUTTON).performClick()
        waitForText(string(R.string.theme))
    }

    private fun spanishString(id: Int): String {
        val config = Configuration(targetContext.resources.configuration).apply { setLocale(Locale.forLanguageTag("es")) }
        return targetContext.createConfigurationContext(config).getString(id)
    }
}
