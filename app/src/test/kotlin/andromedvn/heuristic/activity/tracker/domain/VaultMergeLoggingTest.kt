package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Expected duplicate imports are routine, not thousands of error events. */
class VaultMergeLoggingTest {
    private val source = File(
        "src/main/kotlin/andromedvn/heuristic/activity/tracker/data/OfflineStorage.kt"
    ).readText()

    @Test
    fun `fully duplicated labels produce one informational summary and no error flood`() {
        val duplicateErrors = source.lines().filter { line ->
            "HatLogger.logError" in line && "fully overlapped" in line
        }
        assertEquals(
            "A fully duplicated import is expected during repeated restores. Summarize it once instead.",
            emptyList<String>(),
            duplicateErrors
        )
        assertTrue(
            "The restore must retain one informational count for expected duplicates.",
            source.contains(
                "HatLogger.log(\"OfflineStorage: Vault Merge skipped \$skipped imported labels already represented on this device.\")"
            )
        )
    }

    @Test
    fun `real write rejections remain errors`() {
        assertTrue(
            source.contains("HatLogger.logError(\"OfflineStorage\", \"Vault Merge: Imported labeled activity was rejected on write; not counted as merged.\")")
        )
    }
}
