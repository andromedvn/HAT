package andromedvn.heuristic.activity.tracker.utils

/** Human-readable, complete daily summary. Machine exports keep their own formats. */
object DailySummaryText {
    data class Entry(val title: String, val durationInMillis: Long)

    fun build(
        date: String,
        offline: List<Entry>,
        apps: List<Entry>,
        screenTimeMillis: Long,
        offlineMillis: Long,
        accountedMillis: Long
    ): String = buildString {
        appendLine("HAT Daily Summary - $date")
        appendLine("-----------------------------------")
        appendLine("[Offline Activities]")
        if (offline.isEmpty()) appendLine("None logged.")
        else offline.forEach { appendLine("- ${it.title}: ${TimeUtils.formatDurationDetailed(it.durationInMillis)}") }

        appendLine("\n[Apps Usage]")
        if (apps.isEmpty()) appendLine("None logged.")
        else apps.forEach { appendLine("- ${it.title}: ${TimeUtils.formatDurationDetailed(it.durationInMillis)}") }

        appendLine("\n[Totals]")
        appendLine("Screen Time: ${TimeUtils.formatDurationDetailed(screenTimeMillis)}")
        appendLine("Offline Activity: ${TimeUtils.formatDurationDetailed(offlineMillis)}")
        appendLine("Total Accounted Time: ${TimeUtils.formatDurationDetailed(accountedMillis)}")
    }
}
