package com.primortex.color.service

import android.content.Context
import androidx.room.Room
import com.primortex.color.R
import com.primortex.color.analytics.AnalyticsClient
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.Palette
import com.primortex.color.app.PickedColor
import com.primortex.color.i18n.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

/** The rules of a palette: at most five different colors, the default name, finding a palette by its colors, and its analytics events. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class PaletteServiceRulesUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private lateinit var db: AppDatabase
    private lateinit var service: PaletteService
    // Written on the service's IO thread, read on the test thread.
    private val events = CopyOnWriteArrayList<String>()

    @Before
    fun setUp() {
        AppStrings.init(context)
        context.getSharedPreferences("palette_flags", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        service = newService()
    }

    private fun newService() = PaletteService(context, AnalyticsTracker(RecordingAnalytics(events)), ColorService(emptyList()), db)

    @Test
    fun addingToADraft_addsANewColor_refusesARepeat_andStopsAtFive() {
        val four = (1..4).map(::color)

        assertEquals(PaletteService.AddColorResult.Added(four + color(5)), service.addColorToDraftPalette(four, color(5)))
        assertSame(PaletteService.AddColorResult.Duplicate, service.addColorToDraftPalette(four, color(2)))
        assertSame(PaletteService.AddColorResult.Full, service.addColorToDraftPalette(four + color(5), color(6)))
    }

    @Test
    fun addingToAFullDraft_aColorAlreadyInIt_isReportedAsARepeat() {
        val five = (1..5).map(::color)

        assertSame(PaletteService.AddColorResult.Duplicate, service.addColorToDraftPalette(five, color(3)))
    }

    @Test
    fun addingToADraft_ignoresRepeatsAlreadyInTheDraft() {
        val draft = listOf(color(1), color(1), color(2))

        assertEquals(
            PaletteService.AddColorResult.Added(listOf(color(1), color(2), color(3))),
            service.addColorToDraftPalette(draft, color(3))
        )
    }

    @Test
    fun create_withoutAName_usesTheDefaultName() {
        val palette = service.create(name = "  ", colors = listOf(color(1)))

        assertEquals(context.getString(R.string.palette), palette.name)
    }

    @Test
    fun create_keepsAtMostFiveDifferentColors_inTheirOrder() {
        val colors = listOf(color(1), color(2), color(1), color(3), color(4), color(5), color(6), color(7))

        val palette = service.create(name = "Big", colors = colors)

        assertEquals((1..5).map(::color), palette.colors)
        waitUntil { service.palettes.value.singleOrNull()?.colors == (1..5).map(::color) }
    }

    @Test
    fun create_withTheSameColorsInAnotherOrder_returnsTheExistingPalette() {
        val first = service.create(name = "One", colors = listOf(color(1), color(2), color(3)))
        waitUntil { service.palettes.value.size == 1 }

        val again = service.create(name = "Two", colors = listOf(color(3), color(1), color(2)))

        assertEquals(first, again)
        assertEquals(1, service.palettes.value.size)
    }

    @Test
    fun paletteHash_dependsOnTheColorsOnly() {
        val a = palette("a", "A", listOf(color(1), color(2)))
        val b = palette("b", "B", listOf(color(2), color(1)))
        val c = palette("c", "A", listOf(color(1), color(3)))

        assertEquals(service.paletteHash(a), service.paletteHash(b))
        assertNotEquals(service.paletteHash(a), service.paletteHash(c))
    }

    @Test
    fun update_changesOnlyWhatIsGiven() {
        val created = service.create(name = "Old", colors = listOf(color(1)), tags = listOf("t"), note = "n")
        waitUntil { service.palettes.value.size == 1 }

        service.update(created.id, name = "New")

        waitUntil { service.palettes.value.single().name == "New" }
        val updated = service.palettes.value.single()
        assertEquals(listOf(color(1)), updated.colors)
        assertEquals(listOf("t"), updated.tags)
        assertEquals("n", updated.note)
        assertEquals(created.createdAt, updated.createdAt)
    }

    @Test
    fun update_keepsAtMostFiveDifferentColors_inTheirOrder() {
        val created = service.create(name = "P", colors = listOf(color(1)))
        waitUntil { service.palettes.value.size == 1 }

        service.update(created.id, colors = listOf(color(7), color(6), color(7), color(5), color(4), color(3), color(2)))

        waitUntil { service.palettes.value.single().colors == listOf(color(7), color(6), color(5), color(4), color(3)) }
    }

    @Test
    fun update_ofAnUnknownPalette_changesNothing() {
        service.create(name = "Kept", colors = listOf(color(1)))
        waitUntil { service.palettes.value.size == 1 }

        service.update("no-such-id", name = "Changed")

        Thread.sleep(200)
        assertEquals(listOf("Kept"), service.palettes.value.map { it.name })
    }

    @Test
    fun unsaving_findsThePaletteByItsColors_evenWithAnotherId() {
        service.create(name = "Mine", colors = listOf(color(1), color(2)))
        waitUntil { service.palettes.value.size == 1 }

        service.toggleSaved(palette("other-id", "Shown", listOf(color(2), color(1))), isCurrentlySaved = true)

        waitUntil { service.palettes.value.isEmpty() }
    }

    @Test
    fun saving_aShownPalette_storesItAsItIs() {
        val shown = palette("shown-id", "Shown", listOf(color(1), color(2)))

        service.toggleSaved(shown, isCurrentlySaved = false)

        waitUntil { service.palettes.value == listOf(shown) }
    }

    @Test
    fun delete_removesOnePalette_andClear_removesAll() {
        val a = service.create(name = "A", colors = listOf(color(1)))
        service.create(name = "B", colors = listOf(color(2)))
        service.create(name = "C", colors = listOf(color(3)))
        waitUntil { service.palettes.value.size == 3 }

        service.delete(a.id)
        waitUntil { service.palettes.value.map { it.name }.sorted() == listOf("B", "C") }
        assertEquals(listOf("deleted:${a.id}"), events.filter { it.startsWith("deleted") })

        service.clear()
        waitUntil { service.palettes.value.isEmpty() }
    }

    @Test
    fun analytics_createdAndUpdated_andTheFirstPaletteOnlyOnce_alsoAfterARestart() {
        val first = service.create(name = "A", colors = listOf(color(1)), creationSource = "camera")
        service.create(name = "B", colors = listOf(color(2)), creationSource = "photo")
        waitUntil { service.palettes.value.size == 2 }
        service.update(first.id, name = "A2")
        newService().create(name = "C", colors = listOf(color(3)), creationSource = "slider")
        // Creating a palette that exists already logs nothing.
        service.create(name = "Again", colors = listOf(color(1)))

        assertEquals(
            listOf("created:camera", "first_palette", "created:photo", "updated:${first.id}", "created:slider"),
            events.toList()
        )
    }

    @Test
    fun create_twiceQuickly_withTheSameColors_makesOnePalette() {
        // The second call comes before the first write shows in `palettes`.
        val first = service.create(name = "A", colors = listOf(color(1), color(2)))
        val second = service.create(name = "B", colors = listOf(color(2), color(1)))
        assertEquals(first.id, second.id)

        // A later palette: when it shows, the writes before it have landed.
        val later = service.create(name = "Later", colors = listOf(color(9)))
        waitUntil { service.palettes.value.any { it.id == later.id } }
        assertEquals(listOf(first.id, later.id).sorted(), service.palettes.value.map { it.id }.sorted())
        assertEquals(listOf("created:unknown", "first_palette", "created:unknown"), events.toList())
    }

    @Test
    fun aPaletteDeletedBeforeItShows_canBeMadeAgain() {
        val first = service.create(name = "A", colors = listOf(color(1)))
        service.delete(first.id)
        val again = service.create(name = "A", colors = listOf(color(1)))

        assertTrue(again.id != first.id)
        waitUntil { service.palettes.value.map { it.id } == listOf(again.id) }
    }

    @Test
    fun unsavingAPaletteRightAfterItWasMade_removesIt() {
        // The unsave comes before the new palette shows in `palettes`.
        val made = service.create(name = "A", colors = listOf(color(1), color(2)))
        service.toggleSaved(made, isCurrentlySaved = true)

        val later = service.create(name = "Later", colors = listOf(color(9)))
        waitUntil { service.palettes.value.any { it.id == later.id } }
        assertEquals(listOf(later.id), service.palettes.value.map { it.id })
    }

    @Test
    fun anUpdateThenADelete_endsDeleted_everyTime() {
        repeat(30) { round ->
            val p = service.create(name = "P$round", colors = listOf(color(round + 1)))
            waitUntil { service.palettes.value.any { it.id == p.id } }

            service.update(p.id, name = "Renamed")
            service.delete(p.id)
            // A later write: when it shows, the update and the delete have landed.
            val marker = service.create(name = "M$round", colors = listOf(color(1000 + round)))
            waitUntil { service.palettes.value.any { it.id == marker.id } }
            assertTrue("round $round: the deleted palette came back", service.palettes.value.none { it.id == p.id })
            service.delete(marker.id)
        }
    }

    private fun color(i: Int) = PickedColor(argb = 0xFF000000.toInt() or i, name = "C$i")

    private fun palette(id: String, name: String, colors: List<PickedColor>) =
        Palette(id = id, name = name, colors = colors, tags = emptyList(), note = "", createdAt = 1, updatedAt = 1)

    private fun waitUntil(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) throw AssertionError("Timed out waiting for condition")
            Thread.sleep(25)
        }
    }

    private class RecordingAnalytics(private val events: MutableList<String>) : AnalyticsClient {
        override fun logColorPicked(pick: PickedColor, source: String) = Unit
        override fun logColorSaved(pick: PickedColor, action: String) = Unit
        override fun logPaletteCreated(palette: Palette, source: String) { events += "created:$source" }
        override fun logPaletteUpdated(palette: Palette) { events += "updated:${palette.id}" }
        override fun logPaletteDeleted(paletteId: String) { events += "deleted:$paletteId" }
        override fun logRecentsCleared() = Unit
        override fun logSavedCleared() = Unit
        override fun logFirstColorPick(pick: PickedColor) = Unit
        override fun logFirstColorSaved(pick: PickedColor) = Unit
        override fun logFirstPaletteCreated(palette: Palette) { events += "first_palette" }
        override fun logFirstUse() = Unit
        override fun logScreenView(screenName: String, screenClass: String) = Unit
    }
}
