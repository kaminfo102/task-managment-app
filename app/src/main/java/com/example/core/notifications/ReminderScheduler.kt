package com.example.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.date.JalaliCalendar
import com.example.core.l10n.stringsFor
import com.example.data.db.RoozchinDatabase
import com.example.data.db.TaskEntity
import com.example.data.db.TaskStatus
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object ReminderNotificationHelper {
    const val CHANNEL_ID = "roozchin_reminders"
    private const val CUSTOM_CHANNEL_PREFIX = "roozchin_reminders_"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val ACTION_SHOW_REMINDER = "com.example.roozchin.ACTION_SHOW_REMINDER"
    const val ACTION_SNOOZE_REMINDER = "com.example.roozchin.ACTION_SNOOZE_REMINDER"
    const val ACTION_COMPLETE_TASK = "com.example.roozchin.ACTION_COMPLETE_TASK"
    const val ACTION_IN_PROGRESS_TASK = "com.example.roozchin.ACTION_IN_PROGRESS_TASK"
    const val ACTION_BACKUP_REMINDER = "com.example.roozchin.ACTION_BACKUP_REMINDER"
    private const val BACKUP_REMINDER_NOTIFICATION_ID = 900_001

    fun backupNotificationId(): Int = BACKUP_REMINDER_NOTIFICATION_ID

    fun resolveActiveChannelId(context: Context, soundUriString: String = ""): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return CHANNEL_ID
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val trimmedUri = soundUriString.trim()
        if (trimmedUri.isEmpty()) {
            ensureDefaultChannel(context, mgr)
            return CHANNEL_ID
        }

        val targetChannelId = CUSTOM_CHANNEL_PREFIX + trimmedUri.hashCode().toUInt().toString(16)
        if (mgr.getNotificationChannel(targetChannelId) == null) {
            // Remove older custom channels so user doesn't accumulate stale channels
            mgr.notificationChannels
                ?.filter { it.id.startsWith(CUSTOM_CHANNEL_PREFIX) && it.id != targetChannelId }
                ?.forEach { runCatching { mgr.deleteNotificationChannel(it.id) } }

            val parsedUri = runCatching { Uri.parse(trimmedUri) }.getOrNull()
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            runCatching {
                context.grantUriPermission("com.android.systemui", parsedUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                targetChannelId,
                context.getString(R.string.notification_channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
                setSound(parsedUri, attrs)
                enableVibration(true)
            }
            mgr.createNotificationChannel(channel)
        }
        return targetChannelId
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            ensureDefaultChannel(context, mgr)
        }
    }

    private fun ensureDefaultChannel(context: Context, mgr: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = mgr.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_reminders_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.notification_channel_reminders_desc)
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }
}

class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleForTask(task: TaskEntity) {
        cancelForTask(task.id)
        if (task.status != TaskStatus.ACTIVE && task.status != TaskStatus.IN_PROGRESS) return
        val reminderMins = task.reminderMinutesBefore ?: return
        val dueDay = task.dueEpochDay ?: return
        val timeMins = task.dueTimeMinutes ?: (9 * 60) // Default 09:00 for all-day task reminders

        val dueMillis = JalaliCalendar.toLocalEpochMillis(dueDay, timeMins, task.dueZoneId)
        val triggerMillis = dueMillis - reminderMins * 60_000L
        if (triggerMillis <= System.currentTimeMillis() - 30_000L) return

