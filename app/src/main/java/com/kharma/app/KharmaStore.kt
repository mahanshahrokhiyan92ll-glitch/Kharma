package com.kharma.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.content.ContentValues

/**
 * Durable local snapshot store.
 *
 * The first read imports the existing SharedPreferences JSON without deleting
 * or rewriting the legacy values. Writes are transactional so all three
 * business datasets are committed together.
 */
class KharmaStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "kharma_store.db",
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE snapshots (" +
                "snapshot_key TEXT PRIMARY KEY NOT NULL, " +
                "snapshot_json TEXT NOT NULL, " +
                "updated_at INTEGER NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Versioned migrations will be added here; never drop existing data.
    }

    fun readOrImport(key: String, legacyJson: String): String {
        readableDatabase.rawQuery(
            "SELECT snapshot_json FROM snapshots WHERE snapshot_key = ?",
            arrayOf(key)
        ).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0)
        }

        // Import legacy data once. The original SharedPreferences value is kept.
        val values = ContentValues().apply {
            put("snapshot_key", key)
            put("snapshot_json", legacyJson)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(
            "snapshots",
            null,
            values,
            SQLiteDatabase.CONFLICT_IGNORE
        )

        readableDatabase.rawQuery(
            "SELECT snapshot_json FROM snapshots WHERE snapshot_key = ?",
            arrayOf(key)
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else legacyJson
        }
    }

    fun saveAll(snapshots: Map<String, String>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            snapshots.forEach { (key, json) ->
                val values = ContentValues().apply {
                    put("snapshot_key", key)
                    put("snapshot_json", json)
                    put("updated_at", System.currentTimeMillis())
                }
                db.insertWithOnConflict(
                    "snapshots",
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
