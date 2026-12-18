package com.primortex.color.flows

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.primortex.color.R
import com.primortex.color.features.palettedetail.PaletteExport
import com.primortex.color.ui.TestTags
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The starter palette: Copy HEX, Copy CSS and Copy CSV, then a new name that the list shows. */
@RunWith(AndroidJUnit4::class)
class PaletteDetailFlowTest : FlowTestBase() {

    @Test
    fun copyMenu_putsTheThreeFormatsOnTheClipboard() {
        val colors = palettes.palettes.value.single().colors
        assertEquals("#A9D6E5, #B8D8BA, #FFB5A7, #FFD6A5, #FFF8F0", PaletteExport.hexList(colors))
        openStarterPalette()

        copyFromMenu(R.string.copy_all_hex)
        waitForClipboard(PaletteExport.hexList(colors))

        copyFromMenu(R.string.export_css)
        waitForClipboard(
            ":root {\n" +
                "    --color-1: #A9D6E5;\n    --color-2: #B8D8BA;\n    --color-3: #FFB5A7;\n" +
                "    --color-4: #FFD6A5;\n    --color-5: #FFF8F0;\n}"
        )

        copyFromMenu(R.string.export_csv)
        // The names come from the color catalog in the phone's language.
        val n = colors.map { it.name.replace("\"", "\"\"") }
        waitForClipboard(
            "name,hex,r,g,b\n" +
                "\"${n[0]}\",#A9D6E5,169,214,229\n\"${n[1]}\",#B8D8BA,184,216,186\n" +
                "\"${n[2]}\",#FFB5A7,255,181,167\n\"${n[3]}\",#FFD6A5,255,214,165\n" +
                "\"${n[4]}\",#FFF8F0,255,248,240"
        )
    }

    @Test
    fun aNewName_isSaved_andShownInTheList() {
        openStarterPalette()

        waitForDescription(string(R.string.edit_palette)).performClick()
        composeRule.onNode(hasSetTextAction() and hasText(string(R.string.palette_name), substring = true))
            .performTextReplacement("Beach day")
        composeRule.onNodeWithText(string(R.string.save_changes)).performClick()

        composeRule.waitUntil(TIMEOUT_MS) { palettes.palettes.value.single().name == "Beach day" }
        waitForDescription(string(R.string.back)).performClick()
        waitForText("Beach day")
    }

    private fun openStarterPalette() {
        openPaletteTab()
        waitForTag("${TestTags.PALETTE_SAVED_CARD_PREFIX}0").performClick()
        waitForDescription(string(R.string.copy))
    }

    private fun copyFromMenu(label: Int) {
        waitForDescription(string(R.string.copy)).performClick()
        waitForText(string(label))
        composeRule.onNodeWithText(string(label)).performClick()
    }
}
