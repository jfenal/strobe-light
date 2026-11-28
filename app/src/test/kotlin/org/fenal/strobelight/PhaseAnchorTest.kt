package org.fenal.strobelight

import org.junit.Assert.assertEquals
import org.junit.Test

class PhaseAnchorTest {

    @Test
    fun `successive deadlines advance by exactly the half period when kept up with`() {
        val anchor = PhaseAnchor(startNanos = 1000L, halfPeriodNanos = 500L)
        assertEquals(1500L, anchor.next(nowNanos = 1000L))
        assertEquals(2000L, anchor.next(nowNanos = 1500L))
        assertEquals(2500L, anchor.next(nowNanos = 2000L))
    }

    @Test
    fun `retargeting starts a fresh anchor from now, not from the old deadline`() {
        val anchor = PhaseAnchor(startNanos = 1000L, halfPeriodNanos = 500L)
        anchor.next(nowNanos = 1000L) // 1500
        anchor.retarget(nowNanos = 9000L, newHalfPeriodNanos = 100L)
        assertEquals(9100L, anchor.next(nowNanos = 9000L))
        assertEquals(9200L, anchor.next(nowNanos = 9100L))
    }

    @Test
    fun `falling behind resyncs to now instead of spiraling with back-to-back deadlines`() {
        val anchor = PhaseAnchor(startNanos = 0L, halfPeriodNanos = 10L)
        assertEquals(10L, anchor.next(nowNanos = 0L))
        val resynced = anchor.next(nowNanos = 37L)
        assertEquals(47L, resynced)
    }
}
