package com.example.secmon.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.secmon.detection.Finding
import com.example.secmon.detection.newFindings

/** App-private SQLite storage for scan history; preferences hold lightweight settings. */
class Store(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("security", Context.MODE_PRIVATE)
    private val db = HistoryDb(appContext)

    val history: List<String>
        get() = db.readableDatabase.rawQuery(
            "SELECT message FROM history ORDER BY id DESC LIMIT 200", null
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }

    val lastScan: Long get() = prefs.getLong("last", 0)
    var monitoring: Boolean
        get() = prefs.getBoolean("monitor", false)
        set(v) { prefs.edit().putBoolean("monitor", v).apply() }

    /** Saves a scan and returns only findings that were not already active. */
    @Synchronized
    fun record(findings: List<Finding>): List<Finding> {
        val fresh = newFindings(findings, prefs.getStringSet("active", emptySet()) ?: emptySet())
        val now = System.currentTimeMillis()
        val date = java.text.DateFormat.getDateTimeInstance().format(now)
        val writable = db.writableDatabase
        writable.beginTransaction()
        try {
            fresh.forEach { finding ->
                writable.execSQL(
                    "INSERT INTO history(message, created_at) VALUES(?, ?)",
                    arrayOf("$date: [${finding.severity}] ${finding.title}", now)
                )
            }
            writable.execSQL(
                "DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY id DESC LIMIT 200)"
            )
            writable.setTransactionSuccessful()
        } finally {
            writable.endTransaction()
        }
        prefs.edit().putLong("last", now)
            .putStringSet("active", findings.map { it.id }.toSet()).apply()
        return fresh
    }

    @Synchronized
    fun clear() {
        db.writableDatabase.delete("history", null, null)
        prefs.edit().clear().apply()
    }

    private class HistoryDb(context: Context) :
        SQLiteOpenHelper(context, "security_history.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE history (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "message TEXT NOT NULL, created_at INTEGER NOT NULL)"
            )
            db.execSQL("CREATE INDEX history_created_at_idx ON history(created_at)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            // No released schema migrations yet. Add versioned migrations before changing schema.
        }
    }
}
