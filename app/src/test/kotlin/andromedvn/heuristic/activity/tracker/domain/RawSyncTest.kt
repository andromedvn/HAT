package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RawSyncTest {
    @Test
    fun `missing class names normalize to an empty idempotence key`() {
        val event = RawEvent(type = 15, timestamp = 1000L, packageName = "screen", className = null)
        assertEquals("", rawEventClassKey(event))
    }

    @Test
    fun `present class names are preserved`() {
        val event = RawEvent(type = 1, timestamp = 1000L, packageName = "pkg", className = "MainActivity")
        assertEquals("MainActivity", rawEventClassKey(event))
    }

    @Test
    fun `raw replay uses timestamp then physical arrival order`() {
        assertEquals("ts_utc_ms ASC, rowid ASC", rawEventsOrderBy())
    }

    @Test
    fun `live sync matches legacy NULL and normalized empty keys`() {
        val sql = rawSyncInsertSql()
        assertTrue(sql.contains("COALESCE(class_name, '') = ?", ignoreCase = true))
        assertTrue(sql.contains("NOT EXISTS", ignoreCase = true))
    }

    @Test
    fun `live sync binds select and duplicate predicate values in order`() {
        val event = RawEvent(type = 15, timestamp = 42L, packageName = "", className = null)
        val values = rawSyncBindValues(event)
        assertEquals(8, values.size)
        assertEquals(listOf(42L, 15L, "unknown", "", 42L, 15L, "unknown", ""), values.toList())
    }
}
