package com.example

import com.example.core.backup.BackupCrypto
import com.example.core.backup.BackupDataStore
import com.example.core.backup.BackupDatabaseSnapshot
import com.example.core.backup.BackupDocument
import com.example.core.backup.BackupManifest
import com.example.core.backup.BackupRestoreEngine
import com.example.core.backup.EncryptedBackupEnvelope
import com.example.core.backup.RestoreApplyResult
import com.example.core.backup.RestoreInspectResult
import com.example.core.date.RecurrenceEndType
import com.example.core.date.RecurrenceFrequency
import com.example.core.date.RecurrenceRule
import com.example.data.db.AttachmentEntity
import com.example.data.db.GoalEntity
import com.example.data.db.GoalProgressMode
import com.example.data.db.MilestoneEntity
import com.example.data.db.RecurrenceExceptionEntity
import com.example.data.db.RecurrenceExceptionType
import com.example.data.db.TaskChecklistItemEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskOccurrenceCompletionEntity
import com.example.data.db.TaskPriority
import com.example.data.db.TaskStatus
import com.example.data.preferences.LockMethod
import com.example.data.preferences.PortableSettingsSnapshot
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files

class BackupRestoreAndSecurityJvmTest {

    private lateinit var tempRoot: File
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private class InMemoryBackupDataStore(
        var snapshot: BackupDatabaseSnapshot,
        var localDeviceLockMethod: LockMethod = LockMethod.NONE,
        var localCredentialHash: String? = null,
    ) : BackupDataStore {
        override suspend fun readSnapshot(): BackupDatabaseSnapshot = snapshot

        override suspend fun replaceAllDataAtomic(
            goals: List<GoalEntity>,
            milestones: List<MilestoneEntity>,
            tasks: List<TaskEntity>,
            checklistItems: List<TaskChecklistItemEntity>,
            occurrenceCompletions: List<TaskOccurrenceCompletionEntity>,
            recurrenceExceptions: List<RecurrenceExceptionEntity>,
            attachments: List<AttachmentEntity>,
        ) {
            snapshot = snapshot.copy(
                goals = goals,
                milestones = milestones,
                tasks = tasks,
                checklistItems = checklistItems,
                occurrenceCompletions = occurrenceCompletions,
                recurrenceExceptions = recurrenceExceptions,
                attachmentMetas = attachments,
            )
        }

        override suspend fun applyPortableSettings(settings: PortableSettingsSnapshot) {
            // Strictly updates general portable preferences only; destination device lock stays untouched
            snapshot = snapshot.copy(settings = settings)
        }
    }

    @Before
    fun setUp() {
        tempRoot = Files.createTempDirectory("roozchin_backup_test_").toFile()
    }

    @After
    fun tearDown() {
        tempRoot.deleteRecursively()
    }

