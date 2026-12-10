package com.example.core.attachments

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.data.db.AttachmentEntity
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed class AttachmentCopyResult {
    data class Success(val attachment: AttachmentEntity) : AttachmentCopyResult()
    data object FileTooLarge : AttachmentCopyResult()
    data object InsufficientSpace : AttachmentCopyResult()
    data object CopyFailed : AttachmentCopyResult()
}

class AttachmentStorageManager(private val context: Context) {

    companion object {
        const val MAX_FILE_SIZE_BYTES = 25L * 1024L * 1024L // 25 MB
        private const val DIR_NAME = "attachments"
    }

    val attachmentsDir: File
        get() = File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    fun fileFor(attachment: AttachmentEntity): File =
        File(attachmentsDir, attachment.storageFileName)

    fun copyFromUri(uri: Uri, taskId: String): AttachmentCopyResult {
        var tempFile: File? = null
        var finalFile: File? = null
        return try {
            val resolver = context.contentResolver
            var displayName = "attachment"
            var declaredSize = -1L

            runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (nameIdx >= 0) {
                                displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: displayName
                            }
                            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                                declaredSize = cursor.getLong(sizeIdx)
                            }
                        }
                    }
            }

            if (declaredSize > MAX_FILE_SIZE_BYTES) {
                return AttachmentCopyResult.FileTooLarge
            }

            val availableBytes = runCatching {
                val stat = StatFs(attachmentsDir.absolutePath)
                stat.availableBytes
            }.getOrDefault(Long.MAX_VALUE)

            if (declaredSize > 0 && declaredSize + (1024 * 1024) > availableBytes) {
                return AttachmentCopyResult.InsufficientSpace
            }

            val mimeType = runCatching { resolver.getType(uri) }.getOrNull() ?: "application/octet-stream"
            val ext = displayName.substringAfterLast('.', "").lowercase().take(10)
                .filter { it.isLetterOrDigit() }
            val storageName = if (ext.isNotEmpty()) "${UUID.randomUUID()}.$ext" else UUID.randomUUID().toString()
            val tmp = File(attachmentsDir, "$storageName.tmp")
            val target = File(attachmentsDir, storageName)
            tempFile = tmp
            finalFile = target

            val input = resolver.openInputStream(uri) ?: return AttachmentCopyResult.CopyFailed
            var totalRead = 0L
            input.use { inStream ->
                FileOutputStream(tmp).use { outStream ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = inStream.read(buffer)
                        if (read < 0) break
                        totalRead += read
                        if (totalRead > MAX_FILE_SIZE_BYTES) {
                            tmp.delete()
                            return AttachmentCopyResult.FileTooLarge
                        }
                        outStream.write(buffer, 0, read)
                    }
                    runCatching { outStream.fd.sync() }
                }
            }
            if (totalRead == 0L && declaredSize > 0L) {
                tmp.delete()
                return AttachmentCopyResult.CopyFailed
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            AttachmentCopyResult.Success(
                AttachmentEntity(
                    id = UUID.randomUUID().toString(),
                    taskId = taskId,
                    originalName = displayName,
                    mimeType = mimeType,
                    sizeBytes = target.length(),
                    storageFileName = storageName,
                )
            )
        } catch (_: Throwable) {
            runCatching { tempFile?.delete() }
            runCatching { finalFile?.delete() }
            AttachmentCopyResult.CopyFailed
        }
    }

    fun copyCustomReminderSound(uri: Uri): Pair<String, String>? {
        return runCatching {
            val resolver = context.contentResolver
            var displayName = "Custom Sound"
            runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) displayName = c.getString(idx)?.takeIf { it.isNotBlank() } ?: displayName
                    }
                }
            }
            val dir = File(context.filesDir, "sounds").apply { if (!exists()) mkdirs() }
            dir.listFiles()?.forEach { runCatching { it.delete() } }
            val ext = displayName.substringAfterLast('.', "mp3").lowercase().take(8).filter { it.isLetterOrDigit() }
                .ifBlank { "mp3" }
            val target = File(dir, "custom_reminder_${System.currentTimeMillis()}.$ext")
            val input = resolver.openInputStream(uri) ?: return null
            var total = 0L
            input.use { inStream ->
                FileOutputStream(target).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val r = inStream.read(buf)
                        if (r < 0) break
                        total += r
                        if (total > MAX_FILE_SIZE_BYTES) {
                            target.delete()
                            return null
                        }
                        out.write(buf, 0, r)
                    }
                    runCatching { out.fd.sync() }
                }
            }
            if (total == 0L) {
                target.delete()
                return null
            }
            val providerUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
            runCatching {
                context.grantUriPermission("com.android.systemui", providerUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            providerUri.toString() to displayName
        }.getOrNull()
    }

    fun deleteFileSafely(storageFileName: String) {
        val target = File(attachmentsDir, storageFileName)
        if (target.exists()) {
            runCatching { target.delete() }
        }
    }

    fun totalStorageBytes(): Long {
        return attachmentsDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") }
            ?.sumOf { it.length() } ?: 0L
    }

    /**
     * Only deletes files that are NOT referenced in [referencedFileNames] and older than [graceMillis]
     * so in-flight copies or valid attachments are never removed accidentally.
     */
    fun cleanupOrphanFiles(referencedFileNames: Set<String>, graceMillis: Long = 60_000L): Int {
        val now = System.currentTimeMillis()
        var deleted = 0
        attachmentsDir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            val isStale = (now - file.lastModified()) > graceMillis
            if (isStale && file.name !in referencedFileNames) {
                if (file.delete()) deleted++
            }
        }
        return deleted
    }

    fun buildOpenIntent(attachment: AttachmentEntity): Intent? {
        val file = fileFor(attachment)
        if (!file.exists()) return null
        val uri = runCatching { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file) }.getOrNull()
            ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, attachment.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildShareIntent(attachment: AttachmentEntity): Intent? {
        val file = fileFor(attachment)
        if (!file.exists()) return null
        val uri = runCatching { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file) }.getOrNull()
            ?: return null
        return Intent(Intent.ACTION_SEND).apply {
            type = attachment.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, attachment.originalName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
