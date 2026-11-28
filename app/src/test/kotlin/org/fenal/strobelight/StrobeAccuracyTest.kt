package org.fenal.strobelight

import org.junit.Assert.assertEquals
import org.junit.Test

class StrobeAccuracyTest {

    @Test
    fun `exact match is good`() {
        assertEquals(StrobeAccuracy.GOOD, strobeAccuracy(targetHz = 50.0, measuredHz = 50.0))
    }

    @Test
    fun `within 1 hz below or above target is good`() {
        assertEquals(StrobeAccuracy.GOOD, strobeAccuracy(targetHz = 50.0, measuredHz = 49.0))
        assertEquals(StrobeAccuracy.GOOD, strobeAccuracy(targetHz = 50.0, measuredHz = 51.0))
    }

    @Test
    fun `just over 1 hz away is ok`() {
        assertEquals(StrobeAccuracy.OK, strobeAccuracy(targetHz = 50.0, measuredHz = 51.01))
        assertEquals(StrobeAccuracy.OK, strobeAccuracy(targetHz = 50.0, measuredHz = 48.99))
    }

    @Test
    fun `exactly 2 hz away is still ok`() {
        assertEquals(StrobeAccuracy.OK, strobeAccuracy(targetHz = 50.0, measuredHz = 52.0))
        assertEquals(StrobeAccuracy.OK, strobeAccuracy(targetHz = 50.0, measuredHz = 48.0))
    }

    @Test
    fun `more than 2 hz away is poor`() {
        assertEquals(StrobeAccuracy.POOR, strobeAccuracy(targetHz = 50.0, measuredHz = 52.01))
        assertEquals(StrobeAccuracy.POOR, strobeAccuracy(targetHz = 50.0, measuredHz = 47.99))
    }
}