    @Test
    fun `fresh install restore imports real tasks goals milestones recurrences multiple attachments and portable settings while excluding device lock`() = runBlocking {
        val sourceAttachDir = File(tempRoot, "src_attach").apply { mkdirs() }
        val sourceWorkDir = File(tempRoot, "src_work").apply { mkdirs() }

        val file1Bytes = "PDF%1.4\nRoozchin Report".toByteArray(Charsets.UTF_8)
        val file2Bytes = "یادداشت فارسی پیوست دوم\nخط دوم".toByteArray(Charsets.UTF_8)
        val file3Bytes = ByteArray(2048) { idx -> (idx * 31 % 251).toByte() }

        File(sourceAttachDir, "att_1.pdf").writeBytes(file1Bytes)
        File(sourceAttachDir, "att_2.txt").writeBytes(file2Bytes)
        File(sourceAttachDir, "att_3.jpg").writeBytes(file3Bytes)

        val sourceSnapshot = BackupDatabaseSnapshot(
            settings = PortableSettingsSnapshot(
                language = "FA",
                themeMode = "DARK",
                accentPalette = "TEAL",
                density = "COMPACT",
                reduceMotion = true,
                weekStartDay = "SATURDAY",
                use24HourTime = true,
                hideNotificationContent = true,
                hideInRecents = true,
            ),
            goals = listOf(
                GoalEntity(
                    id = "g1",
                    title = "انتشار نسخه پایدار روزچین",
                    description = "آماده‌سازی تست‌ها و تجربه کاربری",
                    progressMode = GoalProgressMode.MILESTONES,
                ),
                GoalEntity(
                    id = "g2",
                    title = "روتین مطالعه",
                    progressMode = GoalProgressMode.LINKED_TASKS,
                ),
            ),
            milestones = listOf(
                MilestoneEntity("m1", "g1", "پیاده‌سازی تقویم شمسی", isCompleted = true, sortOrder = 0),
                MilestoneEntity("m2", "g1", "رمزگذاری بکاپ", isCompleted = true, sortOrder = 1),
                MilestoneEntity("m3", "g1", "بازبینی نهایی", isCompleted = false, sortOrder = 2),
            ),
            tasks = listOf(
                TaskEntity(
                    id = "t1",
                    title = "مرور هفتگی",
                    dueEpochDay = 20500L,
                    dueTimeMinutes = 540,
                    priority = TaskPriority.HIGH,
                    goalId = "g1",
                    recurrenceJson = RecurrenceRule(
                        frequency = RecurrenceFrequency.WEEKLY,
                        endType = RecurrenceEndType.COUNT,
                        maxCount = 8,
                    ).toJson(),
                ),
                TaskEntity(
                    id = "t2",
                    title = "ارسال مدارک پروژه",
                    dueEpochDay = 20501L,
                    priority = TaskPriority.URGENT,
                    goalId = "g2",
                    status = TaskStatus.COMPLETED,
                ),
            ),
            checklistItems = listOf(
                TaskChecklistItemEntity("c1", "t1", "بررسی کارهای عقب‌افتاده", isDone = true, sortOrder = 0),
                TaskChecklistItemEntity("c2", "t1", "بکاپ هفتگی", isDone = false, sortOrder = 1),
            ),
            occurrenceCompletions = listOf(
                TaskOccurrenceCompletionEntity("t1", 20500L, completedAtMillis = 1_700_000_000_000L),
            ),
            recurrenceExceptions = listOf(
                RecurrenceExceptionEntity("ex1", "t1", 20507L, RecurrenceExceptionType.SKIPPED),
            ),
            attachmentMetas = listOf(
                AttachmentEntity("a1", "t1", "report.pdf", "application/pdf", file1Bytes.size.toLong(), "att_1.pdf"),
                AttachmentEntity("a2", "t1", "notes.txt", "text/plain", file2Bytes.size.toLong(), "att_2.txt"),
                AttachmentEntity("a3", "t2", "diagram.jpg", "image/jpeg", file3Bytes.size.toLong(), "att_3.jpg"),
            ),
        )

        val sourceStore = InMemoryBackupDataStore(
            snapshot = sourceSnapshot,
            localDeviceLockMethod = LockMethod.FINGERPRINT,
            localCredentialHash = "DEVICE_ONLY_SECRET_DO_NOT_EXPORT",
        )
        val sourceEngine = BackupRestoreEngine(sourceStore, sourceAttachDir, sourceWorkDir, pbkdf2Iterations = 10_000)

        // Export encrypted backup
        val backupBytes = sourceEngine.createEncryptedBackupBytes("Roozchin-2026-Strong!", nowMillis = 1_750_000_000_000L)
        val envelope = json.decodeFromString<EncryptedBackupEnvelope>(String(backupBytes, Charsets.UTF_8))
        assertEquals("roozchin_backup", envelope.format)
        assertEquals("PBKDF2WithHmacSHA256", envelope.kdf)
        assertEquals("AES/GCM/NoPadding", envelope.cipher)

        // Verify zero lock/biometric secrets appear in decrypted JSON
        val decryptedPlaintextJson = String(
            BackupCrypto.decryptAesGcm(
                BackupCrypto.EncryptedPayload(
                    saltBase64 = envelope.saltBase64,
                    ivBase64 = envelope.ivBase64,
                    ciphertextBase64 = envelope.ciphertextBase64,
                    iterations = envelope.iterations,
                ),
                "Roozchin-2026-Strong!",
            ),
            Charsets.UTF_8,
        )
        assertFalse(decryptedPlaintextJson.contains("DEVICE_ONLY_SECRET_DO_NOT_EXPORT"))
        assertFalse(decryptedPlaintextJson.contains("FINGERPRINT"))
        assertFalse(decryptedPlaintextJson.contains("PATTERN"))
        assertFalse(decryptedPlaintextJson.contains("lockMethod"))

        // Fresh install destination device with completely different initial settings & separate local lock
        val destAttachDir = File(tempRoot, "dest_attach").apply { mkdirs() }
        val destWorkDir = File(tempRoot, "dest_work").apply { mkdirs() }
        val freshInitialSnapshot = BackupDatabaseSnapshot(
            settings = PortableSettingsSnapshot(
                language = "EN",
                themeMode = "LIGHT",
                accentPalette = "AMBER",
                density = "COMFORTABLE",
                reduceMotion = false,
                weekStartDay = "MONDAY",
                use24HourTime = false,
                hideNotificationContent = false,
                hideInRecents = false,
            ),
            goals = emptyList(),
            milestones = emptyList(),
            tasks = emptyList(),
            checklistItems = emptyList(),
            occurrenceCompletions = emptyList(),
            recurrenceExceptions = emptyList(),
            attachmentMetas = emptyList(),
        )
        val destStore = InMemoryBackupDataStore(
            snapshot = freshInitialSnapshot,
            localDeviceLockMethod = LockMethod.PATTERN,
            localCredentialHash = "DEST_PATTERN_HASH_STAYS_INTACT",
        )
        val destEngine = BackupRestoreEngine(destStore, destAttachDir, destWorkDir, pbkdf2Iterations = 10_000)

        // Inspect incoming stream via temporary staging file
        val inspectResult = destEngine.inspectFromStream(ByteArrayInputStream(backupBytes), "Roozchin-2026-Strong!")
        assertTrue(inspectResult is RestoreInspectResult.Ready)
        val ready = inspectResult as RestoreInspectResult.Ready
        assertEquals(2, ready.manifest.taskCount)
        assertEquals(2, ready.manifest.goalCount)
        assertEquals(3, ready.manifest.milestoneCount)
        assertEquals(3, ready.manifest.attachmentCount)
        assertEquals((file1Bytes.size + file2Bytes.size + file3Bytes.size).toLong(), ready.manifest.totalAttachmentBytes)

        // Apply restore
        val applyResult = destEngine.applyRestoreWithRollback(ready.document)
        assertEquals(RestoreApplyResult.Success, applyResult)

        // Verify all tables, portable settings, and real attachment files were restored cleanly
        assertEquals("FA", destStore.snapshot.settings.language)
        assertEquals("DARK", destStore.snapshot.settings.themeMode)
        assertEquals("TEAL", destStore.snapshot.settings.accentPalette)
        assertEquals("COMPACT", destStore.snapshot.settings.density)
        assertTrue(destStore.snapshot.settings.reduceMotion)
        assertEquals(2, destStore.snapshot.goals.size)
        assertEquals(3, destStore.snapshot.milestones.size)
        assertEquals(2, destStore.snapshot.tasks.size)
        assertEquals(2, destStore.snapshot.checklistItems.size)
        assertEquals(1, destStore.snapshot.occurrenceCompletions.size)
        assertEquals(1, destStore.snapshot.recurrenceExceptions.size)
        assertEquals(3, destStore.snapshot.attachmentMetas.size)

        assertArrayEquals(file1Bytes, File(destAttachDir, "att_1.pdf").readBytes())
        assertArrayEquals(file2Bytes, File(destAttachDir, "att_2.txt").readBytes())
        assertArrayEquals(file3Bytes, File(destAttachDir, "att_3.jpg").readBytes())

        // Verify destination device lock config remained completely separate and untouched
        assertEquals(LockMethod.PATTERN, destStore.localDeviceLockMethod)
        assertEquals("DEST_PATTERN_HASH_STAYS_INTACT", destStore.localCredentialHash)

        // Temp inspection directory must leave no dangling temp files
        val leftoverInspectFiles = File(destWorkDir, "restore_inspect").listFiles().orEmpty()
        assertTrue(leftoverInspectFiles.isEmpty())
    }

