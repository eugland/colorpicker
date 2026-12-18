package com.primortex.color.service

import android.content.Context
import androidx.room.Room
import com.primortex.color.R
import com.primortex.color.analytics.AnalyticsTracker
import com.primortex.color.app.Palette
import com.primortex.color.app.PickedColor
import com.primortex.color.i18n.AppStrings
import com.primortex.color.service.palette.toDomain
import com.primortex.color.service.palette.toEntity
import com.primortex.color.service.recentpicks.RecentPickHistoryEntity
import com.primortex.color.service.recentpicks.SavedPickEntity
import com.primortex.color.service.recentpicks.toPickedColor
import com.primortex.color.testing.NoAnalytics
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The starter palette and colors that a new user sees on the first start, and only then. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class SeedServiceUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private lateinit var db: AppDatabase

    private val starterColors = listOf(0xFFA9D6E5, 0xFFB8D8BA, 0xFFFFB5A7, 0xFFFFD6A5, 0xFFFFF8F0).map { it.toInt() }

    @Before
    fun setUp() {
        AppStrings.init(context)
        context.getSharedPreferences("seed_flags", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @Test
    fun firstStart_addsTheStarterPalette_andFiveColorsToHistoryAndSaved() = runBlocking {
        newSeedService().seedOnInit()

        val palette = db.paletteDao().loadAll().single().toDomain()
        assertEquals(context.getString(R.string.seed_modern_ui_neutrals_name), palette.name)
        assertEquals(starterColors, palette.colors.map { it.argb })
        assertEquals(3, palette.tags.size)
        assertEquals(context.getString(R.string.seed_modern_ui_neutrals_note), palette.note)
        assertTrue("every starter color has a name", palette.colors.all { it.name.isNotBlank() })
        // Newest first: the first starter color is on top.
        assertEquals(starterColors, db.recentPicksDao().loadHistory(100).map { it.argb })
        assertEquals(starterColors, db.recentPicksDao().loadSaved(100).map { it.argb })
    }

    @Test
    fun secondStart_addsNothing_evenWhenTheUserRemovedEverything() = runBlocking {
        newSeedService().seedOnInit()
        db.paletteDao().clearPalettes()
        db.recentPicksDao().clearHistory()
        db.recentPicksDao().clearSaved()

        newSeedService().seedOnInit()

        assertEquals(0, db.paletteDao().loadAll().size)
        assertEquals(0, db.recentPicksDao().loadHistory(100).size)
        assertEquals(0, db.recentPicksDao().loadSaved(100).size)
    }

    @Test
    fun aUserWithColorsAndPalettes_keepsExactlyTheirOwn() = runBlocking {
        // For example after an update from a version before the seed flag.
        val own = Palette(
            id = "mine", name = "Mine", colors = listOf(PickedColor(0xFF123456.toInt(), "Mine")),
            tags = emptyList(), note = "", createdAt = 1, updatedAt = 1
        )
        db.paletteDao().upsert(own.toEntity())
        db.recentPicksDao().upsertSaved(SavedPickEntity(argb = 0xFF123456.toInt(), name = "Mine", updatedAt = 1))
        db.recentPicksDao().upsertHistory(RecentPickHistoryEntity(argb = 0xFF654321.toInt(), name = "Picked", updatedAt = 1))

        newSeedService().seedOnInit()

        assertEquals(listOf(own), db.paletteDao().loadAll().map { it.toDomain() })
        assertEquals(
            listOf(PickedColor(0xFF123456.toInt(), "Mine")),
            db.recentPicksDao().loadSaved(100).map { it.toPickedColor() }
        )
        assertEquals(
            listOf(PickedColor(0xFF654321.toInt(), "Picked")),
            db.recentPicksDao().loadHistory(100).map { it.toPickedColor() }
        )
    }

    @Test
    fun theSeedIsRememberedAcrossStarts() = runBlocking {
        newSeedService().seedOnInit()

        assertTrue(context.getSharedPreferences("seed_flags", Context.MODE_PRIVATE).getBoolean("seeded_v2", false))
    }

    private fun newSeedService(): SeedService {
        val colorService = ColorService()
        val tracker = AnalyticsTracker(NoAnalytics)
        return SeedService(
            context = context,
            colorService = colorService,
            colorCatalogCoordinator = ColorCatalogCoordinator(
                ColorCatalogRepository(context, ColorCatalogImportService()),
                colorService
            ),
            paletteService = PaletteService(context, tracker, colorService, db),
            recentPicksService = RecentPicksService(context, tracker, colorService, db)
        )
    }
}
