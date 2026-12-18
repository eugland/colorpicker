package com.primortex.color.service

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import com.primortex.color.app.PickedColor
import com.primortex.color.di.ColorModule
import com.primortex.color.service.palette.toDomain
import com.primortex.color.service.recentpicks.toPickedColor
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/**
 * Versions up to 1.0.0 kept palettes and picks in palettes.db and recent_picks.db. Version 1.1.0
 * first shipped without this import and users lost their colors on update; these tests keep it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class LegacyDatabaseImportUnitTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val files = listOf("palettes.db", "recent_picks.db", NEW_DATABASE)

    @Before
    fun clean() = files.forEach { context.deleteDatabase(it) }

    @After
    fun cleanUp() = files.forEach { context.deleteDatabase(it) }

    @Test
    fun newDatabase_getsPalettesHistoryAndSavedColorsFromTheOldFiles() {
        writeLegacyPalettes(
            "INSERT INTO palette VALUES ('p1', 'Beach', '[{\"argb\":-16776961,\"name\":\"Blue\"}]', '[\"sea\"]', 'note', 10, 20)"
        )
        writeLegacyPicks(
            history = listOf("INSERT INTO recent_pick_history VALUES (-65536, 'Red', 30)"),
            saved = listOf("INSERT INTO saved_pick VALUES (-16711936, 'Green', 40)")
        )

        withDatabase(open()) { db ->
            assertEquals(
                listOf(listOf("p1", "Beach", "[{\"argb\":-16776961,\"name\":\"Blue\"}]", "[\"sea\"]", "note", "10", "20")),
                rows(db, "SELECT id, name, colorsJson, tagsJson, note, createdAt, updatedAt FROM palette")
            )
            assertEquals(listOf(listOf("-65536", "Red", "30")), rows(db, "SELECT argb, name, updatedAt FROM recent_pick_history"))
            assertEquals(listOf(listOf("-16711936", "Green", "40")), rows(db, "SELECT argb, name, updatedAt FROM saved_pick"))
        }
    }

    @Test
    fun theAppsOwnDatabase_hasTheImport() {
        // ColorModule builds the database for the app; without its callback nothing is imported.
        writeLegacyPicks(saved = listOf("INSERT INTO saved_pick VALUES (-65536, 'Red', 30)"))

        withDatabase(ColorModule.provideAppDatabase(context)) { db ->
            assertEquals(listOf(listOf("-65536", "Red", "30")), rows(db, "SELECT argb, name, updatedAt FROM saved_pick"))
        }
    }

    @Test
    fun importedRows_areReadByTheApp() {
        writeLegacyPalettes(
            "INSERT INTO palette VALUES ('p1', 'Beach', '[{\"argb\":-16776961,\"name\":\"Blue\"}]', '[\"sea\"]', 'note', 10, 20)"
        )
        writeLegacyPicks(saved = listOf("INSERT INTO saved_pick VALUES (-65536, 'Red', 30)"))

        withDatabase(open()) { db ->
            val saved = runBlocking { db.recentPicksDao().loadSaved(limit = 100) }.map { it.toPickedColor() }
            assertEquals(listOf(PickedColor(argb = -65536, name = "Red")), saved)
            val palette = runBlocking { db.paletteDao().loadAll() }.single().toDomain()
            assertEquals("Beach", palette.name)
            assertEquals(listOf(PickedColor(argb = -16776961, name = "Blue")), palette.colors)
            assertEquals(listOf("sea"), palette.tags)
        }
    }

    @Test
    fun manyRows_areAllCopied_withTheirValues() {
        writeLegacyPicks(history = (1..250).map { "INSERT INTO recent_pick_history VALUES ($it, 'C$it', ${it * 10})" })

        withDatabase(open()) { db ->
            assertEquals(
                (1..250).map { listOf("$it", "C$it", "${it * 10}") },
                rows(db, "SELECT argb, name, updatedAt FROM recent_pick_history ORDER BY argb")
            )
        }
    }

    @Test
    fun withoutOldFiles_theNewDatabaseIsEmpty() {
        withDatabase(open()) { db ->
            assertEquals(listOf(listOf("0")), rows(db, "SELECT COUNT(*) FROM palette"))
            assertEquals(listOf(listOf("0")), rows(db, "SELECT COUNT(*) FROM recent_pick_history"))
            assertEquals(listOf(listOf("0")), rows(db, "SELECT COUNT(*) FROM saved_pick"))
        }
    }

    @Test
    fun aBrokenOldFile_doesNotStopTheApp_andTheOtherFileIsStillImported() {
        context.getDatabasePath("palettes.db").apply { parentFile?.mkdirs() }.writeText("this is not a database")
        writeLegacyPicks(saved = listOf("INSERT INTO saved_pick VALUES (-65536, 'Red', 30)"))

        withDatabase(open()) { db ->
            assertEquals(listOf(listOf("0")), rows(db, "SELECT COUNT(*) FROM palette"))
            assertEquals(listOf(listOf("-65536", "Red")), rows(db, "SELECT argb, name FROM saved_pick"))
        }
    }

    @Test
    fun anOldFileWithoutTheSavedTable_stillGivesItsHistory() {
        context.getDatabasePath("recent_picks.db").apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath("recent_picks.db"), null).use {
            it.execSQL(HISTORY_TABLE)
            it.execSQL("INSERT INTO recent_pick_history VALUES (-65536, 'Red', 30)")
        }

        withDatabase(open()) { db ->
            assertEquals(listOf(listOf("-65536")), rows(db, "SELECT argb FROM recent_pick_history"))
            assertEquals(listOf(listOf("0")), rows(db, "SELECT COUNT(*) FROM saved_pick"))
        }
    }

    @Test
    fun anOldFileWithoutTheHistoryTable_stillGivesItsSavedColors() {
        // The first table is missing: the second must still be copied.
        SQLiteDatabase.openOrCreateDatabase(
            context.getDatabasePath("recent_picks.db").apply { parentFile?.mkdirs() }, null
        ).use {
            it.execSQL(SAVED_TABLE)
            it.execSQL("INSERT INTO saved_pick VALUES (-65536, 'Red', 30)")
        }

        withDatabase(open()) { db ->
            assertEquals(listOf(listOf("-65536")), rows(db, "SELECT argb FROM saved_pick"))
        }
    }

    @Test
    fun aRowThatDoesNotFit_isSkippedAndLogged_andTheRowsAfterItAreCopied() {
        // An old file where a name is missing: the new table does not allow that.
        SQLiteDatabase.openOrCreateDatabase(
            context.getDatabasePath("recent_picks.db").apply { parentFile?.mkdirs() }, null
        ).use {
            it.execSQL("CREATE TABLE recent_pick_history (argb INTEGER NOT NULL PRIMARY KEY, name TEXT, updatedAt INTEGER NOT NULL)")
            it.execSQL("INSERT INTO recent_pick_history VALUES (1, 'One', 10)")
            it.execSQL("INSERT INTO recent_pick_history VALUES (2, NULL, 20)")
            it.execSQL("INSERT INTO recent_pick_history VALUES (3, 'Three', 30)")
            it.execSQL(SAVED_TABLE)
            it.execSQL("INSERT INTO saved_pick VALUES (-65536, 'Red', 40)")
        }
        ShadowLog.clear()

        withDatabase(open()) { db ->
            assertEquals(
                listOf(listOf("1", "One"), listOf("3", "Three")),
                rows(db, "SELECT argb, name FROM recent_pick_history ORDER BY argb")
            )
            assertEquals(listOf(listOf("-65536")), rows(db, "SELECT argb FROM saved_pick"))
        }
        val warnings = ShadowLog.getLogsForTag("LegacyDatabaseImport").map { it.msg }
        assertEquals(listOf("Skipped 1 of 3 rows of recent_pick_history in recent_picks.db"), warnings)
    }

    @Test
    fun theOldFiles_stayWhereTheyAre() {
        writeLegacyPalettes()
        writeLegacyPicks()

        open().close()

        assertTrue(context.getDatabasePath("palettes.db").exists())
        assertTrue(context.getDatabasePath("recent_picks.db").exists())
    }

    @Test
    fun theImportRunsOnlyWhenTheNewDatabaseIsCreated() {
        // Otherwise a color the user removed would come back from the old file at every start.
        writeLegacyPicks(saved = listOf("INSERT INTO saved_pick VALUES (-65536, 'Red', 30)"))
        withDatabase(open()) { db -> db.openHelper.writableDatabase.execSQL("DELETE FROM saved_pick") }

        withDatabase(open()) { reopened ->
            assertEquals(listOf(listOf("0")), rows(reopened, "SELECT COUNT(*) FROM saved_pick"))
        }
    }

    /**
     * A database file with the import callback, as ColorModule builds it on a device. ColorModule
     * itself makes an in-memory database under Robolectric, which cannot be opened twice.
     */
    private fun open(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, NEW_DATABASE)
            .addCallback(LegacyDatabaseImport(context))
            .allowMainThreadQueries()
            .build()

    /** Closes the database also when an assertion fails, so that the next test starts clean. */
    private fun withDatabase(db: AppDatabase, block: (AppDatabase) -> Unit) {
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    private fun rows(db: AppDatabase, sql: String): List<List<String>> =
        db.openHelper.readableDatabase.query(sql).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add((0 until cursor.columnCount).map { cursor.getString(it) })
            }
        }

    private fun writeLegacyPalettes(vararg inserts: String) = writeLegacy("palettes.db", listOf(PALETTE_TABLE), inserts.toList())

    private fun writeLegacyPicks(history: List<String> = emptyList(), saved: List<String> = emptyList()) =
        writeLegacy("recent_picks.db", listOf(HISTORY_TABLE, SAVED_TABLE), history + saved)

    private fun writeLegacy(name: String, tables: List<String>, inserts: List<String>) {
        val file = context.getDatabasePath(name).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            tables.forEach(db::execSQL)
            inserts.forEach(db::execSQL)
        }
    }

    private companion object {
        const val NEW_DATABASE = "color_app.db"

        // The tables as versions up to 1.0.0 created them: the same names and columns as now.
        const val PALETTE_TABLE = "CREATE TABLE palette (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, " +
            "colorsJson TEXT NOT NULL, tagsJson TEXT NOT NULL, note TEXT NOT NULL, " +
            "createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)"
        const val HISTORY_TABLE = "CREATE TABLE recent_pick_history (argb INTEGER NOT NULL PRIMARY KEY, " +
            "name TEXT NOT NULL, updatedAt INTEGER NOT NULL)"
        const val SAVED_TABLE = "CREATE TABLE saved_pick (argb INTEGER NOT NULL PRIMARY KEY, " +
            "name TEXT NOT NULL, updatedAt INTEGER NOT NULL)"
    }
}
