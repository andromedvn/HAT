package andromedvn.heuristic.activity.tracker.utils

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import andromedvn.heuristic.activity.tracker.domain.AUTO_BACKUP_NAME
import andromedvn.heuristic.activity.tracker.domain.AUTO_BACKUP_PENDING_NAME
import andromedvn.heuristic.activity.tracker.domain.AUTO_BACKUP_PREVIOUS_NAME
import andromedvn.heuristic.activity.tracker.domain.AutoBackupTarget
import java.io.InputStream
import java.io.OutputStream

/** Storage Access Framework implementation of the rolling-backup target. */
class SafAutoBackupTarget(context: Context, treeUri: String) : AutoBackupTarget {
    private val resolver = context.contentResolver
    private val tree = Uri.parse(treeUri)
    private val directory: Uri = DocumentsContract.buildDocumentUriUsingTree(
        tree,
        DocumentsContract.getTreeDocumentId(tree)
    )

    private fun find(name: String): Uri? {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        var cursor = try {
            resolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
        } catch (e: Exception) {
            null
        }
        cursor?.use {
            while (it.moveToNext()) {
                if (name == it.getString(1)) return DocumentsContract.buildDocumentUriUsingTree(tree, it.getString(0))
            }
        }
        return null
    }

    private fun delete(uri: Uri?): Boolean =
        try {
            uri == null || DocumentsContract.deleteDocument(resolver, uri)
        } catch (e: Exception) {
            false
        }

    override fun openPendingOutput(): OutputStream? = try {
        delete(find(AUTO_BACKUP_PENDING_NAME))
        val pending = DocumentsContract.createDocument(resolver, directory, "application/zip", AUTO_BACKUP_PENDING_NAME)
        pending?.let { resolver.openOutputStream(it, "wt") }
    } catch (e: Exception) {
        HatProbe.failure("backup.pending.open", e)
        null
    }

    override fun openPendingInput(): InputStream? = try {
        find(AUTO_BACKUP_PENDING_NAME)?.let { resolver.openInputStream(it) }
    } catch (e: Exception) {
        HatProbe.failure("backup.pending.read", e)
        null
    }

    override fun deletePending(): Boolean = delete(find(AUTO_BACKUP_PENDING_NAME))

    override fun moveCurrentToPrevious(): Boolean = try {
        val current = find(AUTO_BACKUP_NAME) ?: return true
        if (!delete(find(AUTO_BACKUP_PREVIOUS_NAME))) return false
        DocumentsContract.renameDocument(resolver, current, AUTO_BACKUP_PREVIOUS_NAME) != null
    } catch (e: Exception) {
        HatProbe.failure("backup.current.to_previous", e)
        false
    }

    override fun movePendingToCurrent(): Boolean = try {
        val pending = find(AUTO_BACKUP_PENDING_NAME) ?: return false
        DocumentsContract.renameDocument(resolver, pending, AUTO_BACKUP_NAME) != null
    } catch (e: Exception) {
        HatProbe.failure("backup.pending.to_current", e)
        false
    }

    override fun restorePreviousToCurrent(): Boolean = try {
        if (find(AUTO_BACKUP_NAME) != null) return true
        val previous = find(AUTO_BACKUP_PREVIOUS_NAME) ?: return false
        DocumentsContract.renameDocument(resolver, previous, AUTO_BACKUP_NAME) != null
    } catch (e: Exception) {
        HatProbe.failure("backup.previous.restore", e)
        false
    }
}
