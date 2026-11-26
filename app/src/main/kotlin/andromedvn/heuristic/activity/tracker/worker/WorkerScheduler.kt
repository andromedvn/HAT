package andromedvn.heuristic.activity.tracker.worker

import android.content.Context
import androidx.work.*
import andromedvn.heuristic.activity.tracker.utils.HatProbe
import java.util.concurrent.TimeUnit

object WorkerScheduler {
    private const val ARCHIVE_WORK_NAME = "HatArchiveSyncWork"
    private const val BACKUP_WORK_NAME = "HatRollingVaultWork"

    /**
     * Rolling backup was removed by owner decision. The legacy setting remains
     * serialized only for compatibility; every call cancels the old job so an
     * upgrade cannot leave a background vault writer running.
     */
    fun updateWorkers(context: Context, archiveHours: Int, backupHours: Int) {
        val workManager = WorkManager.getInstance(context)

        if (archiveHours > 0) {
            val archiveRequest = PeriodicWorkRequestBuilder<ArchiveSyncWorker>(archiveHours.toLong(), TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
            workManager.enqueueUniquePeriodicWork(ARCHIVE_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, archiveRequest)
        } else {
            workManager.cancelUniqueWork(ARCHIVE_WORK_NAME)
        }

        workManager.cancelUniqueWork(BACKUP_WORK_NAME)
        HatProbe.event("workers.rolling_backup.removed", "legacy_interval" to backupHours)
    }
}
