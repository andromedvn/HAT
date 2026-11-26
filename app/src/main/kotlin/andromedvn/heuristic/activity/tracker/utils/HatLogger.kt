package andromedvn.heuristic.activity.tracker.utils

import android.content.Context
import android.content.Intent
import android.util.Log
import andromedvn.heuristic.activity.tracker.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

object HatLogger {
    private const val MAX_BREADCRUMBS = 50

    /**
     * One home for the diagnostics store names and the rotation rule: the
     * writers here and the readers (getDiagnosticLogs/getCrashLogs/clearLogs)
     * plus CrashRecoveryActivity's reset must agree. Rename here, update the
     * reset screen's literal list.
     */
    const val DIAGNOSTICS_DIR = "diagnostics"
    const val DIAGNOSTIC_EVENTS_FILE = "diagnostic_events.txt"
    const val BACKGROUND_LEDGER_FILE = "background_worker_ledger.txt"
    const val CRASH_LOGS_DIR = "crash_logs"
    private const val MAX_LOG_FILE_BYTES = 1024L * 1024L
    private val breadcrumbs = ArrayDeque<String>(MAX_BREADCRUMBS)
    private var defaultHandler: Thread.UncaughtExceptionHandler? = null
    private var isCrashHandling = false
    private var appContext: Context? = null

    fun log(message: String) {
        if (BuildConfig.DEBUG) Log.d("HAT_LOG", message)
        if (isCrashHandling) return
        synchronized(breadcrumbs) {
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date())
            if (breadcrumbs.size >= MAX_BREADCRUMBS) {
                breadcrumbs.removeFirst()
            }
            breadcrumbs.addLast("[$timestamp] $message")
        }
    }

    // NON-FATAL EVENT LOGGER: Appends to a persistent file for logic/UI diagnostics
    fun logError(tag: String, message: String, e: Throwable? = null) {
        if (BuildConfig.DEBUG) Log.e("HAT_ERROR", "$tag: $message", e)
        log("ERROR [$tag]: $message")
        val ctx = appContext ?: return
        try {
            val dir = File(ctx.filesDir, DIAGNOSTICS_DIR)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, DIAGNOSTIC_EVENTS_FILE)
            if (file.exists() && file.length() > MAX_LOG_FILE_BYTES) file.delete()
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date())
            file.appendText("[$timestamp] [$tag] $message\n")
            e?.let { file.appendText("${it.stackTraceToString()}\n") }
        } catch (ex: Exception) {}
    }

    // Background ledger: worker actions that never belong in UI breadcrumbs.
    fun logBackgroundEvent(tag: String, message: String) {
        log("BACKGROUND [$tag]: $message")
        val ctx = appContext ?: return
        try {
            val dir = File(ctx.filesDir, DIAGNOSTICS_DIR)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, BACKGROUND_LEDGER_FILE)
            if (file.exists() && file.length() > MAX_LOG_FILE_BYTES) file.delete()
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            file.appendText("[$timestamp] [$tag] $message\n")
        } catch (ex: Exception) {}
    }

    fun setupCrashHandler(context: Context) {
        if (defaultHandler != null) return
        appContext = context.applicationContext
        defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            if (isCrashHandling) return@setDefaultUncaughtExceptionHandler
            isCrashHandling = true
            
            try {
                val logFileName = saveCrashLog(context, thread, throwable)
                val intent = Intent(context, andromedvn.heuristic.activity.tracker.CrashRecoveryActivity::class.java).apply {
                    putExtra("LOG_FILE", logFileName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                defaultHandler?.uncaughtException(thread, throwable)
            } finally {
                exitProcess(1)
            }
        }
        log("Crash handler initialized. Escape Hatch armed.")
    }

    private fun saveCrashLog(context: Context, thread: Thread, throwable: Throwable): String {
        val dir = File(context.filesDir, CRASH_LOGS_DIR)
        if (!dir.exists()) dir.mkdirs()
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "crash_$timestamp.txt"
        val file = File(dir, fileName)
        
        PrintWriter(file).use { writer ->
            writer.println("--- HAT FATAL EXCEPTION LOG ---")
            writer.println("Device OS: Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
            writer.println("Manufacturer: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
            writer.println("Thread: ${thread.name}")
            writer.println("Time: $timestamp")
            writer.println("\n--- BREADCRUMBS (Last $MAX_BREADCRUMBS) ---")
            synchronized(breadcrumbs) { breadcrumbs.forEach { writer.println(it) } }
            writer.println("\n--- STACKTRACE ---")
            throwable.printStackTrace(writer)
        }
        return fileName
    }

    fun getCrashLogs(context: Context): List<File> {
        val dir = File(context.filesDir, CRASH_LOGS_DIR)
        return if (dir.exists()) dir.listFiles()?.toList()?.sortedByDescending { it.lastModified() } ?: emptyList() else emptyList()
    }
    
    fun getDiagnosticLogs(context: Context): List<File> {
        val diagFile = File(File(context.filesDir, DIAGNOSTICS_DIR), DIAGNOSTIC_EVENTS_FILE)
        val bgFile = File(File(context.filesDir, DIAGNOSTICS_DIR), BACKGROUND_LEDGER_FILE)
        return listOfNotNull(
            diagFile.takeIf { it.exists() },
            bgFile.takeIf { it.exists() }
        )
    }

    fun clearLogs(context: Context) {
        val crashDir = File(context.filesDir, CRASH_LOGS_DIR)
        if (crashDir.exists()) crashDir.listFiles()?.forEach { it.delete() }
        val diagDir = File(context.filesDir, DIAGNOSTICS_DIR)
        if (diagDir.exists()) diagDir.listFiles()?.forEach { it.delete() }
        // These are local diagnostic logs, never telemetry: nothing here has
        // ever left the device (docs audit, 2026-10-21).
        log("All diagnostic logs cleared")
    }
}
