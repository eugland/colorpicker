package com.primortex.color.features.photopick

import android.content.Context
import androidx.room.Room
import com.primortex.color.R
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

/** Picking colors from a photo: the sampled color, freeze, details, the draft palette and saving it. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class PhotoPickViewModelUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val colorService = ColorService(
        listOf(
            ColorSeed(name = "Red", hex = "#FF0000"),
            ColorSeed(name = "Green", hex = "#00FF00"),
            ColorSeed(name = "Blue", hex = "#0000FF")
        )
    )
    private val red = PickedColor(0xFFFF0000.toInt(), "Red")
    private val blue = PickedColor(0xFF0000FF.toInt(), "Blue")
    private val green = PickedColor(0xFF00FF00.toInt(), "Green")

    private lateinit var picks: RecentPicksService
    private lateinit var palettes: PaletteService
    private val selection = PaletteSelectionStore()
    private lateinit var vm: PhotoPickViewModel
    private val effects = CopyOnWriteArrayList<PhotoPickEffect>()
    private val jobs = mutableListOf<Job>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        AppStrings.init(context)
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val tracker = AnalyticsTracker(NoAnalytics)
        picks = RecentPicksService(context, tracker, colorService, db)
        palettes = PaletteService(context, tracker, colorService, db)
        vm = PhotoPickViewModel(picks, palettes, selection, colorService, ColorDetailsService(colorService))
        // uiState is shared only while someone collects it, as the screen does.
        val scope = CoroutineScope(Dispatchers.Unconfined)
        jobs += scope.launch { vm.uiState.collect { } }
        jobs += scope.launch { vm.effects.collect { effects += it } }
    }

    @After
    fun tearDown() {
        jobs.forEach { it.cancel() }
        Dispatchers.resetMain()
    }

    @Test
    fun sampling_showsTheColorWithItsName_andAddsItToTheHistory() {
        vm.onAction(PhotoPickUiAction.SampleColor(red.argb))

        assertEquals(red, vm.uiState.value.pickedColor)
        waitUntil { vm.uiState.value.recents == listOf(red) }
        assertEquals(listOf(red), picks.history.value)
    }

    @Test
    fun whileFrozen_samplingChangesNothing() {
        vm.onAction(PhotoPickUiAction.SampleColor(red.argb))
        waitUntil { picks.history.value == listOf(red) }

        vm.onAction(PhotoPickUiAction.ToggleFreeze)
        vm.onAction(PhotoPickUiAction.SampleColor(green.argb))

        assertTrue(vm.uiState.value.frozen)
        assertEquals(red, vm.uiState.value.pickedColor)

        vm.onAction(PhotoPickUiAction.ToggleFreeze)
        vm.onAction(PhotoPickUiAction.SampleColor(blue.argb))

        assertEquals(blue, vm.uiState.value.pickedColor)
        // History writes keep their call order, so a frozen green would be on the list by now.
        waitUntil { picks.history.value == listOf(blue, red) }
    }

    @Test
    fun details_ofTheCurrentColor_ofAnotherColor_andDismissed() {
        vm.onAction(PhotoPickUiAction.SampleColor(red.argb))

        vm.onAction(PhotoPickUiAction.ShowCurrentDetails)
        assertEquals(red, vm.uiState.value.detailPick)

        vm.onAction(PhotoPickUiAction.ShowDetails(blue))
        assertEquals(blue, vm.uiState.value.detailPick)

        vm.onAction(PhotoPickUiAction.DismissDetails)
        assertNull(vm.uiState.value.detailPick)
        assertEquals("#0000FF", vm.detailsFor(blue.argb).hex)
    }

    @Test
    fun addingToTheDraft_addsOnce_andSaysWhenTheColorIsAlreadyThere() {
        vm.onAction(PhotoPickUiAction.SampleColor(red.argb))
        vm.onAction(PhotoPickUiAction.AddCurrentToPalette)
        vm.onAction(PhotoPickUiAction.AddCurrentToPalette)

        assertEquals(listOf(red), vm.uiState.value.palette)
        assertEquals(
            listOf(PhotoPickEffect.ShowMessage(context.getString(R.string.photo_already_in_palette, "Red"))),
            effects.toList()
        )
    }

    @Test
    fun aFullDraft_takesNoSixthColor_andSaysSo() {
        val six = (1..6).map { 0xFF000000.toInt() or (it * 40 shl 8) }
        six.forEach {
            vm.onAction(PhotoPickUiAction.SampleColor(it))
            vm.onAction(PhotoPickUiAction.AddCurrentToPalette)
        }

        assertEquals(six.take(5), vm.uiState.value.palette.map { it.argb })
        assertEquals(
            listOf(PhotoPickEffect.ShowMessage(context.getString(R.string.photo_palette_full_message))),
            effects.toList()
        )
    }

    @Test
    fun savingAnEmptyDraft_createsNothing_andSaysSo() {
        vm.onAction(PhotoPickUiAction.SavePalette)

        assertEquals(
            listOf(PhotoPickEffect.ShowMessage(context.getString(R.string.photo_palette_empty))),
            effects.toList()
        )
        assertTrue(palettes.palettes.value.isEmpty())
        assertNull(selection.selected.value)
    }

    @Test
    fun saving_createsTheNextNumberedPalette_selectsIt_clearsTheDraft_andOpensIt() {
        palettes.create(name = "Existing", colors = listOf(PickedColor(0xFF00FF00.toInt(), "Green")))
        waitUntil { palettes.palettes.value.size == 1 }
        listOf(red, blue).forEach {
            vm.onAction(PhotoPickUiAction.SampleColor(it.argb))
            vm.onAction(PhotoPickUiAction.AddCurrentToPalette)
        }

        vm.onAction(PhotoPickUiAction.SavePalette)

        val saved = selection.selected.value!!
        assertEquals(context.getString(R.string.palette_default_name, 2), saved.name)
        assertEquals(listOf(red, blue), saved.colors)
        assertEquals(listOf(context.getString(R.string.palette_tag_photo), context.getString(R.string.palette_tag_pick)), saved.tags)
        assertTrue(vm.uiState.value.palette.isEmpty())
        assertEquals(
            listOf(
                PhotoPickEffect.ShowMessage(context.getString(R.string.photo_palette_saved)),
                PhotoPickEffect.OpenPalette(saved.id, edit = true)
            ),
            effects.toList()
        )
        waitUntil { palettes.palettes.value.any { it.id == saved.id } }
    }

    private fun waitUntil(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) throw AssertionError("Timed out waiting for condition")
            Thread.sleep(25)
        }
    }
}
