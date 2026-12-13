package com.primortex.color.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.runBlocking
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ColorCatalogServicesUnitTest {
    private val context = RuntimeEnvironment.getApplication()
    private val importService = ColorCatalogImportService()

    @Test
    fun importService_loadsDefaultCatalog_whenNoOverride() {
        val seeds = importService.loadLocaleSeeds(context, null)
        assertEquals(1013, seeds.size)
    }

    @Test
    fun importService_loadsLocaleSpecificCatalog_whenOverrideProvided() {
        val jaSeeds = importService.loadLocaleSeeds(context, "ja")
        assertEquals(143, jaSeeds.size)
    }

    @Test
    fun translatedCatalogs_haveTheSame150Colors_withNamesInTheLanguage() {
        val languages = "bn cs da de el es fi fil fr hi hu in it iw ko ms nb nl pl pt ro ru sv th tr uk ur vi".split(" ")
        val otherScript = setOf("bn", "el", "hi", "iw", "ko", "ru", "th", "uk", "ur")
        val english = importService.loadLocaleSeeds(context, "en")
        val englishHex = english.map { it.hex.uppercase() }.toSet()
        val germanHex = importService.loadLocaleSeeds(context, "de").map { it.hex }.toSet()
        assertEquals(1013, english.size)

        languages.forEach { language ->
            val seeds = importService.loadLocaleSeeds(context, language)
            assertEquals(language, 150, seeds.size)
            assertEquals(language, 150, seeds.map { it.name.lowercase() }.toSet().size)
            assertEquals(language, germanHex, seeds.map { it.hex }.toSet())
            assertTrue(language, englishHex.containsAll(germanHex))
            if (language in otherScript) {
                val latin = seeds.filter { seed -> seed.name.any { it in 'a'..'z' || it in 'A'..'Z' } }
                assertTrue("$language: ${latin.map { it.name }}", latin.isEmpty())
            }
        }
    }

    @Test
    fun coordinator_keepsTheEnglishCatalog_forSearchInAnotherLanguage() {
        val colorService = ColorService(emptyList())
        val coordinator = ColorCatalogCoordinator(ColorCatalogRepository(context, importService), colorService)

        runBlocking {
            coordinator.loadNow("de")
        }

        assertEquals("Rot", colorService.nameFromArgb(0xFFFF0000.toInt()))
        assertEquals(listOf("Burnt Sienna"), colorService.search("burnt sienna").map { it.name })
        assertEquals("Rot", colorService.search("rot").first().name)
    }

    @Test
    fun coordinator_appliesLoadedCatalog_toColorService() {
        val repository = ColorCatalogRepository(context, importService)
        val colorService = ColorService(emptyList())
        val coordinator = ColorCatalogCoordinator(repository, colorService)

        runBlocking {
            coordinator.loadNow("zh")
        }

        val all = colorService.allColors()
        assertFalse(all.isEmpty())
        assertEquals(165, all.size)
    }
}
