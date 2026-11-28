package org.fenal.strobelight

import org.junit.Assert.assertEquals
import org.junit.Test

class StrobeEngineCorrectionTest {

    @Test
    fun `correction scales by confidence when well within budget`() {
        assertEquals(
            1_000_000L,
            correctionNanos(predictedLatencyNanos = 2_000_000L, confidence = 0.5, halfPeriodNanos = 10_000_000L),
        )
    }

    @Test
    fun `full confidence applies the full predicted latency as correction`() {
        assertEquals(
            2_000_000L,
            correctionNanos(predictedLatencyNanos = 2_000_000L, confidence = 1.0, halfPeriodNanos = 10_000_000L),
        )
    }

    @Test
    fun `zero confidence applies zero correction regardless of predicted latency`() {
        assertEquals(
            0L,
            correctionNanos(predictedLatencyNanos = 8_000_000L, confidence = 0.0, halfPeriodNanos = 10_000_000L),
        )
    }

    @Test
    fun `correction is clamped to half the half-period even at full confidence`() {
        // full confidence in an 8ms predicted latency would be 8ms, but the half-period is only
        // 5ms, so correction must not exceed half of that (2.5ms) to leave a sleep floor
        assertEquals(
            2_500_000L,
            correctionNanos(predictedLatencyNanos = 8_000_000L, confidence = 1.0, halfPeriodNanos = 5_000_000L),
        )
    }

    @Test
    fun `zero predicted latency applies zero correction`() {
        assertEquals(
            0L,
            correctionNanos(predictedLatencyNanos = 0L, confidence = 1.0, halfPeriodNanos = 10_000_000L),
        )
    }
}
