package andromedvn.heuristic.activity.tracker.domain

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ArchiveCatchUpRunnerTest {
    @Test
    fun `busy archive stops for retry instead of reporting caught up`() = runTest {
        val rawFlags = mutableListOf<Boolean>()
        val report = ArchiveCatchUpRunner.run(
            initialCursor = 100L,
            startOfToday = 200L,
            maxPasses = 73,
            sync = { persistRaw ->
                rawFlags += persistRaw
                ArchiveSyncResult.BUSY
            },
            readCursor = { error("a busy pass must not be read as a completed pass") }
        )

        assertEquals(ArchiveCatchUpOutcome.RETRY_BUSY, report.outcome)
        assertEquals(0, report.passes)
        assertEquals(listOf(true), rawFlags)
    }

    @Test
    fun `raw history drains only on first pass of a multi pass catch up`() = runTest {
        var cursor = 0L
        val rawFlags = mutableListOf<Boolean>()
        val report = ArchiveCatchUpRunner.run(
            initialCursor = cursor,
            startOfToday = 15L,
            maxPasses = 10,
            sync = { persistRaw ->
                rawFlags += persistRaw
                cursor += 5L
                ArchiveSyncResult.COMPLETED
            },
            readCursor = { cursor }
        )

        assertEquals(ArchiveCatchUpOutcome.CAUGHT_UP, report.outcome)
        assertEquals(3, report.passes)
        assertEquals(listOf(true, false, false), rawFlags)
    }

    @Test
    fun `long backfill stops at pass ceiling without redraining raw history`() = runTest {
        var cursor = 0L
        val rawFlags = mutableListOf<Boolean>()
        val report = ArchiveCatchUpRunner.run(
            initialCursor = cursor,
            startOfToday = 100L,
            maxPasses = 2,
            sync = { persistRaw ->
                rawFlags += persistRaw
                cursor += 5L
                ArchiveSyncResult.COMPLETED
            },
            readCursor = { cursor }
        )

        assertEquals(ArchiveCatchUpOutcome.PASS_LIMIT_REACHED, report.outcome)
        assertEquals(2, report.passes)
        assertEquals(listOf(true, false), rawFlags)
    }
}
