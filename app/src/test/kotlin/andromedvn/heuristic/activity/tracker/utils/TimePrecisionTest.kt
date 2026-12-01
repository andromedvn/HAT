package andromedvn.heuristic.activity.tracker.utils

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class TimePrecisionTest {
    private val oldLocale = Locale.getDefault()
    private val oldZone = TimeZone.getDefault()

    @Before
    fun pinLocaleAndZone() {
        Locale.setDefault(Locale.US)
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        TimeUtils.setShowSecondsInSummaries(false)
    }

    @After
    fun restoreLocaleAndZone() {
        Locale.setDefault(oldLocale)
        TimeZone.setDefault(oldZone)
        TimeUtils.setShowSecondsInSummaries(false)
    }

    private fun at(hour: Int, minute: Int, second: Int): Long = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, 1, hour, minute, second)
    }.timeInMillis

    @Test
    fun `detailed duration keeps nonzero seconds`() {
        val duration = ((12 * 60 + 1) * 60 + 49) * 1000L
        assertEquals("12h 1m 49s", TimeUtils.formatDurationDetailed(duration))
    }

    @Test
    fun `detailed duration omits zero seconds`() {
        val duration = ((12 * 60 + 1) * 60) * 1000L
        assertEquals("12h 1m", TimeUtils.formatDurationDetailed(duration))
    }

    @Test
    fun `detailed duration preserves a meaningful middle zero`() {
        val duration = ((12 * 60) * 60 + 49) * 1000L
        assertEquals("12h 0m 49s", TimeUtils.formatDurationDetailed(duration))
    }

    @Test
    fun `detailed duration omits trailing zero units`() {
        assertEquals("1h", TimeUtils.formatDurationDetailed(3_600_000L))
        assertEquals("0s", TimeUtils.formatDurationDetailed(0L))
    }

    @Test
    fun `wall clock omits zero seconds and keeps nonzero seconds when enabled`() {
        TimeUtils.setShowSecondsInSummaries(true)
        assertEquals("12:00 AM", TimeUtils.formatTime(at(0, 0, 0)))
        assertEquals("12:00:14 AM", TimeUtils.formatTime(at(0, 0, 14)))
        assertEquals("12:00 AM", TimeUtils.formatTimeSecs(at(0, 0, 0)))
    }

    @Test
    fun `summary duration follows the seconds preference`() {
        val duration = ((12 * 60 + 1) * 60 + 49) * 1000L
        TimeUtils.setShowSecondsInSummaries(false)
        assertEquals("12h 1m", TimeUtils.formatDuration(duration))
        TimeUtils.setShowSecondsInSummaries(true)
        assertEquals("12h 1m 49s", TimeUtils.formatDuration(duration))
    }

    @Test
    fun `summary clock is compact when seconds are off while details stay precise`() {
        TimeUtils.setShowSecondsInSummaries(false)
        assertEquals("12:00 AM", TimeUtils.formatTime(at(0, 0, 14)))
        assertEquals("12:00:14 AM", TimeUtils.formatTimeSecs(at(0, 0, 14)))
    }
}
