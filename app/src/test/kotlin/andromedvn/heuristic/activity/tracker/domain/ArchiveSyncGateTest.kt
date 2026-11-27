package andromedvn.heuristic.activity.tracker.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ArchiveSyncGateTest {
    @Test
    fun `second archive attempt is busy while first attempt holds the gate`() {
        val gate = ArchiveSyncGate()
        var nested: ArchiveSyncResult? = null

        val first = gate.tryRun {
            nested = gate.tryRun { }
        }

        assertEquals(ArchiveSyncResult.COMPLETED, first)
        assertEquals(ArchiveSyncResult.BUSY, nested)
    }

    @Test
    fun `gate is released after an archive failure`() {
        val gate = ArchiveSyncGate()
        try {
            gate.tryRun { error("simulated archive failure") }
        } catch (_: IllegalStateException) {
            // expected
        }

        assertEquals(ArchiveSyncResult.COMPLETED, gate.tryRun { })
    }
}
