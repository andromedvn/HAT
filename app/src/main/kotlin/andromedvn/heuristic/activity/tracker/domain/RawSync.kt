package andromedvn.heuristic.activity.tracker.domain

/** Non-NULL storage key so repeated OS events cannot exploit SQLite NULL semantics. */
fun rawEventClassKey(event: RawEvent): String = event.className ?: ""

/** Physical rowid preserves insertion order when millisecond timestamps tie. */
fun rawEventsOrderBy(): String = "ts_utc_ms ASC, rowid ASC"

/** Insert only when no equivalent event exists, including legacy NULL keys. */
fun rawSyncInsertSql(): String = """
    INSERT OR IGNORE INTO raw_usage_events (ts_utc_ms, type_int, package_name, class_name)
    SELECT ?, ?, ?, ?
    WHERE NOT EXISTS (
        SELECT 1 FROM raw_usage_events
        WHERE ts_utc_ms = ?
          AND type_int = ?
          AND package_name = ?
          AND COALESCE(class_name, '') = ?
    )
""".trimIndent()

/** Values for both SELECT placeholders and the duplicate predicate. */
fun rawSyncBindValues(event: RawEvent): Array<Any> {
    val pkg = event.packageName.ifEmpty { "unknown" }
    val classKey = rawEventClassKey(event)
    return arrayOf(
        event.timestamp, event.type.toLong(), pkg, classKey,
        event.timestamp, event.type.toLong(), pkg, classKey
    )
}
