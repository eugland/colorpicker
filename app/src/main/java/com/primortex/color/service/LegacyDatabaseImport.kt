package com.primortex.color.service

import android.content.ContentValues
import android.content.Context
import android.database.DatabaseUtils
import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Versions up to 1.0.0 kept palettes and picks in two separate databases. When the new database
 * is created, this callback copies their rows into it, so an update keeps the user's colors.
 * The tables and columns have the same names in the old databases and in the new one.
 * The old files stay where they are.
 */
internal class LegacyDatabaseImport(context: Context) : RoomDatabase.Callback() {
    private val appContext = context.applicationContext

    override fun onCreate(db: SupportSQLiteDatabase) {
        copyTables(db, "palettes.db", listOf("palette"))
        copyTables(db, "recent_picks.db", listOf("recent_pick_history", "saved_pick"))
    }

    private fun copyTables(db: SupportSQLiteDatabase, legacyName: String, tables: List<String>) {
        val file = appContext.getDatabasePath(legacyName)
        if (!file.exists()) return
        // A failed import must not stop the app. What cannot be read or written is skipped and
        // logged; the rest is still copied.
        runCatching {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { legacy ->
                for (table in tables) copyTable(legacy, db, legacyName, table)
            }
        }.onFailure { Log.w(TAG, "Cannot read $legacyName", it) }
    }

    /** Copies one table. Room runs onCreate in one transaction, so this needs none of its own. */
    private fun copyTable(legacy: SQLiteDatabase, db: SupportSQLiteDatabase, legacyName: String, table: String) {
        var rows = 0
        var skipped = 0
        runCatching {
            legacy.rawQuery("SELECT * FROM $table", null).use { cursor ->
                val row = ContentValues()
                while (cursor.moveToNext()) {
                    rows++
                    row.clear()
                    DatabaseUtils.cursorRowToContentValues(cursor, row)
                    // One row that does not fit must not cost the user the rows after it.
                    // A refused row throws here; other SQLite wrappers return -1 instead.
                    val written = try {
                        db.insert(table, SQLiteDatabase.CONFLICT_REPLACE, row) != -1L
                    } catch (e: SQLException) {
                        false
                    }
                    if (!written) skipped++
                }
            }
        }.onFailure { Log.w(TAG, "Cannot read $table from $legacyName", it) }
        if (skipped > 0) Log.w(TAG, "Skipped $skipped of $rows rows of $table in $legacyName")
    }

    private companion object {
        const val TAG = "LegacyDatabaseImport"
    }
}
