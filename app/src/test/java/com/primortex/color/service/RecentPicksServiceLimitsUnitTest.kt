package com.primortex.color.service

import android.content.Context
import androidx.room.Room
import com.primortex.color.analytics.AnalyticsClient
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.Palette
import com.primortex.color.app.PickedColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

/** Limits of the history and the saved colors, removing, and the "first" analytics events. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class RecentPicksServiceLimitsUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    // Written on the service's IO thread, read on the test thread.
    private val events = CopyOnWriteArrayList<String>()
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        context.getSharedPreferences("recent_picks_flags", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @Test
    fun history_keepsTheNewest100() {
        val service = newService()

        (1..105).forEach { service.addPick(color(it), source = "unit") }

        waitUntil { service.history.value.size == 100 && service.history.value.first() == color(105) }
        assertEquals((105 downTo 6).map(::color), service.history.value)
    }

    @Test
    fun saved_keepsTheNewest100() {
        val service = newService()

        (1..103).forEach { service.addSaved(color(it)) }

        waitUntil { service.saved.value.size == 100 && service.saved.value.first() == color(103) }
        assertEquals((103 downTo 4).map(::color), service.saved.value)
    }

    @Test
    fun savingAColorAgain_movesItToTheTop_withoutADuplicate() {
        val service = newService()
        service.addSaved(color(1))
        service.addSaved(color(2))

        service.addSaved(color(1))

        waitUntil { service.saved.value == listOf(color(1), color(2)) }
    }

    @Test
    fun removeSaved_removesTheColor_andLogsItOnlyWhenItWasSaved() {
        val service = newService()
        service.addSaved(color(1))
        service.addSaved(color(2))
        waitUntil { events.count { it.startsWith("saved:saved") } == 2 }
        events.clear()

        service.removeSaved(color(99).argb)
        service.removeSaved(color(1).argb)
        // A later save as a marker. The writes start in call order but can finish in another
        // order (each Room call suspends), so the events are compared without their order.
        service.addSaved(color(3))

        waitUntil { events.size >= 2 && service.saved.value == listOf(color(3), color(2)) }
        assertEquals(
            listOf("saved:removed:${color(1).argb}", "saved:saved:${color(3).argb}").sorted(),
            events.toList().sorted()
        )
    }

    @Test
    fun theFirstPickAndTheFirstSave_areLoggedOnce_alsoAfterARestart() {
        val first = newService()
        first.addPick(color(1), source = "unit")
        first.addSaved(color(1))
        waitUntil { events.contains("first_saved") }

        val afterRestart = newService()
        afterRestart.addPick(color(2), source = "unit")
        afterRestart.toggleSaved(color(2), isCurrentlySaved = false)
        waitUntil { events.contains("saved:saved:${color(2).argb}") }

        assertEquals(1, events.count { it == "first_pick" })
        assertEquals(1, events.count { it == "first_saved" })
        assertEquals(2, events.count { it.startsWith("picked") })
    }

    @Test
    fun anUnsaveThenASave_ofTheSameColor_endsSaved_everyTime() {
        val service = newService()
        repeat(30) { round ->
            val c = color(round + 1)
            service.addSaved(c)
            waitUntil { service.saved.value.any { it.argb == c.argb } }

            service.removeSaved(c.argb)
            service.addSaved(c)
            // A later write: when it shows, the two before it have landed.
            val marker = color(1000 + round)
            service.addSaved(marker)
            waitUntil { service.saved.value.any { it.argb == marker.argb } }
            assertTrue("round $round: the saved color was lost", service.saved.value.any { it.argb == c.argb })
        }
    }

    private fun color(i: Int) = PickedColor(argb = 0xFF000000.toInt() or i, name = "C$i")

    private fun newService() = RecentPicksService(
        context = context,
        analyticsTracker = AnalyticsTracker(RecordingAnalytics(events)),
        // An empty catalog keeps the stored names.
        colorService = ColorService(emptyList()),
        appDatabase = db
    )

    private fun waitUntil(timeoutMs: Long = 3000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) throw AssertionError("Timed out waiting for condition")
            Thread.sleep(25)
        }
    }

    private class RecordingAnalytics(private val events: MutableList<String>) : AnalyticsClient {
        override fun logColorPicked(pick: PickedColor, source: String) { events += "picked:$source" }
        override fun logColorSaved(pick: PickedColor, action: String) { events += "saved:$action:${pick.argb}" }
        override fun logPaletteCreated(palette: Palette, source: String) = Unit
        override fun logPaletteUpdated(palette: Palette) = Unit
        override fun logPaletteDeleted(paletteId: String) = Unit
        override fun logRecentsCleared() = Unit
        override fun logSavedCleared() = Unit
        override fun logFirstColorPick(pick: PickedColor) { events += "first_pick" }
        override fun logFirstColorSaved(pick: PickedColor) { events += "first_saved" }
        override fun logFirstPaletteCreated(palette: Palette) = Unit
        override fun logFirstUse() = Unit
        override fun logScreenView(screenName: String, screenClass: String) = Unit
    }
}
