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

    @Test
    fun `fewer than two intervals yields no jitter range`() {
        val tracker = MeasuredFrequencyTracker()
        assertNull(tracker.jitterRangeHz())
        tracker.recordCycleStart(0L)
        assertNull(tracker.jitterRangeHz())
        tracker.recordCycleStart(20_000_000L)
        assertNull(tracker.jitterRangeHz())
    }

    @Test
    fun `jitter range reflects the spread between fastest and slowest interval`() {
        val tracker = MeasuredFrequencyTracker()
        tracker.recordCycleStart(0L)
        tracker.recordCycleStart(18_000_000L)
        tracker.recordCycleStart(40_000_000L)
        val range = tracker.jitterRangeHz()!!
        assertEquals(45.45, range.start, 0.01)
        assertEquals(55.56, range.endInclusive, 0.01)
    }

    @Test
    fun `uniform intervals produce a zero-width jitter range`() {
        val tracker = MeasuredFrequencyTracker()
        tracker.recordCycleStart(0L)
        tracker.recordCycleStart(20_000_000L)
        tracker.recordCycleStart(40_000_000L)
        val range = tracker.jitterRangeHz()!!
        assertEquals(50.0, range.start, 0.001)
        assertEquals(50.0, range.endInclusive, 0.001)
    }
}
