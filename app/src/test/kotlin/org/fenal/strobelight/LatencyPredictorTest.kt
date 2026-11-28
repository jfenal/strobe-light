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
        predictor.record(10L)
        assertEquals(10L, predictor.predictedNanos())
    }

    @Test
    fun `median of an odd number of samples is the middle value`() {
        val predictor = LatencyPredictor()
        predictor.record(30L)
        predictor.record(10L)
        predictor.record(20L)
        assertEquals(20L, predictor.predictedNanos())
    }

    @Test
    fun `a single large outlier does not move the median`() {
        val predictor = LatencyPredictor()
        repeat(5) { predictor.record(10L) }
        predictor.record(1000L)
        assertEquals(10L, predictor.predictedNanos())
    }

    @Test
    fun `older samples are evicted beyond the window size`() {
        val predictor = LatencyPredictor(windowSize = 3)
        predictor.record(10L)
        predictor.record(20L)
        predictor.record(30L)
        predictor.record(40L)
        // window now holds only 20, 30, 40
        assertEquals(30L, predictor.predictedNanos())
    }

    @Test
    fun `fewer than two samples gives zero confidence`() {
        val predictor = LatencyPredictor()
        assertEquals(0.0, predictor.confidence(), 0.001)
        predictor.record(10L)
        assertEquals(0.0, predictor.confidence(), 0.001)
    }

    @Test
    fun `identical samples give full confidence`() {
        val predictor = LatencyPredictor()
        repeat(3) { predictor.record(10L) }
        assertEquals(1.0, predictor.confidence(), 0.001)
    }

    @Test
    fun `spread half the median gives half confidence`() {
        val predictor = LatencyPredictor()
        predictor.record(5L)
        predictor.record(10L)
        predictor.record(15L)
        assertEquals(0.5, predictor.confidence(), 0.001)
    }

    @Test
    fun `spread at least as large as the median gives zero confidence`() {
        val predictor = LatencyPredictor()
        predictor.record(0L)
        predictor.record(10L)
        predictor.record(20L)
        assertEquals(0.0, predictor.confidence(), 0.001)
    }
}
