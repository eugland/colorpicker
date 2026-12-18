package com.primortex.color.features.palette

import com.primortex.color.app.PickedColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The color search box: what is read as a code and what as a name. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class ColorQueryResolverUnitTest {
    private val names = mutableListOf<String>()

    private fun search(query: String, limit: Int = 10, byName: List<PickedColor> = emptyList()) =
        ColorQueryResolver.search(
            query = query,
            limit = limit,
            nearestName = { argb -> "near %06X".format(argb and 0xFFFFFF) },
            searchByName = { q, _ -> names += q; byName }
        )

    private fun argbs(result: List<PickedColor>) = result.map { "#%08X".format(it.argb) }

    @Test
    fun sixDigits_withOrWithoutHash_areOneColor_withItsNearestName() {
        val result = search("#7c3aed")
        assertEquals(listOf("#FF7C3AED"), argbs(result))
        assertEquals("near 7C3AED", result.single().name)
        assertEquals(listOf("#FF7C3AED"), argbs(search("7C3AED")))
        assertTrue("a code with a digit is not a name search", names.isEmpty())
    }

    @Test
    fun threeDigits_areExpanded_likeCss() {
        assertEquals(listOf("#FFFFFFFF"), argbs(search("#fff")))
        assertEquals(listOf("#FFAABBCC"), argbs(search("#abc")))
        assertEquals(listOf("#FF112233"), argbs(search("123")))
    }

    @Test
    fun threeLetters_withoutHash_findTheExpandedColorToo() {
        assertEquals(listOf("#FFFFFFFF"), argbs(search("fff")))
    }

    @Test
    fun aWordOfTheLettersAToF_withoutHash_stillFindsNames_thenTheCode() {
        val decadeBlue = PickedColor(argb = 0xFF1E90FF.toInt(), name = "Decade blue")
        val result = search("decade", byName = listOf(decadeBlue))
        assertEquals(listOf("decade"), names)
        assertEquals(listOf("#FF1E90FF", "#FFDECADE"), argbs(result))
    }

    @Test
    fun aWordWithAHash_isOnlyACode() {
        assertEquals(listOf("#FFDECADE"), argbs(search("#decade")))
        assertTrue(names.isEmpty())
    }

    @Test
    fun theLimit_countsTheCodeToo() {
        val many = (1..5).map { PickedColor(argb = 0xFF000000.toInt() or it, name = "Accede $it") }
        val result = search("accede", limit = 3, byName = many)
        assertEquals(3, result.size)
        assertEquals("#FFACCEDE", argbs(result).last())
    }

    @Test
    fun eightDigits_areReadAsAlphaFirst() {
        // Android's order, #AARRGGBB: the alpha is dropped and the color is opaque.
        assertEquals(listOf("#FFFF0000"), argbs(search("#80FF0000")))
    }

    @Test
    fun otherText_isANameSearch_andBlankFindsNothing() {
        search("  red ")
        assertEquals(listOf("red"), names)
        assertTrue(search("   ").isEmpty())
        // Not a code: wrong length, or a letter after f.
        search("#ffff")
        search("ffg")
        assertEquals(listOf("red", "#ffff", "ffg"), names)
    }
}
