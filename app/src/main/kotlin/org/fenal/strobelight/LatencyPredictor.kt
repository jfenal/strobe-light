package org.fenal.strobelight

import kotlin.math.abs

class LatencyPredictor(private val windowSize: Int = 16) {
    private val samplesNanos = ArrayDeque<Long>(windowSize)

    fun record(sampleNanos: Long) {
        samplesNanos.addLast(sampleNanos)
        if (samplesNanos.size > windowSize) {
            samplesNanos.removeFirst()
        }
    }

    fun predictedNanos(): Long {
        if (samplesNanos.isEmpty()) return 0L
        return median(samplesNanos)
    }

    /**
     * How much to trust [predictedNanos]: 1.0 when recent samples are tightly clustered around
     * the median, down to 0.0 once their spread (median absolute deviation) is as large as the
     * median itself — an erratic recent history shouldn't be extrapolated into a correction.
     */
    fun confidence(): Double {
        if (samplesNanos.size < 2) return 0.0
        val med = median(samplesNanos).toDouble()
        if (med == 0.0) return 0.0
        val deviations = samplesNanos.map { abs(it - med) }
        val mad = median(deviations.map { it.toLong() }).toDouble()
        val relativeSpread = mad / med
        return (1.0 - relativeSpread).coerceIn(0.0, 1.0)
    }

    private fun median(values: Collection<Long>): Long {
        val sorted = values.sorted()
        return sorted[sorted.size / 2]
    }
}
