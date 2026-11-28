package org.fenal.strobelight

import org.junit.Assert.assertEquals
import org.junit.Test

class LatencyPredictorTest {

    @Test
    fun `no samples predicts zero latency`() {
        val predictor = LatencyPredictor()
        assertEquals(0L, predictor.predictedNanos())
    }

    @Test
    fun `a single sample is its own median`() {
        val predictor = LatencyPredictor()
        predictor.record(atNanos = 0L, latencyNanos = 10L)
        assertEquals(10L, predictor.predictedNanos())
    }

    @Test
    fun `median of an odd number of samples is the middle value`() {
        val predictor = LatencyPredictor()
        predictor.record(atNanos = 0L, latencyNanos = 30L)
        predictor.record(atNanos = 10L, latencyNanos = 10L)
        predictor.record(atNanos = 20L, latencyNanos = 20L)
        assertEquals(20L, predictor.predictedNanos())
    }

    @Test
    fun `a single large outlier does not move the median`() {
        val predictor = LatencyPredictor()
        repeat(5) { i -> predictor.record(atNanos = i * 10L, latencyNanos = 10L) }
        predictor.record(atNanos = 50L, latencyNanos = 1000L)
        assertEquals(10L, predictor.predictedNanos())
    }

    @Test
    fun `samples older than the window are evicted once past the minimum count`() {
        val predictor = LatencyPredictor(minSamples = 3, windowNanos = 100L)
        predictor.record(atNanos = 0L, latencyNanos = 10L)
        predictor.record(atNanos = 50L, latencyNanos = 20L)
        predictor.record(atNanos = 100L, latencyNanos = 30L)
        predictor.record(atNanos = 250L, latencyNanos = 40L)
        // the first sample (age 250) is now older than windowNanos and we're above minSamples,
        // so it gets evicted, leaving 20, 30, 40
        assertEquals(30L, predictor.predictedNanos())
    }

    @Test
    fun `the minimum sample count is kept even if all samples are older than the window`() {
        val predictor = LatencyPredictor(minSamples = 3, windowNanos = 100L)
        predictor.record(atNanos = 0L, latencyNanos = 10L)
        predictor.record(atNanos = 1000L, latencyNanos = 20L)
        predictor.record(atNanos = 2000L, latencyNanos = 30L)
        // all three span far more than windowNanos, but none are evicted since we're at the floor
        assertEquals(20L, predictor.predictedNanos())
    }

    @Test
    fun `fewer than two samples gives zero confidence`() {
        val predictor = LatencyPredictor()
        assertEquals(0.0, predictor.confidence(), 0.001)
        predictor.record(atNanos = 0L, latencyNanos = 10L)
        assertEquals(0.0, predictor.confidence(), 0.001)
    }

    @Test
    fun `identical samples give full confidence`() {
        val predictor = LatencyPredictor()
        repeat(3) { i -> predictor.record(atNanos = i * 10L, latencyNanos = 10L) }
        assertEquals(1.0, predictor.confidence(), 0.001)
    }

    @Test
    fun `spread half the median gives half confidence`() {
        val predictor = LatencyPredictor()
        predictor.record(atNanos = 0L, latencyNanos = 5L)
        predictor.record(atNanos = 10L, latencyNanos = 10L)
        predictor.record(atNanos = 20L, latencyNanos = 15L)
        assertEquals(0.5, predictor.confidence(), 0.001)
    }

    @Test
    fun `spread at least as large as the median gives zero confidence`() {
        val predictor = LatencyPredictor()
        predictor.record(atNanos = 0L, latencyNanos = 0L)
        predictor.record(atNanos = 10L, latencyNanos = 10L)
        predictor.record(atNanos = 20L, latencyNanos = 20L)
        assertEquals(0.0, predictor.confidence(), 0.001)
    }

    @Test
    fun `historyNanos exposes the current window in insertion order`() {
        val predictor = LatencyPredictor(minSamples = 2, windowNanos = 1000L)
        predictor.record(atNanos = 0L, latencyNanos = 5L)
        predictor.record(atNanos = 10L, latencyNanos = 7L)
        assertEquals(listOf(5L, 7L), predictor.historyNanos)
    }
}
