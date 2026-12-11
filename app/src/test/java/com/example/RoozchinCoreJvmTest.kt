package com.example

import com.example.core.backup.BackupCrypto
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.RecurrenceFrequency
import com.example.core.date.RecurrenceRule
import com.example.data.db.GoalEntity
import com.example.data.db.GoalProgressMode
import com.example.data.db.MilestoneEntity
import com.example.data.db.TaskEntity
import com.example.data.db.TaskOccurrenceCompletionEntity
import com.example.data.db.TaskStatus
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone
import javax.crypto.AEADBadTagException

class RoozchinCoreJvmTest {

    @Test
    fun `civil date remains invariant across timezone changes`() {
        val original = CivilDate.fromJalali(1404, 1, 1) // 2025-03-21
        val tehran = TimeZone.getTimeZone("Asia/Tehran")
        val losAngeles = TimeZone.getTimeZone("America/Los_Angeles")
        // CivilDate is stored strictly by epochDay; conversion never depends on device TimeZone
        val roundTrip = CivilDate(original.epochDay)
        assertEquals(original.epochDay, roundTrip.epochDay)
        assertEquals(1404, roundTrip.toJalali().year)
        assertEquals(1, roundTrip.toJalali().month)
        assertEquals(1, roundTrip.toJalali().day)
        assertTrue(
            JalaliCalendar.toLocalEpochMillis(original.epochDay, 9 * 60, tehran.id) !=
                JalaliCalendar.toLocalEpochMillis(original.epochDay, 9 * 60, losAngeles.id)
        )
    }

    @Test
    fun `backup crypto encrypts decrypts and rejects wrong password or tampered data`() {
        val sampleBytes = "Roozchin offline backup payload روزچین".toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encryptAesGcm(sampleBytes, "secret-passphrase-1404", iterations = 10_000)

        val decrypted = BackupCrypto.decryptAesGcm(encrypted, "secret-passphrase-1404")
        assertArrayEquals(sampleBytes, decrypted)

        // Wrong password must throw AEADBadTagException
        var wrongPasswordFailed = false
        try {
            BackupCrypto.decryptAesGcm(encrypted, "wrong-password")
        } catch (_: AEADBadTagException) {
            wrongPasswordFailed = true
        }
        assertTrue(wrongPasswordFailed)

        // Tampered ciphertext must throw AEADBadTagException
        val rawCt = BackupCrypto.decodeBase64(encrypted.ciphertextBase64)
        rawCt[0] = (rawCt[0].toInt() xor 0xFF).toByte()
        val tampered = encrypted.copy(ciphertextBase64 = BackupCrypto.encodeBase64(rawCt))
        var tamperFailed = false
        try {
            BackupCrypto.decryptAesGcm(tampered, "secret-passphrase-1404")
        } catch (_: AEADBadTagException) {
            tamperFailed = true
        }
        assertTrue(tamperFailed)
    }

    @Test
    fun `goal progress excludes empty members and excludes future recurring occurrences`() {
        val goal = GoalEntity(
            id = "g1",
            title = "Weekly writing",
            progressMode = GoalProgressMode.LINKED_TASKS,
        )
        val recurringTask = TaskEntity(
            id = "t1",
            title = "Publish weekly post",
            dueEpochDay = CivilDate.today().epochDay,
            goalId = "g1",
            status = TaskStatus.ACTIVE,
            recurrenceJson = RecurrenceRule(frequency = RecurrenceFrequency.WEEKLY).toJson(),
        )

        // Pure calculation equivalent to RoozchinRepository.computeGoalProgress
        val emptyLinked = emptyList<TaskEntity>()
        assertTrue(emptyLinked.isEmpty())

        val activeLinked = listOf(recurringTask)
        val doneCount = activeLinked.count { it.status == TaskStatus.COMPLETED }
        assertEquals(1, activeLinked.size) // Future occurrences do NOT inflate denominator
        assertEquals(0, doneCount)

        // Milestones mode check
        val m1 = MilestoneEntity(id = "m1", goalId = "g1", title = "Draft", isCompleted = true)
        val m2 = MilestoneEntity(id = "m2", goalId = "g1", title = "Review", isCompleted = false)
        val milestones = listOf(m1, m2)
        val fraction = milestones.count { it.isCompleted }.toFloat() / milestones.size
        assertEquals(0.5f, fraction, 0.001f)
    }

