package com.primortex.color.flows

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.primortex.color.R
import com.primortex.color.ui.TestTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** A saved color from the palette tab: the sheet, Copy HEX, the details screen, unsave, save, Back. */
@RunWith(AndroidJUnit4::class)
class SavedColorFlowTest : FlowTestBase() {
    private val hex = "#A9D6E5"
    private val argb = 0xFFA9D6E5.toInt()

    @Test
    fun savedColor_sheetCopyDetailsUnsaveSaveBack() {
        openPaletteTab()
        val name = picks.saved.value.first { it.argb == argb }.name
        // The recent colors card shows the newest color too; the sheet adds a second copy.
        val namesBefore = countTexts(name)
        val codesBefore = countTexts("‎$hex")
        waitForTag(TestTags.SWATCH_PREFIX + hex).performClick()

        // The sheet: the name, and the code shown left to right.
        waitForTag(TestTags.COLOR_DETAILS_SHOW_MORE_BUTTON)
        waitForMoreTexts(name, namesBefore)
        waitForMoreTexts("‎$hex", codesBefore)

        waitForDescription(string(R.string.copy_hex)).performClick()
        waitForClipboard(hex)

        composeRule.onNodeWithTag(TestTags.COLOR_DETAILS_SHOW_MORE_BUTTON).performClick()

        // The details screen: the color is saved.
        waitForDescription(string(R.string.saved)).performClick()
        waitForDescription(string(R.string.save))
        composeRule.waitUntil(TIMEOUT_MS) { picks.saved.value.none { it.argb == argb } }

        waitForDescription(string(R.string.save)).performClick()
        waitForDescription(string(R.string.saved))
        composeRule.waitUntil(TIMEOUT_MS) { picks.saved.value.any { it.argb == argb } }
        // Saving again puts the color first.
        assertEquals(argb, picks.saved.value.first().argb)

        waitForDescription(string(R.string.back)).performClick()

        waitForText(string(R.string.saved_colors))
        composeRule.onNodeWithTag(TestTags.SWATCH_PREFIX + hex, useUnmergedTree = true).assertIsDisplayed()
        assertTrue(clipboardText() == hex)
        assertFalse(clipboardText()!!.contains('‎'))
    }
}
