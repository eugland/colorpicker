package com.primortex.color.service

import android.content.ContentValues
import android.content.Context
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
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
        // A failed import must not stop the app: the user then starts with an empty database.
        runCatching {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { legacy ->
                for (table in tables) {
                    legacy.rawQuery("SELECT * FROM $table", null).use { cursor ->
                        val row = ContentValues()
                        while (cursor.moveToNext()) {
                            row.clear()
                            DatabaseUtils.cursorRowToContentValues(cursor, row)
                            db.insert(table, SQLiteDatabase.CONFLICT_REPLACE, row)
                        }
                    }
                }
            }
        }
    }
}
