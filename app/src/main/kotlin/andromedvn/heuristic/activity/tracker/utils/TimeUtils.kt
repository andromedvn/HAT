package andromedvn.heuristic.activity.tracker.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale

object TimeUtils {
    @Volatile
    private var showSecondsInSummaries: Boolean = false

    fun setShowSecondsInSummaries(show: Boolean) {
        showSecondsInSummaries = show
    }

    fun showSecondsInSummaries(): Boolean = showSecondsInSummaries

    /** Summary duration: compact by default, detailed seconds only when enabled. */
    fun formatDuration(durationInMillis: Long): String =
        if (showSecondsInSummaries) formatDurationDetailed(durationInMillis) else formatDurationCompact(durationInMillis)

    /** Always-compact duration used as the chart's fallback and scale text. */
    fun formatDurationCompact(durationInMillis: Long): String {
        if (durationInMillis <= 0L) return "0m"
        if (durationInMillis == 86400000L) return "24h"

        val d = durationInMillis / 86400000L
        val h = (durationInMillis % 86400000L) / 3600000L
        val m = (durationInMillis % 3600000L) / 60000L
        val s = (durationInMillis % 60000L) / 1000L
        val ms = durationInMillis % 1000L

        return when {
            d > 0 -> if (h > 0) "${d}d ${h}h" else "${d}d"
            h > 0 -> if (m > 0) "${h}h ${m}m" else "${h}h"
            m > 0 -> if (s > 0) "${m}m ${s}s" else "${m}m"
            s > 0 -> "${s}s"
            else -> "${ms}ms"
        }
    }

    /** Summary time-of-day: compact unless the user enables seconds. */
    fun formatTime(millis: Long): String =
        if (showSecondsInSummaries) formatTimeAdaptive(millis)
        else SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))

    /** Detailed time-of-day uses the same zero-second omission rule. */
    fun formatTimeSecs(millis: Long): String = formatTimeAdaptive(millis)

    private fun formatTimeAdaptive(millis: Long): String {
        val date = Date(millis)
        val second = Calendar.getInstance().apply { time = date }.get(Calendar.SECOND)
        val pattern = if (second == 0) "h:mm a" else "h:mm:ss a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
    }

    /** Filename stamp shared by the diagnostics exports and the vault backup. */
    fun stamp(): String =
        SimpleDateFormat("yyyy_MM_dd", Locale.getDefault()).format(Date())

    /**
     * Full precision without padding: trailing zero units disappear, while a
     * zero between nonzero units stays (12h 0m 49s). Days are supported.
     */
    fun formatDurationDetailed(durationInMillis: Long): String {
        if (durationInMillis <= 0L) return "0s"
        val totalSecs = durationInMillis / 1000L
        val values = longArrayOf(
            totalSecs / 86_400L,
            (totalSecs % 86_400L) / 3_600L,
            (totalSecs % 3_600L) / 60L,
            totalSecs % 60L
        )
        val units = arrayOf("d", "h", "m", "s")
        val first = values.indexOfFirst { it > 0L }
        if (first < 0) return "0s"
        val last = values.indexOfLast { it > 0L }
        return (first..last).joinToString(" ") { index -> "${values[index]}${units[index]}" }
    }

    /** Existing call sites keep the detailed formatter's one implementation. */
    fun formatDurationSecs(durationInMillis: Long): String = formatDurationDetailed(durationInMillis)

    /** Days since the local epoch, noon-normalized so DST shifts cannot split a day. */
    private fun dayNumber(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return Math.round(cal.timeInMillis / 86400000.0)
    }

    /**
     * The gap dialog's day word (owner spec, 2026-11-08): "today",
     * "yesterday", then the date - "Nov 1" style, year appended only when it
     * differs from now. No "2 days ago" - that phrasing was cut.
     */
    fun relativeDayLabel(millis: Long, now: Long = System.currentTimeMillis()): String {
        val diff = dayNumber(now) - dayNumber(millis)
        if (diff <= 0L) return "today"
        if (diff == 1L) return "yesterday"
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        val nowCal = Calendar.getInstance()
        nowCal.timeInMillis = now
        val base = SimpleDateFormat("MMM d", Locale.ENGLISH).format(cal.time)
        return if (cal.get(Calendar.YEAR) != nowCal.get(Calendar.YEAR)) "$base ${cal.get(Calendar.YEAR)}" else base
    }

    /** DST-safe whole-day difference between two instants (now - then). */
    fun dayNumberPublic(thenMillis: Long, nowMillis: Long): Long =
        dayNumber(nowMillis) - dayNumber(thenMillis)

    /** How many calendar days a span touches (a 11:59PM-12:01AM gap touches 2). */
    fun spanDays(startMillis: Long, endMillis: Long): Int =
        (dayNumber(endMillis) - dayNumber(startMillis)).toInt() + 1
}