    @Test
    fun `corrupt archive wrong password tampered attachment checksum or unsupported version are rejected without altering current data`() = runBlocking {
        val attachDir = File(tempRoot, "c_attach").apply { mkdirs() }
        val workDir = File(tempRoot, "c_work").apply { mkdirs() }
        val existingBytes = "keep-me-safe".toByteArray()
        File(attachDir, "existing.txt").writeBytes(existingBytes)

        val initialSnapshot = BackupDatabaseSnapshot(
            settings = PortableSettingsSnapshot("EN", "LIGHT", "INDIGO", "COMFORTABLE", false, "MONDAY", false, false, false),
            goals = listOf(GoalEntity("g_keep", "Existing Goal")),
            milestones = emptyList(),
            tasks = listOf(TaskEntity("t_keep", "Existing Task")),
            checklistItems = emptyList(),
            occurrenceCompletions = emptyList(),
            recurrenceExceptions = emptyList(),
            attachmentMetas = listOf(AttachmentEntity("a_keep", "t_keep", "existing.txt", "text/plain", existingBytes.size.toLong(), "existing.txt")),
        )
        val store = InMemoryBackupDataStore(initialSnapshot)
        val engine = BackupRestoreEngine(store, attachDir, workDir, pbkdf2Iterations = 10_000)

        val validBytes = engine.createEncryptedBackupBytes("pass-one")
        // Also ensure random salt + IV yields different ciphertexts for identical plaintext & passphrase
        val validBytesSecondRun = engine.createEncryptedBackupBytes("pass-one")
        assertFalse(validBytes.contentEquals(validBytesSecondRun))

        // 1. Wrong password
        assertTrue(engine.inspectFromStream(ByteArrayInputStream(validBytes), "wrong-pass") is RestoreInspectResult.InvalidOrWrongPassword)

        // 2. Corrupted ciphertext
        val corrupted = validBytes.copyOf()
        corrupted[corrupted.size / 2] = (corrupted[corrupted.size / 2].toInt() xor 0x5A).toByte()
        assertTrue(engine.inspectFromStream(ByteArrayInputStream(corrupted), "pass-one") is RestoreInspectResult.InvalidOrWrongPassword)

        // 3. Re-encrypted document with tampered SHA-256 or future schema version or corrupt attachment checksum
        val validDoc = (engine.inspectFromStream(ByteArrayInputStream(validBytes), "pass-one") as RestoreInspectResult.Ready).document

        fun wrapEncrypted(doc: BackupDocument, pass: String): ByteArray {
            val pt = json.encodeToString(doc).toByteArray(Charsets.UTF_8)
            val enc = BackupCrypto.encryptAesGcm(pt, pass, iterations = 10_000)
            return json.encodeToString(
                EncryptedBackupEnvelope(
                    iterations = enc.iterations,
                    saltBase64 = enc.saltBase64,
                    ivBase64 = enc.ivBase64,
                    ciphertextBase64 = enc.ciphertextBase64,
                )
            ).toByteArray(Charsets.UTF_8)
        }

        val badChecksumDoc = validDoc.copy(manifest = validDoc.manifest.copy(payloadSha256 = "0000badsha"))
        assertTrue(engine.inspectEncryptedBackupBytes(wrapEncrypted(badChecksumDoc, "pass-one"), "pass-one") is RestoreInspectResult.InvalidOrWrongPassword)

        val futureSchemaDoc = validDoc.copy(manifest = validDoc.manifest.copy(schemaVersion = 99))
        assertTrue(engine.inspectEncryptedBackupBytes(wrapEncrypted(futureSchemaDoc, "pass-one"), "pass-one") is RestoreInspectResult.InvalidOrWrongPassword)

        val tamperedAtt = validDoc.payload.attachments.first().copy(sha256 = "deadbeef")
        val badAttPayload = validDoc.payload.copy(attachments = listOf(tamperedAtt))
        val badAttDoc = BackupDocument(
            manifest = BackupManifest(
                schemaVersion = 1,
                exportedAtMillis = 1L,
                taskCount = badAttPayload.tasks.size,
                goalCount = badAttPayload.goals.size,
                milestoneCount = badAttPayload.milestones.size,
                attachmentCount = badAttPayload.attachments.size,
                totalAttachmentBytes = validDoc.manifest.totalAttachmentBytes,
                payloadSha256 = BackupCrypto.sha256Hex(json.encodeToString(badAttPayload).toByteArray(Charsets.UTF_8)),
            ),
            payload = badAttPayload,
        )
        assertTrue(engine.inspectEncryptedBackupBytes(wrapEncrypted(badAttDoc, "pass-one"), "pass-one") is RestoreInspectResult.InvalidOrWrongPassword)

        // Existing DB and file remain completely untouched
        assertEquals("t_keep", store.snapshot.tasks.single().id)
        assertArrayEquals(existingBytes, File(attachDir, "existing.txt").readBytes())
    }

