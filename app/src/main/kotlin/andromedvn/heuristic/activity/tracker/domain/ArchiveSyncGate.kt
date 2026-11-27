package andromedvn.heuristic.activity.tracker.domain

import java.util.concurrent.atomic.AtomicBoolean

/** Process-wide archive ownership shared by every repository instance. */
class ArchiveSyncGate {
    @PublishedApi
    internal val running = AtomicBoolean(false)

    inline fun tryRun(block: () -> Unit): ArchiveSyncResult {
        if (!running.compareAndSet(false, true)) return ArchiveSyncResult.BUSY
        return try {
            block()
            ArchiveSyncResult.COMPLETED
        } finally {
            running.set(false)
        }
    }
}
