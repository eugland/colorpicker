package com.primortex.color.flows

import android.content.Intent
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.primortex.color.MainActivity
import com.primortex.color.service.argbToHex
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Wide windows (840 dp and more, for example a 10-inch tablet in landscape): the saved colors
 * show the details of the chosen color beside the list, and Ctrl+C copies its HEX.
 * Skipped on narrower screens.
 */
@RunWith(AndroidJUnit4::class)
class TabletFlowTest : FlowTestBase() {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Before
    fun onlyOnWideScreens() {
        assumeTrue(
            "needs a window of 840 dp or more",
            targetContext.resources.configuration.screenWidthDp >= 840
        )
    }

    @Test
    fun savedColors_showTheChosenColorBesideTheList_andCtrlCCopiesIt() {
        // The launcher shortcut "Saved colors", delivered to the open app.
        val shortcut = Intent("com.primortex.color.action.SAVED_COLORS")
            .setClass(targetContext, MainActivity::class.java)
        deliverToOpenActivity(shortcut)

        // The list shows the names; the pane beside it shows the code of one color.
        val saved = picks.saved.value
        val codes = saved.map { "‎" + argbToHex(it.argb) }
        composeRule.waitUntil(TIMEOUT_MS) { codes.count { countTexts(it) > 0 } == 1 }
        val shown = codes.indexOfFirst { countTexts(it) > 0 }

        // Another color: the pane changes to it, and stays one pane.
        val other = saved[(shown + 1) % saved.size]
        // A real tap, as a finger or a mouse does, not only the click action.
        composeRule.onAllNodesWithText(other.name).onFirst().performTouchInput { click() }
        val otherCode = "‎" + argbToHex(other.argb)
        composeRule.waitUntil(TIMEOUT_MS) { countTexts(otherCode) > 0 && countTexts(codes[shown]) == 0 }

        pressCtrlC()
        waitForClipboard(argbToHex(other.argb))
    }

    private fun pressCtrlC() {
        val now = SystemClock.uptimeMillis()
        val meta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        instrumentation.sendKeySync(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_C, 0, meta))
        instrumentation.sendKeySync(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_C, 0, meta))
    }
}