    @Test
    fun `interrupted restore rolls back database settings and attachment files atomically`() = runBlocking {
        // Prepare incoming valid backup doc from another snapshot
        val incAttachDir = File(tempRoot, "inc_attach").apply { mkdirs() }
        val incWorkDir = File(tempRoot, "inc_work").apply { mkdirs() }
        val incomingAttBytes = "incoming-new-attachment-content".toByteArray()
        File(incAttachDir, "incoming.bin").writeBytes(incomingAttBytes)
        val incStore = InMemoryBackupDataStore(
            BackupDatabaseSnapshot(
                settings = PortableSettingsSnapshot("FA", "DARK", "ROSE", "COMPACT", true, "SATURDAY", true, true, true),
                goals = listOf(GoalEntity("g_new", "New Goal")),
                milestones = emptyList(),
                tasks = listOf(TaskEntity("t_new", "New Task")),
                checklistItems = emptyList(),
                occurrenceCompletions = emptyList(),
                recurrenceExceptions = emptyList(),
                attachmentMetas = listOf(AttachmentEntity("a_new", "t_new", "incoming.bin", "application/octet-stream", incomingAttBytes.size.toLong(), "incoming.bin")),
            )
        )
        val incEngine = BackupRestoreEngine(incStore, incAttachDir, incWorkDir, pbkdf2Iterations = 10_000)
        val docToRestore = incEngine.buildBackupDocument()

        // Existing device state that must survive aborted restore
        val liveAttachDir = File(tempRoot, "live_attach").apply { mkdirs() }
        val liveWorkDir = File(tempRoot, "live_work").apply { mkdirs() }
        val originalAttBytes = "original-important-file".toByteArray()
        File(liveAttachDir, "original.txt").writeBytes(originalAttBytes)

        val liveStore = InMemoryBackupDataStore(
            BackupDatabaseSnapshot(
                settings = PortableSettingsSnapshot("EN", "LIGHT", "INDIGO", "COMFORTABLE", false, "MONDAY", false, false, false),
                goals = listOf(GoalEntity("g_orig", "Original Goal")),
                milestones = emptyList(),
                tasks = listOf(TaskEntity("t_orig", "Original Task")),
                checklistItems = emptyList(),
                occurrenceCompletions = emptyList(),
                recurrenceExceptions = emptyList(),
                attachmentMetas = listOf(AttachmentEntity("a_orig", "t_orig", "original.txt", "text/plain", originalAttBytes.size.toLong(), "original.txt")),
            )
        )
        val liveEngine = BackupRestoreEngine(liveStore, liveAttachDir, liveWorkDir, pbkdf2Iterations = 10_000)

        // Failure #1: Interrupted after staging
        val failStage = liveEngine.applyRestoreWithRollback(docToRestore, simulateFailureAfterStage = true)
        assertTrue(failStage is RestoreApplyResult.FailedRolledBack)
        assertEquals("t_orig", liveStore.snapshot.tasks.single().id)
        assertEquals("EN", liveStore.snapshot.settings.language)
        assertArrayEquals(originalAttBytes, File(liveAttachDir, "original.txt").readBytes())
        assertFalse(File(liveAttachDir, "incoming.bin").exists())

        // Failure #2: Interrupted AFTER database write -> triggers full rollback of DB + attachments + settings
        val failDbWrite = liveEngine.applyRestoreWithRollback(docToRestore, simulateFailureAfterDbWrite = true)
        assertTrue(failDbWrite is RestoreApplyResult.FailedRolledBack)
        assertEquals("t_orig", liveStore.snapshot.tasks.single().id)
        assertEquals("g_orig", liveStore.snapshot.goals.single().id)
        assertEquals("EN", liveStore.snapshot.settings.language)
        assertEquals("LIGHT", liveStore.snapshot.settings.themeMode)
        assertArrayEquals(originalAttBytes, File(liveAttachDir, "original.txt").readBytes())
        assertFalse(File(liveAttachDir, "incoming.bin").exists())
    }
}
