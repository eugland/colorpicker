package com.primortex.color.features.palette

import android.content.Context
import androidx.room.Room
import com.primortex.color.analytics.AnalyticsClient
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.PickedColor
import com.primortex.color.i18n.AppStrings
import com.primortex.color.service.AppDatabase
import com.primortex.color.service.ColorDetailsService
import com.primortex.color.service.ColorSeed
import com.primortex.color.service.ColorService
import com.primortex.color.service.PaletteSelectionStore
import com.primortex.color.service.PaletteService
import com.primortex.color.service.RecentPicksService
import com.primortex.color.testing.NoAnalytics
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

/** The palette tab and the palette list: selection, clearing and the color search. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class PaletteViewModelsUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val colorService = ColorService(
        colors = listOf(
            ColorSeed(name = "Red", hex = "#FF0000"),
            ColorSeed(name = "Dark red", hex = "#8B0000"),
            ColorSeed(name = "Indian red", hex = "#CD5C5C"),
            ColorSeed(name = "Blue", hex = "#0000FF")
        ),
        english = listOf(ColorSeed(name = "Crimson", hex = "#DC143C"))
    )
    private val picked = CopyOnWriteArrayList<String>()
    private val red = PickedColor(0xFFFF0000.toInt(), "Red")
    private val selection = PaletteSelectionStore()
    private lateinit var picks: RecentPicksService
    private lateinit var palettes: PaletteService
    private lateinit var tab: PaletteViewModel
    private lateinit var list: PaletteListViewModel

    @Before
    fun setUp() {
        AppStrings.init(context)
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        picks = RecentPicksService(context, AnalyticsTracker(PickRecorder(picked)), colorService, db)
        palettes = PaletteService(context, AnalyticsTracker(NoAnalytics), colorService, db)
        tab = PaletteViewModel(colorService, palettes, picks, ColorDetailsService(colorService), selection)
        list = PaletteListViewModel(palettes, selection)
    }

    @Test
    fun bothScreens_showTheSavedPalettes_andSelectingOne_storesIt() {
        val first = palettes.create(name = "First", colors = listOf(red))
        val second = palettes.create(name = "Second", colors = listOf(PickedColor(0xFF0000FF.toInt(), "Blue")))
        waitUntil { palettes.palettes.value.size == 2 }

        assertEquals(palettes.palettes.value, tab.savedPalettes.value)
        assertEquals(palettes.palettes.value, list.savedPalettes.value)

        tab.selectPalette(first)
        assertSame(first, selection.selected.value)
        list.selectPalette(second)
        assertSame(second, selection.selected.value)
    }

    @Test
    fun clearing_fromEitherScreen_removesAllPalettes() {
        palettes.create(name = "A", colors = listOf(red))
        waitUntil { palettes.palettes.value.size == 1 }
        tab.clearPalettes()
        waitUntil { palettes.palettes.value.isEmpty() }

        palettes.create(name = "B", colors = listOf(red))
        waitUntil { palettes.palettes.value.size == 1 }
        list.clearPalettes()
        waitUntil { palettes.palettes.value.isEmpty() }
    }

    @Test
    fun theTab_showsHistoryAndSavedColors() {
        picks.addPick(red, source = "unit")
        picks.addSaved(red)

        waitUntil { tab.recents.value == listOf(red) && tab.savedColors.value == listOf(red) }
    }

    @Test
    fun aSearchPick_goesToTheHistory_asAPickFromTheSearch() {
        tab.addSearchPick(red)

        waitUntil { picks.history.value == listOf(red) }
        assertEquals(listOf("palette_search"), picked.toList())
    }

    @Test
    fun search_aHexCode_givesThatColorWithTheNearestName() = runBlocking {
        val expected = listOf(PickedColor(0xFFFE0101.toInt(), "Red"))

        assertEquals(expected, tab.searchSuggestions("#FE0101"))
        assertEquals(expected, tab.searchSuggestions("fe0101"))
        assertEquals(expected, tab.searchSuggestions("  #fE0101  "))
    }

    @Test
    fun search_anEightDigitCode_readsItAsAlphaRedGreenBlue_andDropsTheAlpha() = runBlocking {
        assertEquals(listOf(PickedColor(0xFF0000FF.toInt(), "Blue")), tab.searchSuggestions("#800000FF"))
    }

    @Test
    fun search_aName_findsCatalogColors_startsWithFirst_upToTheLimit() = runBlocking {
        assertEquals(listOf("Red", "Dark red", "Indian red"), tab.searchSuggestions("red").map { it.name })
        assertEquals(listOf("Red", "Dark red"), tab.searchSuggestions("red", limit = 2).map { it.name })
    }

    @Test
    fun search_findsEnglishNames_afterTheNamesInTheAppLanguage() = runBlocking {
        assertEquals(listOf(PickedColor(0xFFDC143C.toInt(), "Crimson")), tab.searchSuggestions("crims"))
    }

    @Test
    fun search_somethingThatIsNotAHexCode_isSearchedAsAName() = runBlocking {
        // Wrong length or a letter after f: not a code.
        assertTrue(tab.searchSuggestions("#FF00").isEmpty())
        assertTrue(tab.searchSuggestions("#GG0000").isEmpty())
        assertEquals(listOf("Blue"), tab.searchSuggestions("blu").map { it.name })
    }

    @Test
    fun search_anEmptyQuery_givesNothing() = runBlocking {
        assertTrue(tab.searchSuggestions("").isEmpty())
        assertTrue(tab.searchSuggestions("   ").isEmpty())
    }

    @Test
    fun details_forAColor() {
        assertEquals("#CD5C5C", tab.detailsFor(0xFFCD5C5C.toInt()).hex)
        assertEquals("Indian red", tab.detailsFor(0xFFCD5C5C.toInt()).name)
    }

    /** Records the source of each color pick; everything else is ignored. */
    private class PickRecorder(private val sources: MutableList<String>) : AnalyticsClient by NoAnalytics {
        override fun logColorPicked(pick: PickedColor, source: String) {
            sources += source
        }
    }

    private fun waitUntil(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) throw AssertionError("Timed out waiting for condition")
            Thread.sleep(25)
        }
    }
}
