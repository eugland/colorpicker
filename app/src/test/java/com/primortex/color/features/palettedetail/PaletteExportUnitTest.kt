package com.primortex.color.features.palettedetail

import com.primortex.color.app.PickedColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The clipboard texts of Copy HEX, Copy CSS and Copy CSV on the palette details screen. */
class PaletteExportUnitTest {
    private val red = PickedColor(0xFFAA0000.toInt(), "Red")
    private val green = PickedColor(0xFF00BB00.toInt(), "Green")

    @Test
    fun hexList_joinsTheCodesWithCommas() {
        assertEquals("#AA0000, #00BB00", PaletteExport.hexList(listOf(red, green)))
    }

    @Test
    fun css_namesTheColorsInOrder() {
        assertEquals(
            ":root {\n    --color-1: #AA0000;\n    --color-2: #00BB00;\n}",
            PaletteExport.css(listOf(red, green))
        )
    }

    @Test
    fun css_countsPastNine() {
        val colors = (1..11).map { PickedColor(0xFF000000.toInt() or it, "C$it") }

        val css = PaletteExport.css(colors)

        assertTrue(css.contains("    --color-10: #00000A;\n"))
        assertTrue(css.contains("    --color-11: #00000B;\n"))
    }

    @Test
    fun csv_hasAHeaderAndOneLinePerColor() {
        assertEquals(
            "name,hex,r,g,b\n\"Red\",#AA0000,170,0,0\n\"Green\",#00BB00,0,187,0",
            PaletteExport.csv(listOf(red, green))
        )
    }

    @Test
    fun csv_keepsCommasInNames_andDoublesQuotes() {
        val tricky = PickedColor(0xFF102030.toInt(), "Say \"hi\", ok")

        assertEquals(
            "name,hex,r,g,b\n\"Say \"\"hi\"\", ok\",#102030,16,32,48",
            PaletteExport.csv(listOf(tricky))
        )
    }

    @Test
    fun theAlphaOfAColor_isNotExported() {
        val halfRed = PickedColor(0x80AA0000.toInt(), "Half red")

        assertEquals("#AA0000", PaletteExport.hexList(listOf(halfRed)))
        assertEquals("name,hex,r,g,b\n\"Half red\",#AA0000,170,0,0", PaletteExport.csv(listOf(halfRed)))
    }

    @Test
    fun anEmptyPalette_givesEmptyButValidTexts() {
        assertEquals("", PaletteExport.hexList(emptyList()))
        assertEquals(":root {\n}", PaletteExport.css(emptyList()))
        assertEquals("name,hex,r,g,b", PaletteExport.csv(emptyList()))
    }
}
