package andromedvn.heuristic.activity.tracker.utils

import android.content.Context
import android.content.Intent
import andromedvn.heuristic.activity.tracker.data.ActivityRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * One restore flow for Settings and onboarding. The caller owns the visible
 * blocking progress state so a large vault never looks like a dead tap.
 */
suspend fun restoreVaultAndRestart(
    context: Context,
    repository: ActivityRepository,
    uri: android.net.Uri,
    onProgress: (String?) -> Unit = {}
) {
    withContext(Dispatchers.Main) {
        onProgress("Restoring vault. Keep HAT open.")
    }
    val report = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { repository.restoreSecureVault(it, context.cacheDir) }
        } catch (e: Exception) {
            HatProbe.failure("vault.restore", e)
            HatLogger.logError("VaultRestore", "restore failed", e)
            null
        }
    }
    withContext(Dispatchers.Main) {
        onProgress(null)
        if (report != null && report.success) {
            android.widget.Toast.makeText(
                context,
                "Vault restored. Label rows +${report.offlineMerged}, raw events +${report.rawMerged}. Overlaps skipped: ${report.offlineSkipped} labels. Raw duplicates skipped: ${report.rawSkipped}. Restarting safely...",
                android.widget.Toast.LENGTH_LONG
            ).show()
            delay(1000)
            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val componentName = intent?.component
            val restartIntent = Intent.makeRestartActivityTask(componentName)
            context.startActivity(restartIntent)
            Runtime.getRuntime().exit(0)
        } else {
            val counts = report?.let {
                " (${it.offlineMerged} label rows and ${it.rawMerged} raw events merged; ${it.offlineSkipped} labels and ${it.rawSkipped} raw skipped)"
            } ?: ""
            val preferences = if (report?.preferencesRestored == false) " Settings could not be restored." else ""
            android.widget.Toast.makeText(
                context,
                "Restore incomplete: some data could not be restored. Nothing existing was deleted, but the vault was not fully applied.$counts$preferences",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
}
