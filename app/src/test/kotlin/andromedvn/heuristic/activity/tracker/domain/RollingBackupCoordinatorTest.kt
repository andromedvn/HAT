package andromedvn.heuristic.activity.tracker.domain

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RollingBackupCoordinatorTest {
    private class FakeTarget(
        initialCurrent: String? = "good-current",
        initialPrevious: String? = "older"
    ) : AutoBackupTarget {
        val files = linkedMapOf<String, String>().apply {
            initialCurrent?.let { put(AUTO_BACKUP_NAME, it) }
            initialPrevious?.let { put(AUTO_BACKUP_PREVIOUS_NAME, it) }
        }
        var failPromotion = false
        var failRollback = false

        override fun openPendingOutput(): OutputStream {
            val pending = AUTO_BACKUP_PENDING_NAME
            files.remove(pending)
            return object : ByteArrayOutputStream() {
                override fun close() {
                    super.close()
                    if (toString().isNotEmpty()) files[pending] = toString()
                }
            }
        }

        override fun openPendingInput(): InputStream? =
            files[AUTO_BACKUP_PENDING_NAME]?.let { ByteArrayInputStream(it.toByteArray()) }

        override fun deletePending(): Boolean {
            files.remove(AUTO_BACKUP_PENDING_NAME)
            return true
        }

        override fun moveCurrentToPrevious(): Boolean {
            val current = files[AUTO_BACKUP_NAME] ?: return true
            files.remove(AUTO_BACKUP_PREVIOUS_NAME)
            files[AUTO_BACKUP_PREVIOUS_NAME] = current
            files.remove(AUTO_BACKUP_NAME)
            return true
        }

        override fun movePendingToCurrent(): Boolean {
            if (failPromotion) return false
            val pending = files[AUTO_BACKUP_PENDING_NAME] ?: return false
            files[AUTO_BACKUP_NAME] = pending
            files.remove(AUTO_BACKUP_PENDING_NAME)
            return true
        }

        override fun restorePreviousToCurrent(): Boolean {
            if (failRollback) return false
            val previous = files[AUTO_BACKUP_PREVIOUS_NAME] ?: return false
            files[AUTO_BACKUP_NAME] = previous
            files.remove(AUTO_BACKUP_PREVIOUS_NAME)
            return true
        }
    }

    private fun coordinator(target: AutoBackupTarget) = object {
        fun finish(
            export: (OutputStream) -> Boolean,
            validate: (InputStream) -> Boolean
        ): Boolean = runBlocking {
            RollingBackupCoordinator(target).finish(export, validate)
        }
    }

    @Test
    fun `export failure preserves the last good current and previous vaults`() {
        val target = FakeTarget()
        val ok = coordinator(target).finish(
            export = { false },
            validate = { true }
        )
        assertFalse(ok)
        assertEquals("good-current", target.files[AUTO_BACKUP_NAME])
        assertEquals("older", target.files[AUTO_BACKUP_PREVIOUS_NAME])
        assertFalse(target.files.containsKey(AUTO_BACKUP_PENDING_NAME))
    }

    @Test
    fun `invalid new vault never displaces the last good current vault`() {
        val target = FakeTarget()
        val ok = coordinator(target).finish(
            export = { output -> output.write("corrupt-new".toByteArray()); true },
            validate = { false }
        )
        assertFalse(ok)
        assertEquals("good-current", target.files[AUTO_BACKUP_NAME])
        assertEquals("older", target.files[AUTO_BACKUP_PREVIOUS_NAME])
        assertFalse(target.files.containsKey(AUTO_BACKUP_PENDING_NAME))
    }

    @Test
    fun `promotion failure restores the previous current vault`() {
        val target = FakeTarget().apply { failPromotion = true }
        val ok = coordinator(target).finish(
            export = { output -> output.write("valid-new".toByteArray()); true },
            validate = { true }
        )
        assertFalse(ok)
        assertEquals("good-current", target.files[AUTO_BACKUP_NAME])
        assertFalse(target.files.containsKey(AUTO_BACKUP_PENDING_NAME))
    }

    @Test
    fun `rollback failure keeps both recovery artifacts`() {
        val target = FakeTarget().apply {
            failPromotion = true
            failRollback = true
        }
        val ok = coordinator(target).finish(
            export = { output -> output.write("valid-new".toByteArray()); true },
            validate = { true }
        )
        assertFalse(ok)
        assertFalse(target.files.containsKey(AUTO_BACKUP_NAME))
        assertEquals("good-current", target.files[AUTO_BACKUP_PREVIOUS_NAME])
        assertEquals("valid-new", target.files[AUTO_BACKUP_PENDING_NAME])
    }

    @Test
    fun `valid export becomes current and previous good vault is retained`() {
        val target = FakeTarget()
        val ok = coordinator(target).finish(
            export = { output -> output.write("valid-new".toByteArray()); true },
            validate = { true }
        )
        assertTrue(ok)
        assertEquals("valid-new", target.files[AUTO_BACKUP_NAME])
        assertEquals("good-current", target.files[AUTO_BACKUP_PREVIOUS_NAME])
        assertFalse(target.files.containsKey(AUTO_BACKUP_PENDING_NAME))
    }
}
