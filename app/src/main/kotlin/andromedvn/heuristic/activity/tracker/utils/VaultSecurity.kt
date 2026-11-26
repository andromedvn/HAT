package andromedvn.heuristic.activity.tracker.utils

import android.util.Base64
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.security.MessageDigest

object VaultSecurity {
    // Note: This is an integrity key, not cryptographic security against the device owner.
    // Tying this to hardware IDs would permanently break cross-device vault migration.
    private const val SECRET_KEY = "HAT_HEURISTIC_VAULT_SECURE_KEY_V1"
    const val AUTO_BACKUP_NAME = "HAT_AutoBackup.zip"
    private const val ALGORITHM = "HmacSHA256"

    private fun getMac(): Mac {
        val mac = Mac.getInstance(ALGORITHM)
        mac.init(SecretKeySpec(SECRET_KEY.toByteArray(Charsets.UTF_8), ALGORITHM))
        return mac
    }

    fun exportMasterVault(outputStream: OutputStream, dbFile: File, prefsJson: String) {
        HatProbe.event("vault.zip.begin", "db_bytes" to dbFile.length())
        val mac = getMac()

        ZipOutputStream(outputStream).use { zos ->
            zos.putNextEntry(ZipEntry("preferences.json"))
            val prefsBytes = prefsJson.toByteArray(Charsets.UTF_8)
            zos.write(prefsBytes)
            mac.update(prefsBytes)
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("database.db"))
            FileInputStream(dbFile).use { fis ->
                val buffer = ByteArray(8192)
                var read: Int
                while (fis.read(buffer).also { read = it } != -1) {
                    zos.write(buffer, 0, read)
                    mac.update(buffer, 0, read)
                }
            }
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("signature.txt"))
            val signature = Base64.encodeToString(mac.doFinal(), Base64.NO_WRAP)
            zos.write(signature.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        HatProbe.event("vault.zip.complete")
    }

    /**
     * Rolling Vault (r12p): open (or create) HAT_AutoBackup.zip inside the
     * user-picked SAF tree and hand the caller its output stream. The same
     * document is reused every run, so a schedule overwrites one file instead
     * of accumulating them. Returns null when the tree is gone (user deleted
     * the folder or revoked the permission) or anything fails.
     */
    fun openAutoBackupStream(context: android.content.Context, treeUriString: String): OutputStream? {
        return try {
            val treeUri = android.net.Uri.parse(treeUriString)
            val docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
            val dirUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val resolver = context.contentResolver
            val children = resolver.query(
                android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId),
                arrayOf(android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null
            )
            var docUri: android.net.Uri? = null
            children?.use { c ->
                while (c.moveToNext()) {
                    if (c.getString(1) == AUTO_BACKUP_NAME) {
                        docUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, c.getString(0))
                        break
                    }
                }
            }
            val target = docUri ?: android.provider.DocumentsContract.createDocument(
                resolver, dirUri, "application/zip", AUTO_BACKUP_NAME)
            target?.let {
                HatProbe.event("vault.auto.open_truncate")
                resolver.openOutputStream(it, "wt")
            }
        } catch (e: Exception) {
            HatLogger.logError("VaultSecurity", "Rolling Vault open failed: ${e.message}")
            null
        }
    }

    fun importMasterVault(inputStream: InputStream, tempDir: File): Pair<File, String>? {
        val mac = getMac()
        var prefsStr: String? = null
        var signatureStr: String? = null
        val dbTempFile = File(tempDir, "temp_restore.db")

        try {
            val canonicalTempDir = tempDir.canonicalPath

            ZipInputStream(inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    // SECURITY PATCH: Zip-Slip Prevention (Canonical Path Validation)
                    val targetFile = File(tempDir, entry.name)
                    val canonicalTarget = targetFile.canonicalPath
                    // The separator matters: without it, a sibling directory
                    // whose name merely STARTS WITH the temp dir's name (e.g.
                    // tempDir "vault_tmp" vs a crafted "../vault_tmp2/x.db")
                    // passes the prefix check and escapes. An entry exactly AT
                    // the temp dir itself is not a file write and stays legal.
                    if (canonicalTarget != canonicalTempDir &&
                        !canonicalTarget.startsWith(canonicalTempDir + File.separator)
                    ) {
                        HatLogger.logError("VaultSecurity", "Zip Slip blocked: Extracted file path traverses outside temp directory -> ${entry.name}")
                        zis.closeEntry()
                        entry = zis.nextEntry
                        continue
                    }

                    when (entry.name) {
                        "preferences.json" -> {
                            val bytes = zis.readBytes()
                            prefsStr = String(bytes, Charsets.UTF_8)
                            mac.update(bytes)
                        }
                        "database.db" -> {
                            FileOutputStream(dbTempFile).use { fos ->
                                val buffer = ByteArray(8192)
                                var read: Int
                                while (zis.read(buffer).also { read = it } != -1) {
                                    fos.write(buffer, 0, read)
                                    mac.update(buffer, 0, read)
                                }
                            }
                        }
                        "signature.txt" -> {
                            signatureStr = String(zis.readBytes(), Charsets.UTF_8)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (prefsStr != null && dbTempFile.exists() && signatureStr != null) {
                val calculatedSig = Base64.encodeToString(mac.doFinal(), Base64.NO_WRAP)
                // Constant-time comparison: String == short-circuits on the
                // first differing byte, which leaks how many leading bytes of
                // a forged signature match. MessageDigest.isEqual does not.
                if (MessageDigest.isEqual(
                        calculatedSig.toByteArray(Charsets.UTF_8),
                        signatureStr.toByteArray(Charsets.UTF_8)
                    )
                ) {
                    HatProbe.event("vault.import.signature", "ok" to true)
                    HatLogger.log("VaultSecurity: Signature verified.")
                    return Pair(dbTempFile, prefsStr)
                } else {
                    HatProbe.event("vault.import.signature", "ok" to false)
                    HatLogger.logError("VaultSecurity", "Signature mismatch. Expected: $signatureStr, Calculated: $calculatedSig")
                }
            } else {
                HatLogger.logError("VaultSecurity", "Missing required vault files. Prefs=${prefsStr != null}, DB=${dbTempFile.exists()}, Sig=${signatureStr != null}")
            }
        } catch (e: Exception) {
            HatLogger.logError("VaultSecurity", "Exception during Zip Extraction", e)
        }
        
        if (dbTempFile.exists()) dbTempFile.delete()
        return null
    }
}
