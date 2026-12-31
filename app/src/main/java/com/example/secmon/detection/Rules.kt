package com.example.secmon.detection

enum class Severity { Low, Medium, High, Critical }
data class Finding(val id: String, val severity: Severity, val title: String, val advice: String)

fun permissionNotes(granted: Set<String>): List<String> = buildList {
    fun has(n: String) = "android.permission.$n" in granted
    if (has("READ_SMS") && has("INTERNET")) add("Can read SMS and use the internet")
    if (has("RECORD_AUDIO") && has("ACCESS_BACKGROUND_LOCATION")) add("Has microphone and background location")
}

fun newFindings(current: List<Finding>, activeIds: Set<String>) =
    current.distinctBy { it.id }.filterNot { it.id in activeIds }
