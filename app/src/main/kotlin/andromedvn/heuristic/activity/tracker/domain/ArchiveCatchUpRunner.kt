package andromedvn.heuristic.activity.tracker.domain

import kotlinx.coroutines.yield

enum class ArchiveSyncResult {
    COMPLETED,
    BUSY
}

enum class ArchiveCatchUpOutcome {
    RETRY_BUSY,
    CAUGHT_UP,
    PASS_LIMIT_REACHED
}

data class ArchiveCatchUpReport(
    val outcome: ArchiveCatchUpOutcome,
    val passes: Int
)

/** JVM-testable policy for one WorkManager catch-up execution. */
object ArchiveCatchUpRunner {
    suspend fun run(
        initialCursor: Long,
        startOfToday: Long,
        maxPasses: Int,
        sync: suspend (persistRaw: Boolean) -> ArchiveSyncResult,
        readCursor: suspend () -> Long
    ): ArchiveCatchUpReport {
        require(maxPasses > 0) { "maxPasses must be positive" }
        var previousCursor = initialCursor
        var passes = 0

        while (passes < maxPasses) {
            if (sync(passes == 0) == ArchiveSyncResult.BUSY) {
                return ArchiveCatchUpReport(ArchiveCatchUpOutcome.RETRY_BUSY, passes)
            }
            passes++

            val cursor = readCursor()
            if (cursor == previousCursor || ArchiveCursor.isCaughtUp(cursor, startOfToday)) {
                return ArchiveCatchUpReport(ArchiveCatchUpOutcome.CAUGHT_UP, passes)
            }
            previousCursor = cursor
            yield()
        }
        return ArchiveCatchUpReport(ArchiveCatchUpOutcome.PASS_LIMIT_REACHED, passes)
    }
}
