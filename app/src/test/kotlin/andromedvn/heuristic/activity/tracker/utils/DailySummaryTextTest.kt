package andromedvn.heuristic.activity.tracker.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailySummaryTextTest {
    @Test
    fun `summary includes every app detailed seconds and accounted time`() {
        val detailed = ((12 * 60 + 1) * 60 + 49) * 1000L
        val apps = (1..17).map { index ->
            DailySummaryText.Entry("App $index", index * 61_000L)
        }
        val output = DailySummaryText.build(
            date = "December 1, 2026",
            offline = listOf(DailySummaryText.Entry("Sleep", detailed)),
            apps = apps,
            screenTimeMillis = 3_600_000L,
            offlineMillis = detailed,
            accountedMillis = detailed
        )

        assertEquals(17, output.lines().count { it.startsWith("- App ") })
        assertTrue(output.contains("- App 17: 17m 17s"))
        assertTrue(output.contains("- Sleep: 12h 1m 49s"))
        assertTrue(output.contains("Total Accounted Time: 12h 1m 49s"))
        assertTrue(output.contains("[Labeled Activities]"))
        assertTrue(output.contains("Labeled Activity: 12h 1m 49s"))
        assertFalse(output.contains("Offline Act"))
        assertFalse(output.contains("Total Tracked"))
    }

    @Test
    fun `summary omits trailing zero units`() {
        val output = DailySummaryText.build(
            date = "December 1, 2026",
            offline = emptyList(),
            apps = emptyList(),
            screenTimeMillis = 3_600_000L,
            offlineMillis = 0L,
            accountedMillis = 3_600_000L
        )

        assertTrue(output.contains("Screen Time: 1h"))
        assertFalse(output.contains("1h 0m 0s"))
    }
}
