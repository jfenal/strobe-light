package org.fenal.strobelight

import kotlin.math.abs

/**
 * Tracks recent setTorchMode call latencies over a time-based window (not a fixed sample count),
 * since a fixed count covers wildly different amounts of wall-clock time depending on toggle
 * frequency: too little history at high Hz (noisy estimate), too much stale history at low Hz
 * (slow to react). [minSamples] is a floor so low-frequency runs — where [windowNanos] might not
 * even contain one sample — still get a usable estimate.
 */
class LatencyPredictor(private val minSamples: Int = 8, private val windowNanos: Long = 1_000_000_000L) {
    private data class Sample(val atNanos: Long, val latencyNanos: Long)

    private val samples = ArrayDeque<Sample>()

    fun record(atNanos: Long, latencyNanos: Long) {
        samples.addLast(Sample(atNanos, latencyNanos))
        while (samples.size > minSamples && atNanos - samples.first().atNanos > windowNanos) {
            samples.removeFirst()
        }
    }

    fun predictedNanos(): Long {
        if (samples.isEmpty()) return 0L
        return median(samples.map { it.latencyNanos })
    }

    /**
     * How much to trust [predictedNanos]: 1.0 when recent samples are tightly clustered around
     * the median, down to 0.0 once their spread (median absolute deviation) is as large as the
     * median itself — an erratic recent history shouldn't be extrapolated into a correction.
     */
    fun confidence(): Double {
        if (samples.size < 2) return 0.0
        val latencies = samples.map { it.latencyNanos }
        val med = median(latencies)
        if (med == 0L) return 0.0
        val deviations = latencies.map { abs(it - med) }
        val mad = median(deviations)
        val relativeSpread = mad.toDouble() / med.toDouble()
        return (1.0 - relativeSpread).coerceIn(0.0, 1.0)
    }

    /** Snapshot of the current window's raw latencies, in the order they were recorded. */
    val historyNanos: List<Long> get() = samples.map { it.latencyNanos }

    private fun median(values: List<Long>): Long {
        val sorted = values.sorted()
        return sorted[sorted.size / 2]
    }
}
