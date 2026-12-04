package andromedvn.heuristic.activity.tracker.domain

import andromedvn.heuristic.activity.tracker.data.TimeRangeLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ChartSyncTagsTest {
    private fun at(hour: Int, minute: Int = 0): Long = Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 4, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun `session covers every hour bucket it touches`() {
        val tags = chartSyncTags(at(10, 15), at(13, 5), TimeRangeLabel.DAY)
        assertEquals(setOf("10", "11", "12", "13"), tags)
    }

    @Test
    fun `session covers every day it touches`() {
        val start = at(23, 50)
        val end = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 5, 0, 10, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val tags = chartSyncTags(start, end, TimeRangeLabel.WEEK)
        assertEquals(setOf("Fri", "Sat"), tags)
    }

    @Test
    fun `empty session has no tags`() {
        assertTrue(chartSyncTags(at(10), at(10), TimeRangeLabel.DAY).isEmpty())
    }
}