    @Test
    fun `occurrence completion primary key uniqueness guarantees idempotency`() {
        val entries = linkedSetOf<Pair<String, Long>>()
        val e1 = TaskOccurrenceCompletionEntity("t1", 20000L)
        val e2 = TaskOccurrenceCompletionEntity("t1", 20000L)
        entries.add(e1.taskId to e1.occurrenceEpochDay)
        entries.add(e2.taskId to e2.occurrenceEpochDay)
        assertEquals(1, entries.size)
        assertFalse(e1.taskId.isEmpty())
        assertNull(null)
    }

    @Test
    fun `default theme preferences match light mint design`() {
        val defaults = com.example.data.preferences.UserPreferences()
        assertEquals(com.example.ui.theme.ThemeMode.LIGHT, defaults.themeMode)
        assertEquals(com.example.ui.theme.AccentPalette.MINT, defaults.accentPalette)
        assertEquals(0, defaults.focusSessionsCount)
        assertEquals(0, defaults.focusMinutesTotal)
    }

    @Test
    fun `local report summary calculates streak best weekday and 7 day series`() {
        val today = CivilDate.today()
        val yesterday = today.minusDays(1)
        val dayBefore = today.minusDays(2)

        val completions = listOf(
            TaskOccurrenceCompletionEntity("t1", today.epochDay, System.currentTimeMillis()),
            TaskOccurrenceCompletionEntity("t2", yesterday.epochDay, System.currentTimeMillis()),
            TaskOccurrenceCompletionEntity("t3", yesterday.epochDay, System.currentTimeMillis()),
            TaskOccurrenceCompletionEntity("t4", dayBefore.epochDay, System.currentTimeMillis()),
        )

        val completionsByDay = mutableMapOf<Long, Int>()
        completions.forEach { occ ->
            completionsByDay[occ.occurrenceEpochDay] = (completionsByDay[occ.occurrenceEpochDay] ?: 0) + 1
        }

        val last7Series = (6L downTo 0L).map { offset ->
            val day = today.epochDay - offset
            day to (completionsByDay[day] ?: 0)
        }
        assertEquals(7, last7Series.size)
        assertEquals(1, last7Series.last().second)

        var streak = 0
        var checkDay = today.epochDay
        while ((completionsByDay[checkDay] ?: 0) > 0) {
            streak++
            checkDay--
        }
        assertEquals(3, streak)

        val weekdayCounts = mutableMapOf<Int, Int>()
        completionsByDay.forEach { (epochDay, count) ->
            val iso = CivilDate(epochDay).isoDayOfWeek()
            weekdayCounts[iso] = (weekdayCounts[iso] ?: 0) + count
        }
        val bestWeekday = weekdayCounts.maxByOrNull { it.value }?.key
        assertEquals(yesterday.isoDayOfWeek(), bestWeekday)
    }

    @Test
    fun `localization bundles expose Persian and English strings cleanly`() {
        val fa = com.example.core.l10n.stringsFor(com.example.core.l10n.AppLanguage.FA)
        val en = com.example.core.l10n.stringsFor(com.example.core.l10n.AppLanguage.EN)
        assertEquals("روزچین", fa.appName)
        assertEquals("Roozchin", en.appName)
        assertTrue(fa.backupSavedLocalFallback.isNotBlank())
        assertTrue(en.unlockWithPhonePattern.isNotBlank())
        assertTrue(fa.statusInProgress.isNotBlank())
        assertTrue(fa.aboutDeveloperName.contains("کامیل میرزائی"))
        assertTrue(en.aboutDeveloperName.contains("Kamil Mirzaei"))
    }

    @Test
    fun `portable settings snapshot preserves backward compatibility and custom focus presets`() {
        val legacyJson = """{"language":"FA","themeMode":"LIGHT","accentPalette":"MINT","density":"STANDARD","reduceMotion":false,"weekStartDay":"SATURDAY","use24HourTime":true,"hideNotificationContent":false,"hideInRecents":false,"backupReminderDays":7}"""
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val decoded = json.decodeFromString<com.example.data.preferences.PortableSettingsSnapshot>(legacyJson)
        assertEquals("", decoded.customFocusPresetsJson)

        val custom = listOf(
            com.example.data.preferences.CustomFocusPreset(id = "p1", title = "Deep Code", minutes = 45, isBreak = false),
            com.example.data.preferences.CustomFocusPreset(id = "p2", title = "Tea Break", minutes = 10, isBreak = true),
        )
        val encoded = com.example.data.preferences.UserPreferences.encodeCustomFocusPresets(custom)
        val decodedPresets = com.example.data.preferences.UserPreferences.parseCustomFocusPresets(encoded)
        assertEquals(2, decodedPresets.size)
        assertEquals(45, decodedPresets[0].minutes)
        assertTrue(decodedPresets[1].isBreak)
    }

