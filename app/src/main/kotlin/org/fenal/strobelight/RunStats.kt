package org.fenal.strobelight

/**
 * Accumulates measured-Hz readings over a whole Start-to-Stop run. Min/max/average cover every
 * reading recorded, while [history] is bounded to the most recent [historySize] for display
 * (a sparkline) and for the persisted report — unbounded history would grow forever on a long run.
 */
class RunStats(private val historySize: Int = 50) {
    var readingCount: Int = 0
        private set
    private var sum = 0.0
    private var minHz = Double.POSITIVE_INFINITY
    private var maxHz = Double.NEGATIVE_INFINITY
    private val historyDeque = ArrayDeque<Double>()
    private val latencyHistoryDeque = ArrayDeque<Double>()

    fun record(measuredHz: Double) {
        readingCount++
        sum += measuredHz
        if (measuredHz < minHz) minHz = measuredHz
        if (measuredHz > maxHz) maxHz = measuredHz
        historyDeque.addLast(measuredHz)
        if (historyDeque.size > historySize) {
            historyDeque.removeFirst()
        }
    }

    // Tracked independently of record(): a reading can carry a latency sample without yet having
    // a settled measuredHz (the tracker needs a couple of cycles before it can report one).
    fun recordLatency(latencyMs: Double) {
        latencyHistoryDeque.addLast(latencyMs)
        if (latencyHistoryDeque.size > historySize) {
            latencyHistoryDeque.removeFirst()
        }
    }

    val averageHz: Double? get() = if (readingCount == 0) null else sum / readingCount
    val minimumHz: Double? get() = if (readingCount == 0) null else minHz
    val maximumHz: Double? get() = if (readingCount == 0) null else maxHz
    val history: List<Double> get() = historyDeque.toList()
    val latencyHistory: List<Double> get() = latencyHistoryDeque.toList()
}
