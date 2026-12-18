package com.primortex.color.flows

import android.content.res.Configuration
import android.util.LayoutDirection
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.primortex.color.R
import com.primortex.color.data.enums.AppLanguage
import com.primortex.color.ui.TestTags
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/** In Arabic the code is shown left to right (with U+200E) and copied without the mark. */
@RunWith(AndroidJUnit4::class)
class RightToLeftFlowTest : FlowTestBase() {
    private val hex = "#A9D6E5"

    @After
    fun backToTheSystemLanguage() {
        val settings = composeRule.activity.settingsService
        onMain { settings.setAppLanguage(AppLanguage.SystemDefault) }
    }

    @Test
    fun theCode_readsLeftToRight_andIsCopiedWithoutTheMark() {
        val settings = composeRule.activity.settingsService
        onMain { settings.setAppLanguage(AppLanguage.entries.first { it.languageTag == "ar" }) }
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.activity.resources.configuration.layoutDirection == LayoutDirection.RTL
        }

        openPaletteTab()
        val codesBefore = countTexts("‎$hex")
        waitForTag(TestTags.SWATCH_PREFIX + hex).performClick()
        waitForTag(TestTags.COLOR_DETAILS_SHOW_MORE_BUTTON)
        waitForMoreTexts("‎$hex", codesBefore)

        waitForDescription(arabic(R.string.copy_hex)).performClick()
        waitForClipboard(hex)

        composeRule.onNodeWithTag(TestTags.COLOR_DETAILS_SHOW_MORE_BUTTON).performClick()
        waitForDescription(arabic(R.string.saved))
        waitForText("‎$hex")
        assertEquals(hex, clipboardText())
    }

    private fun arabic(id: Int): String {
        val config = Configuration(targetContext.resources.configuration).apply { setLocale(Locale.forLanguageTag("ar")) }
        return targetContext.createConfigurationContext(config).getString(id)
    }
}
