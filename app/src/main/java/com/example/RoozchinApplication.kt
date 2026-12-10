package com.example

import android.app.Application
import com.example.core.attachments.AttachmentStorageManager
import com.example.core.backup.BackupManager
import com.example.core.notifications.ReminderNotificationHelper
import com.example.core.notifications.ReminderScheduler
import com.example.core.security.AppLockManager
import com.example.data.db.RoozchinDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.RoozchinRepository

class RoozchinApplication : Application() {

    lateinit var database: RoozchinDatabase
        private set
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var attachmentStorageManager: AttachmentStorageManager
        private set
    lateinit var reminderScheduler: ReminderScheduler
        private set
    lateinit var appLockManager: AppLockManager
        private set
    lateinit var roozchinRepository: RoozchinRepository
        private set
    lateinit var backupManager: BackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderNotificationHelper.ensureChannel(this)
        database = RoozchinDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        attachmentStorageManager = AttachmentStorageManager(this)
        reminderScheduler = ReminderScheduler(this)
        appLockManager = AppLockManager(this)
        roozchinRepository = RoozchinRepository(
            dao = database.roozchinDao(),
            attachmentManager = attachmentStorageManager,
            reminderScheduler = reminderScheduler,
        )
        backupManager = BackupManager(
            context = this,
            dao = database.roozchinDao(),
            prefsRepo = preferencesRepository,
            attachmentManager = attachmentStorageManager,
        )
    }
}
