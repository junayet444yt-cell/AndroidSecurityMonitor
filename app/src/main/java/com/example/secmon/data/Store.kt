package com.example.secmon.data

import android.content.Context
import com.example.secmon.detection.Finding
import com.example.secmon.detection.newFindings

/** App-private storage; backup is disabled in the manifest. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("security", Context.MODE_PRIVATE)
    val history: List<String> get() = prefs.getString("history", "")!!.lines().filter { it.isNotBlank() }
    val lastScan: Long get() = prefs.getLong("last", 0)
    var monitoring: Boolean
        get() = prefs.getBoolean("monitor", false)
        set(v) = prefs.edit().putBoolean("monitor", v).apply()

    /** Saves a scan and returns only the findings that were not already active. */
    @Synchronized
    fun record(findings: List<Finding>): List<Finding> {
        val fresh = newFindings(findings, prefs.getStringSet("active", emptySet())!!)
        val now = System.currentTimeMillis()
        val date = java.text.DateFormat.getDateTimeInstance().format(now)
        val lines = fresh.map { "$date: [${it.severity}] ${it.title}" } + history
        prefs.edit().putLong("last", now)
            .putStringSet("active", findings.map { it.id }.toSet())
            .putString("history", lines.take(200).joinToString("\n")).apply()
        return fresh
    }

    fun clear() = prefs.edit().clear().apply()
}
