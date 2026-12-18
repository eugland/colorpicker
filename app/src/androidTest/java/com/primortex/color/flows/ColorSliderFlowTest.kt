package com.primortex.color.flows

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.primortex.color.ui.TestTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The color slider's value chips copy the text they show, and the color goes to the history. */
@RunWith(AndroidJUnit4::class)
class ColorSliderFlowTest : FlowTestBase() {
    // The color the slider starts with.
    private val startArgb = 0xFF7C3AED.toInt()

    @Test
    fun eachChip_copiesItsText_andAddsTheColorToTheHistory() {
        waitForTag(TestTags.TAB_CAMERA).performClick()
        waitForTag(TestTags.CAMERA_COLOR_SLIDER_CARD).performClick()

        val copied = listOf("RGB ", "CMYK ", "HSL ", "HSV ").map { prefix ->
            waitForText(prefix, substring = true)
            val chip = composeRule.onAllNodesWithText(prefix, substring = true).onFirst()
            val shown = chip.performScrollTo().fetchSemanticsNode().config[SemanticsProperties.Text].joinToString("")
            chip.performClick()
            waitForClipboard(shown)
            shown
        }

        assertEquals("RGB 124, 58, 237", copied[0])
        assertTrue(copied[1], Regex("""CMYK \d+%, \d+%, \d+%, \d+%""").matches(copied[1]))
        assertTrue(copied[2], Regex("""HSL \d+°, \d+%, \d+%""").matches(copied[2]))
        assertTrue(copied[3], Regex("""HSV \d+°, \d+%, \d+%""").matches(copied[3]))
        composeRule.waitUntil(TIMEOUT_MS) { picks.history.value.firstOrNull()?.argb == startArgb }
    }
}