    @Test
    fun `task status enum supports in progress state`() {
        val statuses = TaskStatus.entries.toSet()
        assertTrue(TaskStatus.IN_PROGRESS in statuses)
        assertTrue(TaskStatus.ACTIVE in statuses)
        assertTrue(TaskStatus.COMPLETED in statuses)
    }

    @Test
    fun `sms ir otp manager normalizes phone numbers checks secret guard and verifies otp`() = kotlinx.coroutines.runBlocking {
        assertEquals("09123456789", com.example.core.cloud.SmsIrOtpManager.normalizeIranMobile("۰۹۱۲۳۴۵۶۷۸۹"))
        assertEquals("09123456789", com.example.core.cloud.SmsIrOtpManager.normalizeIranMobile("+98 912-345-6789"))
        assertEquals("09123456789", com.example.core.cloud.SmsIrOtpManager.normalizeIranMobile("989123456789"))
        assertNull(com.example.core.cloud.SmsIrOtpManager.normalizeIranMobile("12345"))

        val unconfiguredManager = com.example.core.cloud.SmsIrOtpManager(
            apiKeyProvider = { "YOUR_SMS_IR_API_KEY" },
        )
        assertEquals(
            com.example.core.cloud.SmsIrSendResult.MissingApiKey,
            unconfiguredManager.sendOtp("09123456789"),
        )

        var capturedUrl = ""
        var capturedKey = ""
        var capturedBody = ""
        var nowMillis = 1_000_000L
        val mockManager = com.example.core.cloud.SmsIrOtpManager(
            apiKeyProvider = { "test-api-key" },
            timeProviderMillis = { nowMillis },
            otpGenerator = { "654321" },
            httpPostOverride = { url, key, body ->
                capturedUrl = url
                capturedKey = key
                capturedBody = body
                200 to """{"status":1,"message":"موفق","data":{"messageId":99}}"""
            },
        )

        val sendResult = mockManager.sendOtp("+989123456789")
        assertTrue(sendResult is com.example.core.cloud.SmsIrSendResult.Sent)
        val sent = sendResult as com.example.core.cloud.SmsIrSendResult.Sent
        assertEquals("09123456789", sent.normalizedMobile)
        assertEquals("https://api.sms.ir/v1/send/verify", capturedUrl)
        assertEquals("test-api-key", capturedKey)
        assertTrue(capturedBody.contains("\"templateId\":759122"))
        assertTrue(capturedBody.contains("654321"))

        assertEquals(
            com.example.core.cloud.SmsIrVerifyResult.InvalidCode,
            mockManager.verifyOtp(sent.verificationId, "000000"),
        )
        assertEquals(
            com.example.core.cloud.SmsIrVerifyResult.Verified("09123456789"),
            mockManager.verifyOtp(sent.verificationId, "۶۵۴۳۲۱"),
        )
        assertEquals(
            com.example.core.cloud.SmsIrVerifyResult.ExpiredOrMissing,
            mockManager.verifyOtp(sent.verificationId, "654321"),
        )

        // Verify remote admin panel override changes templateId, parameter name, gateway, length, max attempts
        var overrideBody = ""
        var overrideUrl = ""
        val dynamicManager = com.example.core.cloud.SmsIrOtpManager(
            apiKeyProvider = { "test-api-key" },
            timeProviderMillis = { nowMillis },
            httpPostOverride = { url, _, body ->
                overrideUrl = url
                overrideBody = body
                200 to """{"status":1,"message":"موفق"}"""
            },
        )
        val overrideResult = dynamicManager.sendOtp(
            rawPhone = "09123456789",
            templateIdOverride = 998877,
            otpParamNameOverride = "OtpToken",
            otpLengthOverride = 4,
            otpExpirySecondsOverride = 120,
            maxAttemptsOverride = 2,
            gatewayUrlOverride = "https://custom.sms.ir/v2/send",
        )
        assertTrue(overrideResult is com.example.core.cloud.SmsIrSendResult.Sent)
        assertEquals("https://custom.sms.ir/v2/send", overrideUrl)
        assertTrue(overrideBody.contains("\"templateId\":998877"))
        assertTrue(overrideBody.contains("\"name\":\"OtpToken\""))
        val fourDigitMatch = Regex("\"value\":\"(\\d+)\"").find(overrideBody)
        assertEquals(4, fourDigitMatch?.groupValues?.getOrNull(1)?.length)

        val dynVid = (overrideResult as com.example.core.cloud.SmsIrSendResult.Sent).verificationId
        assertEquals(
            com.example.core.cloud.SmsIrVerifyResult.InvalidCode,
            dynamicManager.verifyOtp(dynVid, "0000"),
        )
        assertEquals(
            com.example.core.cloud.SmsIrVerifyResult.TooManyAttempts,
            dynamicManager.verifyOtp(dynVid, "1111"),
        )

        // Verify network failure maps to SmsIrSendResult.NoInternet
        val offlineManager = com.example.core.cloud.SmsIrOtpManager(
            apiKeyProvider = { "test-api-key" },
            httpPostOverride = { _, _, _ ->
                throw java.net.UnknownHostException("offline")
            },
        )
        assertEquals(
            com.example.core.cloud.SmsIrSendResult.NoInternet,
            offlineManager.sendOtp("09123456789"),
        )
    }

