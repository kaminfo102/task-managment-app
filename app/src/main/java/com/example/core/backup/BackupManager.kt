package com.example.core.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.core.attachments.AttachmentStorageManager
import com.example.data.db.AttachmentEntity
import com.example.data.db.GoalEntity
import com.example.data.db.MilestoneEntity
import com.example.data.db.RecurrenceExceptionEntity
import com.example.data.db.RoozchinDao
import com.example.data.db.TaskChecklistItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskOccurrenceCompletionEntity
import com.example.data.preferences.PortableSettingsSnapshot
import com.example.data.preferences.UserPreferencesRepository
import java.io.File
import java.io.FileOutputStream

class BackupManager(
    private val context: Context,
    private val dao: RoozchinDao,
    private val prefsRepo: UserPreferencesRepository,
    private val attachmentManager: AttachmentStorageManager,
) {
    private val engine = BackupRestoreEngine(
        dataStore = object : BackupDataStore {
            override suspend fun readSnapshot(): BackupDatabaseSnapshot {
                return BackupDatabaseSnapshot(
                    settings = prefsRepo.exportPortableSnapshot(),
                    goals = dao.getAllGoalsOnce(),
                    milestones = dao.getAllMilestonesOnce(),
                    tasks = dao.getAllTasksOnce(),
                    checklistItems = dao.getAllChecklistItemsOnce(),
                    occurrenceCompletions = dao.getAllOccurrenceCompletionsOnce(),
                    recurrenceExceptions = dao.getAllRecurrenceExceptionsOnce(),
                    attachmentMetas = dao.getAllAttachmentsOnce(),
                )
            }

            override suspend fun replaceAllDataAtomic(
                goals: List<GoalEntity>,
                milestones: List<MilestoneEntity>,
                tasks: List<TaskEntity>,
                checklistItems: List<TaskChecklistItemEntity>,
                occurrenceCompletions: List<TaskOccurrenceCompletionEntity>,
                recurrenceExceptions: List<RecurrenceExceptionEntity>,
                attachments: List<AttachmentEntity>,
            ) {
                dao.replaceAllDataAtomic(
                    goals = goals,
                    milestones = milestones,
                    tasks = tasks,
                    checklistItems = checklistItems,
                    occurrenceCompletions = occurrenceCompletions,
                    recurrenceExceptions = recurrenceExceptions,
                    attachments = attachments,
                )
            }

            override suspend fun applyPortableSettings(settings: PortableSettingsSnapshot) {
                prefsRepo.applyPortableSnapshot(settings)
            }
        },
        attachmentsDir = attachmentManager.attachmentsDir,
        tempWorkRootDir = context.cacheDir,
    )

    companion object {
        const val MAX_BACKUP_BYTES = BackupRestoreEngine.MAX_BACKUP_BYTES
        private const val SHARE_DIR = "backup_share"
    }

    suspend fun createEncryptedBackupBytes(passphrase: String): ByteArray =
        engine.createEncryptedBackupBytes(passphrase)

    suspend fun exportToUri(uri: Uri, passphrase: String): Boolean {
        return runCatching {
            val bytes = createEncryptedBackupBytes(passphrase)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: return false
            prefsRepo.setLastBackupMillis(System.currentTimeMillis())
            true
        }.getOrDefault(false)
    }

    /**
     * Zero-permission fallback when the Android Document Picker is unavailable:
     * writes into MediaStore Downloads on Android 10+ (API 29+) or app external/internal backups directory.
     */
    suspend fun exportToLocalFallback(passphrase: String, fileName: String): String? {
        return runCatching {
            val bytes = createEncryptedBackupBytes(passphrase)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Roozchin")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    val wrote = runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(bytes)
                            out.flush()
                        } != null
                    }.getOrDefault(false)
                    if (wrote) {
                        prefsRepo.setLastBackupMillis(System.currentTimeMillis())
                        return "Downloads/Roozchin/$fileName"
                    }
                }
            }
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "backups")
            if (!baseDir.exists()) baseDir.mkdirs()
            val target = File(baseDir, fileName)
            FileOutputStream(target).use { out ->
                out.write(bytes)
                out.fd.sync()
            }
            prefsRepo.setLastBackupMillis(System.currentTimeMillis())
            target.name
        }.getOrNull()
    }

    suspend fun exportToShareFile(passphrase: String, fileName: String): File? {
        return runCatching {
            val bytes = createEncryptedBackupBytes(passphrase)
            val shareDir = File(context.cacheDir, SHARE_DIR).apply {
                if (!exists()) mkdirs()
                listFiles()?.forEach { it.delete() }
            }
            val target = File(shareDir, fileName)
            FileOutputStream(target).use { out ->
                out.write(bytes)
                out.fd.sync()
            }
            prefsRepo.setLastBackupMillis(System.currentTimeMillis())
            target
        }.getOrNull()
    }

    fun inspectEncryptedBackupBytes(bytes: ByteArray, passphrase: String): RestoreInspectResult =
        engine.inspectEncryptedBackupBytes(bytes, passphrase)

    fun inspectFromUri(uri: Uri, passphrase: String): RestoreInspectResult {
        return runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: return RestoreInspectResult.InvalidOrWrongPassword
            engine.inspectFromStream(input, passphrase)
        }.getOrDefault(RestoreInspectResult.InvalidOrWrongPassword)
    }

    suspend fun applyRestoreWithRollback(
        document: BackupDocument,
        simulateFailureAfterStage: Boolean = false,
        simulateFailureAfterDbWrite: Boolean = false,
    ): RestoreApplyResult = engine.applyRestoreWithRollback(
        document = document,
        simulateFailureAfterStage = simulateFailureAfterStage,
        simulateFailureAfterDbWrite = simulateFailureAfterDbWrite,
    )
}