        scheduleAt(task.id, triggerMillis)
    }

    fun scheduleAt(taskId: String, triggerMillis: Long) {
        ReminderNotificationHelper.ensureChannel(context)
        val pending = pendingIntentFor(taskId)
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
        }
    }

    fun cancelForTask(taskId: String) {
        alarmManager.cancel(pendingIntentFor(taskId))
        NotificationManagerCompat.from(context).cancel(taskId.hashCode())
    }

    fun scheduleBackupReminder(intervalDays: Int, lastBackupMillis: Long?) {
        runCatching {
            cancelBackupReminder()
            if (intervalDays <= 0) return
            ReminderNotificationHelper.ensureChannel(context)
            val now = System.currentTimeMillis()
            val intervalMs = intervalDays * 24L * 3600L * 1000L
            val base = lastBackupMillis ?: now
            val nextTrigger = (base + intervalMs).coerceAtLeast(now + 60_000L)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, backupPendingIntent())
        }
    }

    fun cancelBackupReminder() {
        runCatching {
            alarmManager.cancel(backupPendingIntent())
            NotificationManagerCompat.from(context).cancel(ReminderNotificationHelper.backupNotificationId())
        }
    }

    private fun pendingIntentFor(taskId: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderNotificationHelper.ACTION_SHOW_REMINDER
            putExtra(ReminderNotificationHelper.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun backupPendingIntent(): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderNotificationHelper.ACTION_BACKUP_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            ReminderNotificationHelper.backupNotificationId(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ReminderNotificationHelper.ACTION_BACKUP_REMINDER) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = UserPreferencesRepository(context).getCurrent()
                    if (prefs.backupReminderDays <= 0) return@launch
                    if (!ReminderNotificationHelper.hasNotificationPermission(context)) return@launch
                    val channelId = ReminderNotificationHelper.resolveActiveChannelId(context, prefs.reminderSoundUri)
                    val strings = stringsFor(prefs.language)

                    val openAppIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val contentPending = PendingIntent.getActivity(
                        context,
                        ReminderNotificationHelper.backupNotificationId(),
                        openAppIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )

                    val notification = NotificationCompat.Builder(context, channelId)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(strings.notifBackupReminderTitle)
                        .setContentText(strings.notifBackupReminderBody)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setAutoCancel(true)
                        .setContentIntent(contentPending)
                        .build()

                    NotificationManagerCompat.from(context)
                        .notify(ReminderNotificationHelper.backupNotificationId(), notification)

                    ReminderScheduler(context).scheduleBackupReminder(
                        intervalDays = prefs.backupReminderDays,
                        lastBackupMillis = System.currentTimeMillis(),
                    )
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val taskId = intent.getStringExtra(ReminderNotificationHelper.EXTRA_TASK_ID) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = RoozchinDatabase.getInstance(context)
                val dao = db.roozchinDao()

                when (intent.action) {
                    ReminderNotificationHelper.ACTION_SNOOZE_REMINDER -> {
                        NotificationManagerCompat.from(context).cancel(taskId.hashCode())
                        val snoozeTime = System.currentTimeMillis() + 15 * 60_000L
                        ReminderScheduler(context).scheduleAt(taskId, snoozeTime)
                        return@launch
                    }
                    ReminderNotificationHelper.ACTION_COMPLETE_TASK -> {
                        val existing = dao.getTaskById(taskId)
                        if (existing != null) {
                            val now = System.currentTimeMillis()
                            dao.upsertTask(
                                existing.copy(
                                    status = TaskStatus.COMPLETED,
                                    completedAtMillis = now,
                                    updatedAtMillis = now,
                                )
                            )
                        }
                        ReminderScheduler(context).cancelForTask(taskId)
                        return@launch
                    }
                    ReminderNotificationHelper.ACTION_IN_PROGRESS_TASK -> {
                        val existing = dao.getTaskById(taskId)
                        if (existing != null) {
                            dao.upsertTask(
                                existing.copy(
                                    status = TaskStatus.IN_PROGRESS,
                                    completedAtMillis = null,
                                    updatedAtMillis = System.currentTimeMillis(),
                                )
                            )
                        }
                        NotificationManagerCompat.from(context).cancel(taskId.hashCode())
                        return@launch
                    }
                }

                if (!ReminderNotificationHelper.hasNotificationPermission(context)) return@launch

                val task = dao.getTaskById(taskId) ?: return@launch
                if (task.status != TaskStatus.ACTIVE && task.status != TaskStatus.IN_PROGRESS) return@launch

                val prefs = UserPreferencesRepository(context).getCurrent()
                val strings = stringsFor(prefs.language)
                val channelId = ReminderNotificationHelper.resolveActiveChannelId(context, prefs.reminderSoundUri)

                val title = if (prefs.hideNotificationContent) strings.notifPrivateTitle else task.title
                val body = if (prefs.hideNotificationContent) {
                    strings.notifPrivateBody
                } else {
                    task.description.ifBlank { strings.appName }
                }

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(ReminderNotificationHelper.EXTRA_TASK_ID, taskId)
                }
                val contentPending = PendingIntent.getActivity(
                    context,
                    taskId.hashCode(),
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val snoozePending = PendingIntent.getBroadcast(
                    context,
                    taskId.hashCode() + 1000,
                    Intent(context, ReminderReceiver::class.java).apply {
                        action = ReminderNotificationHelper.ACTION_SNOOZE_REMINDER
                        putExtra(ReminderNotificationHelper.EXTRA_TASK_ID, taskId)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val donePending = PendingIntent.getBroadcast(
                    context,
                    taskId.hashCode() + 2000,
                    Intent(context, ReminderReceiver::class.java).apply {
                        action = ReminderNotificationHelper.ACTION_COMPLETE_TASK
                        putExtra(ReminderNotificationHelper.EXTRA_TASK_ID, taskId)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val inProgressPending = PendingIntent.getBroadcast(
                    context,
                    taskId.hashCode() + 3000,
                    Intent(context, ReminderReceiver::class.java).apply {
                        action = ReminderNotificationHelper.ACTION_IN_PROGRESS_TASK
                        putExtra(ReminderNotificationHelper.EXTRA_TASK_ID, taskId)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val builder = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(contentPending)
                    .addAction(0, strings.notifMarkDone, donePending)
                    .addAction(0, strings.notifMarkInProgress, inProgressPending)
                    .addAction(0, strings.notifSnooze15, snoozePending)

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && prefs.reminderSoundUri.isNotBlank()) {
                    runCatching { builder.setSound(Uri.parse(prefs.reminderSoundUri)) }
                }

                NotificationManagerCompat.from(context).notify(taskId.hashCode(), builder.build())
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class BootAndTimezoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = RoozchinDatabase.getInstance(context)
                val scheduler = ReminderScheduler(context)
                db.roozchinDao().getAllTasksOnce()
                    .filter { (it.status == TaskStatus.ACTIVE || it.status == TaskStatus.IN_PROGRESS) && it.reminderMinutesBefore != null }
                    .forEach { scheduler.scheduleForTask(it) }

                val prefs = UserPreferencesRepository(context).getCurrent()
                if (prefs.backupReminderDays > 0) {
                    scheduler.scheduleBackupReminder(prefs.backupReminderDays, prefs.lastBackupMillis)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
