package org.fenal.strobelight

import java.util.Locale

// Locale.ROOT, not the device locale: this is a CSV file, and a locale that uses a comma as the
// decimal separator (e.g. French) would collide with the comma column separator, corrupting it.
private fun fixed2(value: Double): String = String.format(Locale.ROOT, "%.2f", value)

fun formatRunReport(targetHz: Double, stats: RunStats): String {
    val sb = StringBuilder()
    sb.appendLine("Target Hz: ${fixed2(targetHz)}")
    sb.appendLine("Readings: ${stats.readingCount}")
    sb.appendLine("Average Hz: ${stats.averageHz?.let { fixed2(it) } ?: "n/a"}")
    sb.appendLine("Minimum Hz: ${stats.minimumHz?.let { fixed2(it) } ?: "n/a"}")
    sb.appendLine("Maximum Hz: ${stats.maximumHz?.let { fixed2(it) } ?: "n/a"}")
    sb.appendLine()
    sb.appendLine("index,measured_hz")
    stats.history.forEachIndexed { i, v -> sb.appendLine("$i,${fixed2(v)}") }
    sb.appendLine()
    sb.appendLine("index,latency_ms")
    stats.latencyHistory.forEachIndexed { i, v -> sb.appendLine("$i,${fixed2(v)}") }
    return sb.toString()
}
