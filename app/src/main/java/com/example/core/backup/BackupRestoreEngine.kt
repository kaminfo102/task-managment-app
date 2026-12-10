package com.example.core.backup

import com.example.data.db.AttachmentEntity
import com.example.data.db.GoalEntity
import com.example.data.db.MilestoneEntity
import com.example.data.db.RecurrenceExceptionEntity
import com.example.data.db.TaskChecklistItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskOccurrenceCompletionEntity
import com.example.data.preferences.PortableSettingsSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

@Serializable
data class BackupManifest(
    val schemaVersion: Int = 1,
    val appName: String = "Roozchin",
    val exportedAtMillis: Long,
    val taskCount: Int,
    val goalCount: Int,
    val milestoneCount: Int,
    val attachmentCount: Int,
    val totalAttachmentBytes: Long = 0L,
    val payloadSha256: String,
)

@Serializable
data class AttachmentPayload(
    val metadata: AttachmentEntity,
    val contentBase64: String,
    val sha256: String = "",
)

@Serializable
data class BackupPayload(
    val settings: PortableSettingsSnapshot,
    val goals: List<GoalEntity>,
    val milestones: List<MilestoneEntity>,
    val tasks: List<TaskEntity>,
    val checklistItems: List<TaskChecklistItemEntity>,
    val occurrenceCompletions: List<TaskOccurrenceCompletionEntity>,
    val recurrenceExceptions: List<RecurrenceExceptionEntity>,
    val attachments: List<AttachmentPayload>,
)

@Serializable
data class BackupDocument(
    val manifest: BackupManifest,
    val payload: BackupPayload,
)

@Serializable
data class EncryptedBackupEnvelope(
    val format: String = "roozchin_backup",
    val version: Int = 1,
    val kdf: String = "PBKDF2WithHmacSHA256",
    val iterations: Int = BackupCrypto.PBKDF2_ITERATIONS,
    val cipher: String = "AES/GCM/NoPadding",
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String,
)

sealed class RestoreInspectResult {
    data class Ready(
        val manifest: BackupManifest,
        val document: BackupDocument,
    ) : RestoreInspectResult()

    data object InvalidOrWrongPassword : RestoreInspectResult()
}

sealed class RestoreApplyResult {
    data object Success : RestoreApplyResult()
    data class FailedRolledBack(val reason: String) : RestoreApplyResult()
}

data class BackupDatabaseSnapshot(
    val settings: PortableSettingsSnapshot,
    val goals: List<GoalEntity>,
    val milestones: List<MilestoneEntity>,
    val tasks: List<TaskEntity>,
    val checklistItems: List<TaskChecklistItemEntity>,
    val occurrenceCompletions: List<TaskOccurrenceCompletionEntity>,
    val recurrenceExceptions: List<RecurrenceExceptionEntity>,
    val attachmentMetas: List<AttachmentEntity>,
)

interface BackupDataStore {
    suspend fun readSnapshot(): BackupDatabaseSnapshot

    suspend fun replaceAllDataAtomic(
        goals: List<GoalEntity>,
        milestones: List<MilestoneEntity>,
        tasks: List<TaskEntity>,
        checklistItems: List<TaskChecklistItemEntity>,
        occurrenceCompletions: List<TaskOccurrenceCompletionEntity>,
        recurrenceExceptions: List<RecurrenceExceptionEntity>,
        attachments: List<AttachmentEntity>,
    )

    suspend fun applyPortableSettings(settings: PortableSettingsSnapshot)
}

