package com.primortex.color.features.colordetails

import android.content.Context
import android.util.LayoutDirection
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import com.primortex.color.R
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.PickedColor
import com.primortex.color.i18n.AppStrings
import com.primortex.color.service.AppDatabase
import com.primortex.color.service.ColorDetailsService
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class ColorDetailsViewModelUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val red = 0xFFFF0000.toInt()
    private val blue = 0xFF0000FF.toInt()

    // A catalog with red only: every color gets the nearest name, "Catalog red".
    // Tests that need a color without a catalog name use an empty catalog.
    private val colorService = ColorService(listOf(ColorSeed(name = "Catalog red", hex = "#FF0000")))
    private lateinit var picks: RecentPicksService
    private val effects = CopyOnWriteArrayList<ColorDetailsEffect>()
    private var effectsJob: Job? = null

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        AppStrings.init(context)
        context.getSharedPreferences("recent_picks_flags", Context.MODE_PRIVATE).edit().clear().commit()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        picks = RecentPicksService(context, AnalyticsTracker(NoAnalytics), colorService, db)
    }

    @After
    fun tearDown() {
        effectsJob?.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun theColorAndItsCatalogName_comeFromTheSavedState() {
        val vm = viewModel(argb = red, name = "Ignored")

        val state = vm.uiState.value
        assertEquals(red, state.details.argb)
        assertEquals("#FF0000", state.details.hex)
        assertEquals("Catalog red", state.displayName)
        assertEquals(PickedColor(red, "Catalog red"), state.pickedColor)
        assertFalse(state.isSaved)
    }

    @Test
    fun withoutACatalogName_theNameFromTheLinkIsDecodedAndUsed() {
        val emptyCatalog = ColorService(emptyList())

        val vm = viewModel(argb = blue, name = "Sea%20%26%20sky", details = ColorDetailsService(emptyCatalog))

        assertEquals("Sea & sky", vm.uiState.value.displayName)
    }

    @Test
    fun aNameThatIsNotValidEncoding_isUsedAsItIs() {
        val vm = viewModel(argb = blue, name = "100%", details = ColorDetailsService(ColorService(emptyList())))

        assertEquals("100%", vm.uiState.value.displayName)
    }

    @Test
    fun withoutAnyName_theWordColorIsUsed() {
        val emptyCatalog = ColorDetailsService(ColorService(emptyList()))

        assertEquals(context.getString(R.string.color_label), viewModel(argb = blue, name = null, details = emptyCatalog).uiState.value.displayName)
        assertEquals(context.getString(R.string.color_label), viewModel(argb = blue, name = " ", details = emptyCatalog).uiState.value.displayName)
    }

    @Test
    fun show_anotherColor_replacesTheState_andTheSameColor_keepsIt() {
        val vm = viewModel(argb = red, name = null, details = ColorDetailsService(ColorService(emptyList())))
        vm.show(blue, nameHint = "Blue hint")
        assertEquals(blue, vm.uiState.value.details.argb)
        assertEquals("Blue hint", vm.uiState.value.displayName)

        vm.show(blue, nameHint = "Other hint")

        assertEquals("Blue hint", vm.uiState.value.displayName)
    }

    @Test
    fun afterShow_copyAndSave_actOnTheNewColor() {
        val vm = viewModel(argb = red, name = null, details = ColorDetailsService(ColorService(emptyList())))
        collectEffects(vm)
        vm.show(blue, nameHint = "Blue hint")

        vm.onAction(ColorDetailsUiAction.CopyHexClicked)
        vm.onAction(ColorDetailsUiAction.ToggleSavedClicked)

        assertEquals("#0000FF", (effects.first() as ColorDetailsEffect.CopyText).text)
        waitUntil { picks.saved.value.isNotEmpty() }
        assertEquals(listOf(blue), picks.saved.value.map { it.argb })
        assertTrue(vm.uiState.value.isSaved)
    }

    @Test
    fun copyHex_copiesTheBareCode_withTheConfirmation() {
        val vm = viewModel(argb = red, name = null)
        collectEffects(vm)

        vm.onAction(ColorDetailsUiAction.CopyHexClicked)

        assertEquals(listOf(ColorDetailsEffect.CopyText("#FF0000", context.getString(R.string.hex_copied))), effects.toList())
    }

    @Test
    @Config(qualifiers = "ar")
    fun copyHex_inARightToLeftLanguage_hasNoDirectionMark() {
        // ltr() adds U+200E for display; the copied text must not carry it.
        assertEquals(LayoutDirection.RTL, context.resources.configuration.layoutDirection)
        val vm = viewModel(argb = red, name = null)
        collectEffects(vm)

        vm.onAction(ColorDetailsUiAction.CopyHexClicked)

        val copied = (effects.single() as ColorDetailsEffect.CopyText).text
        assertFalse(copied.contains('‎'))
        assertEquals("#FF0000", copied)
    }

    @Test
    fun copyValue_copiesTheValueAsGiven() {
        val vm = viewModel(argb = red, name = null)
        collectEffects(vm)

        vm.onAction(ColorDetailsUiAction.CopyValueClicked("255, 0, 0"))

        assertEquals(listOf(ColorDetailsEffect.CopyText("255, 0, 0", "✓ 255, 0, 0")), effects.toList())
    }

    @Test
    fun toggleSaved_savesAndRemoves_withAMessageEachTime() {
        val vm = viewModel(argb = red, name = null)
        collectEffects(vm)

        vm.onAction(ColorDetailsUiAction.ToggleSavedClicked)
        waitUntil { picks.saved.value.isNotEmpty() }
        assertEquals(listOf(PickedColor(red, "Catalog red")), picks.saved.value)
        assertTrue(vm.uiState.value.isSaved)

        vm.onAction(ColorDetailsUiAction.ToggleSavedClicked)
        waitUntil { picks.saved.value.isEmpty() }
        assertFalse(vm.uiState.value.isSaved)

        assertEquals(
            listOf(
                ColorDetailsEffect.ShowMessage(context.getString(R.string.saved_to_my_colors)),
                ColorDetailsEffect.ShowMessage(context.getString(R.string.removed_from_my_colors))
            ),
            effects.toList()
        )
    }

    @Test
    fun aQuickSecondTap_removesTheColorAgain_insteadOfSavingTwice() {
        val vm = viewModel(argb = red, name = null)
        collectEffects(vm)

        // Two taps before the first write reaches the database.
        vm.onAction(ColorDetailsUiAction.ToggleSavedClicked)
        assertTrue("the heart changes at once", vm.uiState.value.isSaved)
        vm.onAction(ColorDetailsUiAction.ToggleSavedClicked)
        assertFalse(vm.uiState.value.isSaved)

        // A later write: when it shows, the two writes before it have landed.
        picks.addSaved(PickedColor(blue, "Blue"))
        waitUntil { picks.saved.value.any { it.argb == blue } }
        waitUntil { effects.size == 2 }
        assertTrue(picks.saved.value.none { it.argb == red })
        assertFalse(vm.uiState.value.isSaved)
        assertEquals(
            listOf(
                ColorDetailsEffect.ShowMessage(context.getString(R.string.saved_to_my_colors)),
                ColorDetailsEffect.ShowMessage(context.getString(R.string.removed_from_my_colors))
            ),
            effects.toList()
        )
    }

    @Test
    fun aColorSavedElsewhere_showsAsSaved_andRemovedElsewhere_asNotSaved() {
        val vm = viewModel(argb = red, name = null)

        picks.addSaved(PickedColor(red, "Red"))
        waitUntil { vm.uiState.value.isSaved }

        picks.removeSaved(red)
        waitUntil { !vm.uiState.value.isSaved }
    }

    @Test
    fun aColorThatIsAlreadySaved_opensAsSaved() {
        picks.addSaved(PickedColor(red, "Red"))
        waitUntil { picks.saved.value.isNotEmpty() }

        assertTrue(viewModel(argb = red, name = null).uiState.value.isSaved)
    }

    private fun viewModel(argb: Int, name: String?, details: ColorDetailsService = ColorDetailsService(colorService)) =
        ColorDetailsViewModel(
            SavedStateHandle(buildMap { put("argb", argb); if (name != null) put("name", name) }),
            details,
            picks
        )

    private fun collectEffects(vm: ColorDetailsViewModel) {
        effectsJob = CoroutineScope(Dispatchers.Unconfined).launch { vm.effects.collect { effects += it } }
    }

    private fun waitUntil(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) throw AssertionError("Timed out waiting for condition")
            Thread.sleep(25)
        }
    }
}