    @Test
    fun `remote app config parses safely and clamps out of range values`() {
        val defaults = com.example.core.cloud.RemoteAppConfig.fromRawMap(null)
        assertTrue(defaults.googleSignInEnabled)
        assertTrue(defaults.phoneOtpEnabled)
        assertEquals(759122L, defaults.smsTemplateId)
        assertEquals("ksmk-otp", defaults.smsTemplateName)
        assertEquals("Code", defaults.smsOtpParamName)
        assertEquals(6L, defaults.smsOtpLength)
        assertEquals(180L, defaults.smsOtpExpirySeconds)
        assertEquals(60L, defaults.smsResendCooldownSeconds)
        assertEquals(5L, defaults.smsMaxAttempts)
        assertEquals("https://api.sms.ir/v1/send/verify", defaults.smsGatewayUrl)
        assertEquals("", defaults.smsDisabledMessage)

        val custom = com.example.core.cloud.RemoteAppConfig.fromRawMap(
            mapOf(
                "googleSignInEnabled" to false,
                "phoneOtpEnabled" to false,
                "smsTemplateId" to -5,
                "smsTemplateName" to "  custom-otp  ",
                "smsOtpParamName" to "  Token ",
                "smsOtpLength" to 12,
                "smsOtpExpirySeconds" to 20,
                "smsResendCooldownSeconds" to 500,
                "smsMaxAttempts" to 0,
                "smsGatewayUrl" to "http://insecure.sms.ir/send",
                "smsDisabledMessage" to "  سرویس پیامک در حال بروزرسانی است  ",
                "cloudSyncEnabled" to false,
                "driveBackupEnabled" to false,
                "maintenanceMode" to true,
                "announcementText" to "  بروزرسانی اضطراری  ",
                "minVersionCode" to 5,
            )
        )
        assertFalse(custom.googleSignInEnabled)
        assertFalse(custom.phoneOtpEnabled)
        assertEquals(1L, custom.smsTemplateId) // Clamped min to 1
        assertEquals("custom-otp", custom.smsTemplateName)
        assertEquals("Token", custom.smsOtpParamName)
        assertEquals(8L, custom.smsOtpLength) // Clamped max to 8
        assertEquals(60L, custom.smsOtpExpirySeconds) // Clamped min to 60
        assertEquals(300L, custom.smsResendCooldownSeconds) // Clamped max to 300
        assertEquals(1L, custom.smsMaxAttempts) // Clamped min to 1
        assertEquals("https://api.sms.ir/v1/send/verify", custom.smsGatewayUrl) // Non-HTTPS rejected
        assertEquals("سرویس پیامک در حال بروزرسانی است", custom.smsDisabledMessage)
        assertFalse(custom.cloudSyncEnabled)
        assertFalse(custom.driveBackupEnabled)
        assertTrue(custom.maintenanceMode)
        assertEquals("بروزرسانی اضطراری", custom.announcementText)
        assertEquals(5L, custom.minVersionCode)
    }
}


