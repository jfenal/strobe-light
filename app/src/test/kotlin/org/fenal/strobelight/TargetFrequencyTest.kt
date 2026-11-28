package org.fenal.strobelight

import org.junit.Assert.assertEquals
import org.junit.Test

class TargetFrequencyTest {

    @Test
    fun `50 and 0 is exactly 50 hz`() {
        assertEquals(50.0, TargetFrequency(50, 0).hz, 0.0001)
    }

    @Test
    fun `50 and 37 is 50point37 hz`() {
        assertEquals(50.37, TargetFrequency(50, 37).hz, 0.0001)
    }

    @Test
    fun `lowest boundary 1 and 0 is 1 hz with a 500ms half period`() {
        val f = TargetFrequency(1, 0)
        assertEquals(1.0, f.hz, 0.0001)
        assertEquals(500_000_000L, f.halfPeriodNanos)
    }

    @Test
    fun `highest boundary 100 and 99 is 100point99 hz`() {
        assertEquals(100.99, TargetFrequency(100, 99).hz, 0.0001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `unitsHz of 0 is rejected`() {
        TargetFrequency(0, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `unitsHz of 101 is rejected`() {
        TargetFrequency(101, 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `hundredthsHz of 100 is rejected`() {
        TargetFrequency(50, 100)
    }
}
