package andromedvn.heuristic.activity.tracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import andromedvn.heuristic.activity.tracker.data.ActivityRepository
import andromedvn.heuristic.activity.tracker.data.OfflineStorage
import andromedvn.heuristic.activity.tracker.domain.ArchiveCatchUpOutcome
import andromedvn.heuristic.activity.tracker.domain.ArchiveCatchUpReport
import andromedvn.heuristic.activity.tracker.domain.ArchiveCatchUpRunner
import andromedvn.heuristic.activity.tracker.domain.ArchiveCursor
import andromedvn.heuristic.activity.tracker.utils.HatLogger
import kotlinx.coroutines.flow.first
import java.util.Calendar

class ArchiveSyncWorker(appContext: Context, workerParams: WorkerParameters) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        try {
            HatLogger.logBackgroundEvent("ArchiveWorker", "Starting silent background sync execution")
            val storage = OfflineStorage.getInstance(applicationContext)
            val repository = ActivityRepository(applicationContext, storage)
            val report = runCatchUp(repository, storage)
            when (report.outcome) {
                ArchiveCatchUpOutcome.RETRY_BUSY -> {
                    HatLogger.logBackgroundEvent("ArchiveWorker", "Another archive run owns the process gate; retrying this work later")
                    return Result.retry()
                }
                ArchiveCatchUpOutcome.CAUGHT_UP ->
                    HatLogger.logBackgroundEvent("ArchiveWorker", "Archive caught up after ${report.passes} completed pass(es)")
                ArchiveCatchUpOutcome.PASS_LIMIT_REACHED ->
                    HatLogger.logBackgroundEvent("ArchiveWorker", "Archive backfill hit the $MAX_CATCH_UP_PASSES-pass ceiling; remaining days continue next run")
            }
            HatLogger.logBackgroundEvent("ArchiveWorker", "Execution successful")
            return Result.success()
        } catch (e: Exception) {
            HatLogger.logBackgroundEvent("ArchiveWorker", "Execution failed: ${e.message}")
            return Result.retry()
        }
    }

    /**
     * Drives the archive to the present in one run instead of 5 days per run.
     *
     * ## Why a loop is needed here and not in the repository
     *
     * [ActivityRepository.syncArchive] processes at most [ArchiveCursor.DEFAULT_PASS_DAYS] days
     * and then returns; calling it repeatedly resumes where the previous call
     * stopped. A single WorkManager run therefore used to archive 5 days, and
     * a user returning after a year needed 365/5 = 73 separate scheduled runs
     * - at a default multi-hour interval, weeks of history that is queryable
     * but not yet archived.
     *
     * ## Progress is measured by the ATTEMPTED-day cursor, not the watermark
     *
     * A day with no usage inserts nothing, so a watermark-based check would
     * re-run passes forever after empty days. Progress (and the caught-up
     * check) read the cursor; the full story is [ArchiveCursor]'s doc.
     *
     * The loop stops on *either*:
     *
     *  - the cursor reaching the start of today (caught up), or
     *  - a completed pass making no cursor progress (nothing left to archive), or
     *  - [MAX_CATCH_UP_PASSES], the hard ceiling.
     *
     * A busy process gate is not a completed pass and is not caught up:
     * [ArchiveCatchUpOutcome.RETRY_BUSY] maps to WorkManager retry. Raw events
     * are drained only on the first pass of this catch-up execution.
     *
     * The ceiling alone covers the intended backfill: 365 days at
     * [ArchiveCursor.DEFAULT_PASS_DAYS] days per pass is exactly 73 passes, so a
     * first run after a year-long gap completes in one execution instead of 73.
     */
    private suspend fun runCatchUp(repository: ActivityRepository, storage: OfflineStorage): ArchiveCatchUpReport {
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        return ArchiveCatchUpRunner.run(
            initialCursor = storage.settings.first().archiveCursorMillis,
            startOfToday = startOfToday,
            maxPasses = MAX_CATCH_UP_PASSES,
            sync = { persistRaw -> repository.syncArchive(persistRaw) },
            readCursor = { storage.settings.first().archiveCursorMillis }
        )
    }

    companion object {
        // The pass length lives in ArchiveCursor.DEFAULT_PASS_DAYS (one home);
        // syncArchive() uses the domain default, so this file no longer restates it.

        /** History the first run after a long gap aims to backfill. */
        private const val CATCH_UP_TARGET_DAYS = 365

        /**
         * Hard ceiling on passes: exactly enough for [CATCH_UP_TARGET_DAYS] at
         * [ArchiveCursor.DEFAULT_PASS_DAYS] days per pass. Never exceeded, so a
         * first run after a long gap cannot run unbounded; anything beyond
         * resumes next run.
         */
        private const val MAX_CATCH_UP_PASSES = CATCH_UP_TARGET_DAYS / ArchiveCursor.DEFAULT_PASS_DAYS
    }
}