class BackupRestoreEngine(
    private val dataStore: BackupDataStore,
    private val attachmentsDir: File,
    private val tempWorkRootDir: File,
    private val pbkdf2Iterations: Int = BackupCrypto.PBKDF2_ITERATIONS,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MAX_BACKUP_BYTES = 120 * 1024 * 1024 // 120 MB safety guard
        private const val INSPECT_DIR = "restore_inspect"
    }

    suspend fun buildBackupDocument(nowMillis: Long = System.currentTimeMillis()): BackupDocument {
        val snapshot = dataStore.readSnapshot()
        val attachmentPayloads = snapshot.attachmentMetas.mapNotNull { meta ->
            val file = File(attachmentsDir, meta.storageFileName)
            if (!file.exists()) return@mapNotNull null
            val bytes = file.readBytes()
            AttachmentPayload(
                metadata = meta.copy(sizeBytes = bytes.size.toLong()),
                contentBase64 = BackupCrypto.encodeBase64(bytes),
                sha256 = BackupCrypto.sha256Hex(bytes),
            )
        }

        val payload = BackupPayload(
            settings = snapshot.settings,
            goals = snapshot.goals,
            milestones = snapshot.milestones,
            tasks = snapshot.tasks,
            checklistItems = snapshot.checklistItems,
            occurrenceCompletions = snapshot.occurrenceCompletions,
            recurrenceExceptions = snapshot.recurrenceExceptions,
            attachments = attachmentPayloads,
        )
        val payloadBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val manifest = BackupManifest(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAtMillis = nowMillis,
            taskCount = snapshot.tasks.size,
            goalCount = snapshot.goals.size,
            milestoneCount = snapshot.milestones.size,
            attachmentCount = attachmentPayloads.size,
            totalAttachmentBytes = attachmentPayloads.sumOf { it.metadata.sizeBytes },
            payloadSha256 = BackupCrypto.sha256Hex(payloadBytes),
        )
        return BackupDocument(manifest = manifest, payload = payload)
    }

    suspend fun createEncryptedBackupBytes(
        passphrase: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): ByteArray {
        require(passphrase.isNotBlank()) { "Passphrase must not be blank" }
        val doc = buildBackupDocument(nowMillis)
        val plaintext = json.encodeToString(doc).toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encryptAesGcm(plaintext, passphrase, iterations = pbkdf2Iterations)
        val envelope = EncryptedBackupEnvelope(
            iterations = encrypted.iterations,
            saltBase64 = encrypted.saltBase64,
            ivBase64 = encrypted.ivBase64,
            ciphertextBase64 = encrypted.ciphertextBase64,
        )
        return json.encodeToString(envelope).toByteArray(Charsets.UTF_8)
    }

    fun inspectEncryptedBackupBytes(bytes: ByteArray, passphrase: String): RestoreInspectResult {
        if (bytes.isEmpty() || bytes.size > MAX_BACKUP_BYTES || passphrase.isBlank()) {
            return RestoreInspectResult.InvalidOrWrongPassword
        }
        return runCatching {
            val envelope = json.decodeFromString<EncryptedBackupEnvelope>(String(bytes, Charsets.UTF_8))
            if (envelope.format != "roozchin_backup" || envelope.version !in 1..CURRENT_SCHEMA_VERSION) {
                return RestoreInspectResult.InvalidOrWrongPassword
            }
            val plaintext = BackupCrypto.decryptAesGcm(
                BackupCrypto.EncryptedPayload(
                    saltBase64 = envelope.saltBase64,
                    ivBase64 = envelope.ivBase64,
                    ciphertextBase64 = envelope.ciphertextBase64,
                    iterations = envelope.iterations,
                ),
                passphrase,
            )

            val doc = json.decodeFromString<BackupDocument>(String(plaintext, Charsets.UTF_8))
            if (doc.manifest.schemaVersion !in 1..CURRENT_SCHEMA_VERSION) {
                return RestoreInspectResult.InvalidOrWrongPassword
            }
            val computedSha = BackupCrypto.sha256Hex(json.encodeToString(doc.payload).toByteArray(Charsets.UTF_8))
            if (computedSha != doc.manifest.payloadSha256) {
                return RestoreInspectResult.InvalidOrWrongPassword
            }

            if (doc.payload.tasks.size != doc.manifest.taskCount ||
                doc.payload.goals.size != doc.manifest.goalCount ||
                doc.payload.milestones.size != doc.manifest.milestoneCount ||
                doc.payload.attachments.size != doc.manifest.attachmentCount
            ) {
                return RestoreInspectResult.InvalidOrWrongPassword
            }

            // Referential & attachment content checks
            val taskIds = doc.payload.tasks.map { it.id }.toSet()
            var totalBytes = 0L
            for (att in doc.payload.attachments) {
                if (att.metadata.taskId !in taskIds) {
                    return RestoreInspectResult.InvalidOrWrongPassword
                }
                if (att.contentBase64.isEmpty() && att.metadata.sizeBytes > 0L) {
                    return RestoreInspectResult.InvalidOrWrongPassword
                }
                val raw = BackupCrypto.decodeBase64(att.contentBase64)
                if (raw.size.toLong() != att.metadata.sizeBytes) {
                    return RestoreInspectResult.InvalidOrWrongPassword
                }
                if (att.sha256.isNotEmpty() && BackupCrypto.sha256Hex(raw) != att.sha256) {
                    return RestoreInspectResult.InvalidOrWrongPassword
                }
                totalBytes += raw.size.toLong()
            }
            if (doc.manifest.totalAttachmentBytes > 0L && totalBytes != doc.manifest.totalAttachmentBytes) {
                return RestoreInspectResult.InvalidOrWrongPassword
            }

            RestoreInspectResult.Ready(doc.manifest, doc)
        }.getOrElse { RestoreInspectResult.InvalidOrWrongPassword }
    }

    /**
     * Copies [inputStream] into a bounded temporary cache file, runs version/structure/integrity/attachment
     * validation on it, and always deletes the temporary file afterwards.
     */
    fun inspectFromStream(inputStream: InputStream, passphrase: String): RestoreInspectResult {
        val inspectDir = File(tempWorkRootDir, INSPECT_DIR).apply { if (!exists()) mkdirs() }
        val tempFile = File(inspectDir, "inspect_${System.nanoTime()}.tmp")
        return try {
            val buffer = ByteArray(16 * 1024)
            var total = 0
            val outBytes = ByteArrayOutputStream()
            inputStream.use { stream ->
                FileOutputStream(tempFile).use { fos ->
                    while (true) {
                        val read = stream.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BACKUP_BYTES) {
                            return RestoreInspectResult.InvalidOrWrongPassword
                        }
                        fos.write(buffer, 0, read)
                    }
                    fos.fd.sync()
                }
            }
            tempFile.inputStream().use { it.copyTo(outBytes) }
            inspectEncryptedBackupBytes(outBytes.toByteArray(), passphrase)
        } catch (_: Throwable) {
            RestoreInspectResult.InvalidOrWrongPassword
        } finally {
            tempFile.delete()
        }
    }

    /**
     * Stages attachments in temp space, creates a full rollback snapshot (DB + portable settings + attachment files),
     * commits database tables + files + portable settings together, and rolls back completely on any failure.
     * Device lock/security settings are never altered.
     */
    suspend fun applyRestoreWithRollback(
        document: BackupDocument,
        simulateFailureAfterStage: Boolean = false,
        simulateFailureAfterDbWrite: Boolean = false,
    ): RestoreApplyResult {
        val rollbackDoc = buildBackupDocument()
        val stamp = System.nanoTime()
        val stagingDir = File(tempWorkRootDir, "restore_stage_$stamp").apply { mkdirs() }
        val backupAttachDir = File(tempWorkRootDir, "restore_rollback_$stamp").apply { mkdirs() }

        var snapshotTaken = false

        return try {
            // 1. Stage & verify all incoming attachment payloads into temporary staging folder
            document.payload.attachments.forEach { item ->
                val raw = BackupCrypto.decodeBase64(item.contentBase64)
                if (item.sha256.isNotEmpty() && BackupCrypto.sha256Hex(raw) != item.sha256) {
                    throw IllegalStateException("Attachment checksum mismatch")
                }
                val staged = File(stagingDir, item.metadata.storageFileName)
                staged.writeBytes(raw)
                if (staged.length() != item.metadata.sizeBytes) {
                    throw IllegalStateException("Staged attachment size mismatch")
                }
            }

            if (simulateFailureAfterStage) {
                throw IllegalStateException("Simulated interruption after staging")
            }

            // 2. Snapshot current attachment files into rollback folder
            if (!attachmentsDir.exists()) attachmentsDir.mkdirs()
            attachmentsDir.listFiles()?.forEach { file ->
                if (file.isFile) {
                    file.copyTo(File(backupAttachDir, file.name), overwrite = true)
                }
            }
            snapshotTaken = true

            // 3. Atomic DB replacement
            val payload = document.payload
            dataStore.replaceAllDataAtomic(
                goals = payload.goals,
                milestones = payload.milestones,
                tasks = payload.tasks,
                checklistItems = payload.checklistItems,
                occurrenceCompletions = payload.occurrenceCompletions,
                recurrenceExceptions = payload.recurrenceExceptions,
                attachments = payload.attachments.map { it.metadata },
            )

            if (simulateFailureAfterDbWrite) {
                throw IllegalStateException("Simulated interruption after database write")
            }

            // 4. Commit staged attachments + portable settings
            attachmentsDir.listFiles()?.forEach { it.delete() }
            stagingDir.listFiles()?.forEach { staged ->
                staged.copyTo(File(attachmentsDir, staged.name), overwrite = true)
            }
            dataStore.applyPortableSettings(payload.settings)

            RestoreApplyResult.Success
        } catch (t: Throwable) {
            runCatching {
                if (snapshotTaken) {
                    dataStore.replaceAllDataAtomic(
                        goals = rollbackDoc.payload.goals,
                        milestones = rollbackDoc.payload.milestones,
                        tasks = rollbackDoc.payload.tasks,
                        checklistItems = rollbackDoc.payload.checklistItems,
                        occurrenceCompletions = rollbackDoc.payload.occurrenceCompletions,
                        recurrenceExceptions = rollbackDoc.payload.recurrenceExceptions,
                        attachments = rollbackDoc.payload.attachments.map { it.metadata },
                    )
                    attachmentsDir.listFiles()?.forEach { it.delete() }
                    backupAttachDir.listFiles()?.forEach { saved ->
                        saved.copyTo(File(attachmentsDir, saved.name), overwrite = true)
                    }
                    dataStore.applyPortableSettings(rollbackDoc.payload.settings)
                }
            }
            RestoreApplyResult.FailedRolledBack(t.message ?: "Restore aborted")
        } finally {
            stagingDir.deleteRecursively()
            backupAttachDir.deleteRecursively()
        }
    }
}
