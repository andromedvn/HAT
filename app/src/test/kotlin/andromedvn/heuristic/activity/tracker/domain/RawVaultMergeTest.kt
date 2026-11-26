package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RawVaultMergeTest {
    @Test
    fun `raw restore uses null-safe duplicate exclusion`() {
        val sql = rawVaultMergeInsertSql()
        assertTrue(sql.contains("NOT EXISTS", ignoreCase = true))
        assertTrue(sql.contains("COALESCE(dest.class_name, '') = COALESCE(src.class_name, '')", ignoreCase = true))
        assertFalse(sql.contains("INSERT OR IGNORE", ignoreCase = true))
    }

    @Test
    fun `raw restore preserves imported physical order for timestamp ties`() {
        val sql = rawVaultMergeInsertSql()
        assertTrue(sql.contains("ORDER BY src.ts_utc_ms ASC, src.rowid ASC", ignoreCase = true))
    }

    @Test
    fun `raw restore counts statement changes not destination totals`() {
        assertEquals("SELECT changes()", rawVaultMergeChangesSql())
    }

    @Test
    fun `restore report carries raw counts and preference failure`() {
        val report = andromedvn.heuristic.activity.tracker.data.OfflineStorage.RestoreReport(
            success = false,
            offlineMerged = 1,
            offlineSkipped = 2,
            rawMerged = 3,
            rawSkipped = 4,
            preferencesRestored = false
        )
        assertTrue(report.rawMerged == 3)
        assertTrue(report.rawSkipped == 4)
        assertFalse(report.preferencesRestored)
    }
}
