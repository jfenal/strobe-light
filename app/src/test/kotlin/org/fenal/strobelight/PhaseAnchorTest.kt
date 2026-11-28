package org.fenal.strobelight

import org.junit.Assert.assertEquals
import org.junit.Test

class PhaseAnchorTest {

    @Test
    fun `successive deadlines advance by exactly the half period`() {
        val anchor = PhaseAnchor(startNanos = 1000L, halfPeriodNanos = 500L)
        assertEquals(1500L, anchor.next())
        assertEquals(2000L, anchor.next())
        assertEquals(2500L, anchor.next())
    }

    @Test
    fun `retargeting starts a fresh anchor from now, not from the old deadline`() {
        val anchor = PhaseAnchor(startNanos = 1000L, halfPeriodNanos = 500L)
        anchor.next() // 1500
        anchor.retarget(nowNanos = 9000L, newHalfPeriodNanos = 100L)
        assertEquals(9100L, anchor.next())
        assertEquals(9200L, anchor.next())
    }
}
