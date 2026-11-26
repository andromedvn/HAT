package andromedvn.heuristic.activity.tracker.domain

/**
 * Raw-vault merge against an attached source database.
 *
 * SQLite's ordinary uniqueness semantics treat NULL keys as distinct. The
 * explicit NOT EXISTS predicate is therefore required for idempotent restores
 * when class_name is NULL. `IS` is SQLite's NULL-safe equality operator.
 * Imported rowid is the secondary order so equal-millisecond events retain
 * their physical order from the source snapshot.
 */
fun rawVaultMergeInsertSql(): String = """
    INSERT INTO main.raw_usage_events (ts_utc_ms, type_int, package_name, class_name)
    SELECT src.ts_utc_ms, src.type_int, src.package_name, src.class_name
    FROM imported.raw_usage_events AS src
    WHERE NOT EXISTS (
        SELECT 1 FROM main.raw_usage_events AS dest
        WHERE dest.ts_utc_ms = src.ts_utc_ms
          AND dest.type_int = src.type_int
          AND dest.package_name = src.package_name
          AND COALESCE(dest.class_name, '') = COALESCE(src.class_name, '')
    )
    ORDER BY src.ts_utc_ms ASC, src.rowid ASC
""".trimIndent()

/** Rows inserted by the merge statement itself, not unrelated background writes. */
fun rawVaultMergeChangesSql(): String = "SELECT changes()"
