package org.fenal.strobelight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeasuredFrequencyTrackerTest {

    @Test
    fun `fewer than two samples yields no measurement`() {
        val tracker = MeasuredFrequencyTracker()
        assertNull(tracker.measuredHz())
        tracker.recordCycleStart(0L)
        assertNull(tracker.measuredHz())
    }

    @Test
    fun `two samples 20ms apart measure as 50hz`() {
        val tracker = MeasuredFrequencyTracker()
        tracker.recordCycleStart(0L)
        tracker.recordCycleStart(20_000_000L)
        assertEquals(50.0, tracker.measuredHz()!!, 0.001)
    }

    @Test
    fun `older samples are evicted beyond the window size`() {
        val tracker = MeasuredFrequencyTracker(windowSize = 2)
        tracker.recordCycleStart(0L)
        tracker.recordCycleStart(20_000_000L)
        tracker.recordCycleStart(40_000_000L)
        tracker.recordCycleStart(140_000_000L)
        assertEquals(10.0, tracker.measuredHz()!!, 0.001)
    }
}
