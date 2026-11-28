package org.fenal.strobelight

class MeasuredFrequencyTracker(private val windowSize: Int = 5) {
    private val timestampsNanos = ArrayDeque<Long>(windowSize)

    fun recordCycleStart(nowNanos: Long) {
        timestampsNanos.addLast(nowNanos)
        if (timestampsNanos.size > windowSize) {
            timestampsNanos.removeFirst()
        }
    }

    fun measuredHz(): Double? {
        if (timestampsNanos.size < 2) return null
        val elapsedSeconds = (timestampsNanos.last() - timestampsNanos.first()) / 1_000_000_000.0
        val cycles = timestampsNanos.size - 1
        return cycles / elapsedSeconds
    }
}
