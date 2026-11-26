package andromedvn.heuristic.activity.tracker.utils

import android.util.Log
import java.util.concurrent.atomic.AtomicLong
import andromedvn.heuristic.activity.tracker.BuildConfig

/** Debug-only structured breadcrumbs. Never transmits data anywhere. */
object HatProbe {
    private const val TAG = "HAT_PROBE"
    private val sequence = AtomicLong(0L)

    fun event(operation: String, vararg fields: Pair<String, Any?>) {
        if (!BuildConfig.DEBUG) return
        val details = fields.joinToString(" ") { (key, value) ->
            val text = value?.toString()?.replace(Regex("\\s+"), " ")?.take(240) ?: "null"
            "$key=$text"
        }
        Log.i(TAG, "seq=${sequence.incrementAndGet()} op=$operation $details")
    }

    fun failure(operation: String, error: Throwable, vararg fields: Pair<String, Any?>) {
        if (!BuildConfig.DEBUG) return
        event(operation, *fields, "error" to (error.message ?: error.javaClass.simpleName))
        Log.e(TAG, "stack=${error.stackTraceToString().take(4000)}")
    }
}
