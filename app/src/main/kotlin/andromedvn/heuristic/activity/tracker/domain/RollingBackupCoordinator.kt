package andromedvn.heuristic.activity.tracker.domain

import java.io.InputStream
import java.io.OutputStream

const val AUTO_BACKUP_NAME = "HAT_AutoBackup.zip"
const val AUTO_BACKUP_PENDING_NAME = "HAT_AutoBackup.pending.zip"
const val AUTO_BACKUP_PREVIOUS_NAME = "HAT_AutoBackup.previous.zip"

/** Storage operations required by the rolling-backup safety protocol. */
interface AutoBackupTarget {
    fun openPendingOutput(): OutputStream?
    fun openPendingInput(): InputStream?
    fun deletePending(): Boolean
    fun moveCurrentToPrevious(): Boolean
    fun movePendingToCurrent(): Boolean
    fun restorePreviousToCurrent(): Boolean
}

/**
 * A failed export or validation never touches the current good vault. The only
 * point at which the previous generation changes is after the pending vault has
 * passed validation.
 */
class RollingBackupCoordinator(private val target: AutoBackupTarget) {
    suspend fun finish(
        export: suspend (OutputStream) -> Boolean,
        validate: suspend (InputStream) -> Boolean
    ): Boolean {
        val output = target.openPendingOutput() ?: return false
        val exported = try {
            output.use { export(it) }
        } catch (e: Exception) {
            false
        }
        if (!exported) {
            target.deletePending()
            return false
        }

        val valid = try {
            target.openPendingInput()?.use { validate(it) } ?: false
        } catch (e: Exception) {
            false
        }
        if (!valid) {
            target.deletePending()
            return false
        }

        if (!target.moveCurrentToPrevious()) {
            target.deletePending()
            return false
        }
        if (target.movePendingToCurrent()) return true

        if (target.restorePreviousToCurrent()) {
            target.deletePending()
        }
        // If rollback also failed, keep both pending and previous. They are the
        // only complete recovery artifacts, and deleting either can leave no
        // usable vault behind.
        return false
    }
}
