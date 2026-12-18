package com.primortex.color.features.swatchlist

import android.content.Context
import androidx.room.Room
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.PickedColor
import com.primortex.color.data.enums.SwatchListType
import com.primortex.color.service.AppDatabase
import com.primortex.color.service.ColorSeed
import com.primortex.color.service.ColorService
import com.primortex.color.service.RecentPicksService
import com.primortex.color.testing.NoAnalytics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

/** The full list of recent or saved colors: switching lists, search, delete all, open a color. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class SwatchListViewModelUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    // German names on screen, English names for search.
    private val colorService = ColorService(
        colors = listOf(ColorSeed(name = "Karminrot", hex = "#DC143C"), ColorSeed(name = "Himmelblau", hex = "#87CEEB")),
        english = listOf(ColorSeed(name = "Crimson", hex = "#DC143C"), ColorSeed(name = "Sky blue", hex = "#87CEEB"))
    )
    private val crimson = PickedColor(0xFFDC143C.toInt(), "Karminrot")
    private val sky = PickedColor(0xFF87CEEB.toInt(), "Himmelblau")

    private lateinit var picks: RecentPicksService
    private lateinit var vm: SwatchListViewModel
    private val effects = CopyOnWriteArrayList<SwatchListEffect>()
    private val jobs = mutableListOf<Job>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        picks = RecentPicksService(context, AnalyticsTracker(NoAnalytics), colorService, db)
        vm = SwatchListViewModel(picks, colorService)
        val scope = CoroutineScope(Dispatchers.Unconfined)
        jobs += scope.launch { vm.uiState.collect { } }
        jobs += scope.launch { vm.effects.collect { effects += it } }

        picks.addPick(sky, source = "unit")
        picks.addPick(crimson, source = "unit")
        picks.addSaved(sky)
        waitUntil { vm.uiState.value.picks == listOf(crimson, sky) && picks.saved.value == listOf(sky) }
    }

    @After
    fun tearDown() {
        jobs.forEach { it.cancel() }
        Dispatchers.resetMain()
    }

    @Test
    fun recentIsShownFirst_andSavedAfterSwitching() {
        assertEquals(SwatchListType.RECENT, vm.uiState.value.type)
        assertEquals(listOf(crimson, sky), vm.uiState.value.filtered)

        vm.onAction(SwatchListUiAction.BindType(SwatchListType.SAVED))

        assertEquals(SwatchListType.SAVED, vm.uiState.value.type)
        assertEquals(listOf(sky), vm.uiState.value.picks)
    }

    @Test
    fun search_findsTheShownName_theEnglishName_andTheHexCode_ignoringCaseAndSpaces() {
        vm.onAction(SwatchListUiAction.QueryChanged("  KARMIN "))
        assertEquals(listOf(crimson), vm.uiState.value.filtered)

        vm.onAction(SwatchListUiAction.QueryChanged("crim"))
        assertEquals(listOf(crimson), vm.uiState.value.filtered)

        vm.onAction(SwatchListUiAction.QueryChanged("#87ce"))
        assertEquals(listOf(sky), vm.uiState.value.filtered)
        assertEquals("#87ce", vm.uiState.value.query)
        assertEquals(listOf(crimson, sky), vm.uiState.value.picks)

        vm.onAction(SwatchListUiAction.QueryChanged("violet"))
        assertEquals(emptyList<PickedColor>(), vm.uiState.value.filtered)
    }

    @Test
    fun clearingTheSearch_showsEverythingAgain() {
        vm.onAction(SwatchListUiAction.QueryChanged("crim"))

        vm.onAction(SwatchListUiAction.ClearQuery)

        assertEquals("", vm.uiState.value.query)
        assertEquals(listOf(crimson, sky), vm.uiState.value.filtered)
    }

    @Test
    fun theSearch_staysWhenSwitchingLists() {
        vm.onAction(SwatchListUiAction.QueryChanged("blau"))

        vm.onAction(SwatchListUiAction.BindType(SwatchListType.SAVED))

        assertEquals(listOf(sky), vm.uiState.value.filtered)
    }

    @Test
    fun deleteAll_inRecent_clearsOnlyTheHistory() {
        vm.onAction(SwatchListUiAction.DeleteAll)

        waitUntil { vm.uiState.value.picks.isEmpty() }
        assertEquals(listOf(sky), picks.saved.value)
    }

    @Test
    fun deleteAll_inSaved_clearsOnlyTheSavedColors() {
        vm.onAction(SwatchListUiAction.BindType(SwatchListType.SAVED))

        vm.onAction(SwatchListUiAction.DeleteAll)

        waitUntil { vm.uiState.value.picks.isEmpty() && picks.saved.value.isEmpty() }
        assertEquals(listOf(crimson, sky), picks.history.value)
    }

    @Test
    fun openingAColor_sendsItToTheScreen() {
        vm.onAction(SwatchListUiAction.OpenColorDetail(sky))

        assertEquals(listOf<SwatchListEffect>(SwatchListEffect.OpenColorDetail(sky)), effects.toList())
    }

    private fun waitUntil(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) throw AssertionError("Timed out waiting for condition")
            Thread.sleep(25)
        }
    }
}
