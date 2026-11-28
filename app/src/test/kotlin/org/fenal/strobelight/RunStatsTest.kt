package org.fenal.strobelight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunStatsTest {

    @Test
    fun `no readings yields nulls and empty history`() {
        val stats = RunStats()
        assertEquals(0, stats.readingCount)
        assertNull(stats.averageHz)
        assertNull(stats.minimumHz)
        assertNull(stats.maximumHz)
        assertTrue(stats.history.isEmpty())
        assertTrue(stats.latencyHistory.isEmpty())
    }

    @Test
    fun `latency history keeps insertion order independently of measured_hz`() {
        val stats = RunStats()
        stats.recordLatency(1.5)
        stats.recordLatency(2.5)
        stats.recordLatency(3.5)
        assertEquals(listOf(1.5, 2.5, 3.5), stats.latencyHistory)
    }

    @Test
    fun `latency history is bounded to historySize`() {
        val stats = RunStats(historySize = 2)
        stats.recordLatency(1.0)
        stats.recordLatency(2.0)
        stats.recordLatency(3.0)
        assertEquals(listOf(2.0, 3.0), stats.latencyHistory)
    }

    @Test
    fun `tracks count, min, max and average`() {
        val stats = RunStats()
        stats.record(48.0)
        stats.record(50.0)
        stats.record(52.0)
        assertEquals(3, stats.readingCount)
        assertEquals(48.0, stats.minimumHz!!, 0.001)
        assertEquals(52.0, stats.maximumHz!!, 0.001)
        assertEquals(50.0, stats.averageHz!!, 0.001)
    }

    @Test
    fun `history keeps insertion order`() {
        val stats = RunStats()
        stats.record(1.0)
        stats.record(2.0)
        stats.record(3.0)
        assertEquals(listOf(1.0, 2.0, 3.0), stats.history)
    }

    @Test
    fun `history is bounded to historySize but min, max and average still cover everything`() {
        val stats = RunStats(historySize = 3)
        stats.record(100.0)
        stats.record(1.0)
        stats.record(2.0)
        stats.record(3.0)
        assertEquals(listOf(1.0, 2.0, 3.0), stats.history)
        assertEquals(4, stats.readingCount)
        assertEquals(1.0, stats.minimumHz!!, 0.001)
        assertEquals(100.0, stats.maximumHz!!, 0.001)
        assertEquals(26.5, stats.averageHz!!, 0.001)
    }
}
