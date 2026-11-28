package org.fenal.strobelight

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FrequencyInputTest {

    @Test
    fun `whole number with two decimal digits parses directly`() {
        assertEquals(TargetFrequency(60, 0), parseFrequencyInput("60.00"))
        assertEquals(TargetFrequency(72, 35), parseFrequencyInput("72.35"))
    }

    @Test
    fun `no decimal part means zero hundredths`() {
        assertEquals(TargetFrequency(60, 0), parseFrequencyInput("60"))
    }

    @Test
    fun `a single decimal digit is right-padded to hundredths`() {
        assertEquals(TargetFrequency(60, 50), parseFrequencyInput("60.5"))
    }

    @Test
    fun `boundary values parse at both ends of the range`() {
        assertEquals(TargetFrequency(1, 0), parseFrequencyInput("1.00"))
        assertEquals(TargetFrequency(100, 99), parseFrequencyInput("100.99"))
    }

    @Test
    fun `units out of range is rejected`() {
        assertNull(parseFrequencyInput("0.50"))
        assertNull(parseFrequencyInput("101.00"))
    }

    @Test
    fun `more than two decimal digits is truncated, not rounded`() {
        assertEquals(TargetFrequency(60, 10), parseFrequencyInput("60.100"))
        assertEquals(TargetFrequency(60, 12), parseFrequencyInput("60.129"))
    }

    @Test
    fun `incomplete or non-numeric text is rejected`() {
        assertNull(parseFrequencyInput("60."))
        assertNull(parseFrequencyInput(""))
        assertNull(parseFrequencyInput("abc"))
    }
}
