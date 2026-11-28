package org.fenal.strobelight

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class RunReportTest {

    @Test
    fun `uses a fixed decimal point regardless of device locale`() {
        // A locale that uses comma as its decimal separator (e.g. French) would otherwise
        // collide with the CSV's comma column separator and corrupt the file.
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            val stats = RunStats()
            stats.record(50.5)
            val report = formatRunReport(targetHz = 50.5, stats = stats)
            assertEquals(
                """
                Target Hz: 50.50
                Readings: 1
                Average Hz: 50.50
                Minimum Hz: 50.50
                Maximum Hz: 50.50

                index,measured_hz
                0,50.50

                index,latency_ms
                """.trimIndent() + "\n",
                report,
            )
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `empty stats report has no-data markers and no history rows`() {
        val report = formatRunReport(targetHz = 50.0, stats = RunStats())
        assertEquals(
            """
            Target Hz: 50.00
            Readings: 0
            Average Hz: n/a
            Minimum Hz: n/a
            Maximum Hz: n/a

            index,measured_hz

            index,latency_ms
            """.trimIndent() + "\n",
            report,
        )
    }

    @Test
    fun `report includes summary and one row per history entry`() {
        val stats = RunStats()
        stats.record(49.0)
        stats.record(50.0)
        stats.record(51.0)
        val report = formatRunReport(targetHz = 50.0, stats = stats)
        assertEquals(
            """
            Target Hz: 50.00
            Readings: 3
            Average Hz: 50.00
            Minimum Hz: 49.00
            Maximum Hz: 51.00

            index,measured_hz
            0,49.00
            1,50.00
            2,51.00

            index,latency_ms
            """.trimIndent() + "\n",
            report,
        )
    }

    @Test
    fun `report includes latency rows when latency was recorded`() {
        val stats = RunStats()
        stats.record(50.0)
        stats.recordLatency(1.25)
        stats.recordLatency(2.50)
        val report = formatRunReport(targetHz = 50.0, stats = stats)
        assertEquals(
            """
            Target Hz: 50.00
            Readings: 1
            Average Hz: 50.00
            Minimum Hz: 50.00
            Maximum Hz: 50.00

            index,measured_hz
            0,50.00

            index,latency_ms
            0,1.25
            1,2.50
            """.trimIndent() + "\n",
            report,
        )
    }
}
