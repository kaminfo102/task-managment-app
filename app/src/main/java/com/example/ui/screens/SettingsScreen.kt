package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pattern
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.date.CivilDate
import com.example.core.date.JalaliCalendar
import com.example.core.date.PersianDigits
import com.example.core.date.WeekStartDay
import com.example.core.l10n.AppLanguage
import com.example.core.l10n.LocalAppLanguage
import com.example.core.l10n.LocalAppStrings
import com.example.core.notifications.ReminderNotificationHelper
import com.example.core.security.BiometricFeatureState
import com.example.core.security.SecurityCapabilities
import com.example.data.preferences.LockMethod
import com.example.data.preferences.UserPreferences
import com.example.ui.RoozchinUiState
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.DisplayDensity
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.LocalRoozchinSpacing
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.TealSecondary
import com.example.ui.theme.ThemeMode
import java.util.Calendar

private enum class SettingsCategory {
    GENERAL,
    SECURITY,
    BACKUP,
    TOOLS,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: RoozchinUiState,
    securityCapabilities: SecurityCapabilities,
    hasFallbackCredential: Boolean,
    pendingBackupPassphrase: String,
    onSetPendingBackupPassphrase: (String) -> Unit,
    onSuppressNextAutoLock: () -> Unit,
    onShowMessage: (String) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentPalette) -> Unit,
    onDensityChange: (DisplayDensity) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onWeekStartChange: (WeekStartDay) -> Unit,
    onUse24HourChange: (Boolean) -> Unit,
    onHideNotificationContentChange: (Boolean) -> Unit,
    onHideInRecentsChange: (Boolean) -> Unit,
    onConfigureLock: (LockMethod, String?) -> Unit,
    onConfigureFallbackCredential: (LockMethod, String) -> Unit,
    onAutoLockDelayChange: (Int) -> Unit,
    onBackupReminderDaysChange: (Int) -> Unit,
    onExportBackupUri: (Uri, String) -> Unit,
    onExportBackupFallback: (String) -> Unit,
    onShareBackup: (String) -> Unit,
    onInspectBackupUri: (Uri, String) -> Unit,
    onConfirmRestore: () -> Unit,
    onCancelRestorePreview: () -> Unit,
    onCleanupOrphans: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearSampleData: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenProfile: () -> Unit,
    onSelectSystemReminderSound: (String, String) -> Unit,
    onPickCustomReminderSound: (Uri) -> Unit,
    signedInAccountLabel: String? = null,
    onOpenCloudAccount: () -> Unit = {},
    onPromptDriveBackup: (String) -> Unit = {},
    onOpenAbout: () -> Unit = {},
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val spacing = LocalRoozchinSpacing.current
    val context = LocalContext.current
    val prefs = state.preferences

    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.GENERAL) }
    var searchQuery by remember { mutableStateOf("") }
    var pendingLockSetupMethod by remember { mutableStateOf<LockMethod?>(null) }
    var settingUpFallbackOnly by remember { mutableStateOf(false) }
    var showPhonePatternHelpDialog by remember { mutableStateOf(false) }
    var backupPasswordPromptMode by remember { mutableStateOf<String?>(null) }
    var backupPassphrase by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pass = pendingBackupPassphrase.ifBlank { backupPassphrase }
        if (uri != null && pass.isNotBlank()) {
            onExportBackupUri(uri, pass)
            backupPassphrase = ""
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val pass = pendingBackupPassphrase.ifBlank { backupPassphrase }
        if (uri != null && pass.isNotBlank()) {
            onInspectBackupUri(uri, pass)
            backupPassphrase = ""
        }
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri != null) {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context)
                }.getOrNull().orEmpty().ifBlank { strings.reminderPickRingtone }
                onSelectSystemReminderSound(pickedUri.toString(), title)
            } else {
                onSelectSystemReminderSound("", "")
            }
        }
    }

    val customMusicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickCustomReminderSound(uri)
        }
    }

    val legacyAudioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onPickCustomReminderSound(uri)
        }
    }

    fun launchRingtonePicker() {
        onSuppressNextAutoLock()
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, strings.reminderSoundLabel)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            val existing = prefs.reminderSoundUri.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
        }
        runCatching { ringtonePickerLauncher.launch(intent) }.onFailure {
            onShowMessage(strings.reminderSoundError)
        }
    }

    fun launchCustomMusicPicker() {
        onSuppressNextAutoLock()
        val opened = runCatching { customMusicLauncher.launch(arrayOf("audio/*")) }.isSuccess
        if (!opened) {
            runCatching { legacyAudioPickerLauncher.launch("audio/*") }.onFailure {
                onShowMessage(strings.reminderSoundError)
            }
        }
    }

    val normSearch = PersianDigits.normalizePersianSearch(searchQuery)
    fun matches(vararg keywords: String): Boolean {
        if (normSearch.isEmpty()) return true
        return keywords.any { PersianDigits.normalizePersianSearch(it).contains(normSearch) }
    }

    val isBackupOverdue = prefs.backupReminderDays > 0 && (
        prefs.lastBackupMillis == null ||
            (System.currentTimeMillis() - prefs.lastBackupMillis) >
            prefs.backupReminderDays * 24L * 3600L * 1000L
        )
    val lastBackupText = remember(prefs.lastBackupMillis, prefs.use24HourTime, lang) {
        prefs.lastBackupMillis?.let { millis ->
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            val d = CivilDate.fromGregorian(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
            )
            val t = JalaliCalendar.formatTime(
                cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE),
                prefs.use24HourTime,
                lang,
            )
            "${d.format(lang)} • $t"
        } ?: strings.neverBackedUp
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // User Profile Card + Quick Security/Backup Status Badges
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenProfile)
                    .testTag("settings_profile_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        UserAvatar(
                            avatarPath = prefs.profileAvatarPath,
                            avatarUpdatedAt = prefs.profileAvatarUpdatedAt,
                            displayName = prefs.profileName,
                            colorIndex = prefs.profileAvatarColorIndex,
                            size = 50.dp,
                            showEditBadge = true,
                            contentDescription = strings.profileTitle,
                            onClick = onOpenProfile,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = prefs.profileName.ifBlank { strings.profileSetupPrompt },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = buildList {
                                if (prefs.profileRole.isNotBlank()) add(prefs.profileRole)
                                if (prefs.profileEmail.isNotBlank()) add(prefs.profileEmail)
                            }.joinToString(" • ").ifBlank { strings.profileSubtitleHint }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenProfile)
                                .testTag("settings_edit_profile_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = strings.editProfile,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = strings.edit,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val lockActive = prefs.lockMethod != LockMethod.NONE
                        Surface(
                            color = if (signedInAccountLabel != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenCloudAccount)
                                .testTag("settings_cloud_account_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudSync,
                                    contentDescription = strings.accountCloudTitle,
                                    tint = if (signedInAccountLabel != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = if (signedInAccountLabel != null) strings.accountSignedInBadge else strings.accountSignedOutBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }

                        Surface(
                            color = if (lockActive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    searchQuery = ""
                                    selectedCategory = SettingsCategory.SECURITY
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = if (lockActive) Icons.Default.Shield else Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = if (lockActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = if (lockActive) strings.settingsLockedBadge else strings.settingsUnlockedBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }

                        Surface(
                            color = if (isBackupOverdue) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    searchQuery = ""
                                    selectedCategory = SettingsCategory.BACKUP
                                },
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isBackupOverdue) Icons.Default.WarningAmber else Icons.Default.CloudDone,
                                    contentDescription = strings.sectionBackup,
                                    tint = if (isBackupOverdue) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

        // Compact Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.settingsSearchHint, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = strings.search, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = strings.close, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier.fillMaxWidth().testTag("settings_search_input"),
            )
        }

        // 4-Tab Categorized Segmented Bar (no endless scroll!)
        if (normSearch.isEmpty()) {
            item {
                SettingsCategoryBar(
                    selected = selectedCategory,
                    onSelect = { selectedCategory = it },
                )
            }
        }

        // Content: either active category (fits cleanly with minimal scroll) or search matches
        item {
            if (normSearch.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (matches(strings.sectionAppearance, strings.themeModeLabel, strings.accentColorLabel, strings.densityLabel, strings.reduceMotionLabel, "theme dark light accent mint")) {
                        AppearanceSectionCard(prefs, lang, onThemeModeChange, onAccentChange, onDensityChange, onReduceMotionChange)
                    }
                    if (matches(strings.sectionLanguage, strings.sectionCalendar, strings.languageLabel, strings.timeFormatLabel, strings.weekStartLabel, "persian english rtl ltr saturday")) {
                        LanguageAndCalendarCard(prefs, onLanguageChange, onUse24HourChange, onWeekStartChange)
                    }
                    if (matches(strings.sectionSecurity, strings.lockMethodLabel, strings.lockPassword, strings.lockPattern, strings.lockFingerprint, strings.lockFace, "pin password pattern fingerprint face")) {
                        SecurityLockCard(
                            prefs = prefs,
                            securityCapabilities = securityCapabilities,
                            hasFallbackCredential = hasFallbackCredential,
                            onConfigureLock = onConfigureLock,
                            onAutoLockDelayChange = onAutoLockDelayChange,
                            onOpenPatternHelp = { showPhonePatternHelpDialog = true },
                            onSetupCredential = { method, fallback ->
                                settingUpFallbackOnly = fallback
                                pendingLockSetupMethod = method
                            },
                        )
                    }
                    if (matches(strings.sectionNotifications, strings.hideNotificationContentLabel, strings.hideInRecentsLabel, strings.reminderSoundLabel, "privacy recents notification ringtone music sound")) {
                        PrivacyAndNotificationsCard(
                            prefs = prefs,
                            onHideNotificationContentChange = onHideNotificationContentChange,
                            onHideInRecentsChange = onHideInRecentsChange,
                            onPickRingtone = ::launchRingtonePicker,
                            onPickCustomMusic = ::launchCustomMusicPicker,
                            onResetDefaultSound = { onSelectSystemReminderSound("", "") },
                            onShowMessage = onShowMessage,
                        )
                    }
                    if (matches(strings.sectionBackup, strings.createEncryptedBackup, strings.restoreFromBackup, strings.backupSaveToFile, strings.backupShareSystem, strings.driveBackupTitle, strings.accountCloudTitle, "backup restore aes drive google cloud")) {
                        BackupSectionCard(
                            prefs = prefs,
                            lastBackupText = lastBackupText,
                            isBackupOverdue = isBackupOverdue,
                            signedInAccountLabel = signedInAccountLabel,
                            onBackupReminderDaysChange = onBackupReminderDaysChange,
                            onPromptBackup = { mode ->
                                if (mode == "DRIVE_UPLOAD" || mode == "DRIVE_RESTORE") {
                                    onPromptDriveBackup(mode)
                                } else {
                                    backupPasswordPromptMode = mode
                                }
                            },
                            onOpenCloudAccount = onOpenCloudAccount,
                        )
                    }
                    if (matches(strings.sectionStorage, strings.storageUsageLabel, "storage kb cleanup")) {
                        StorageSectionCard(state.attachmentStorageBytes, lang, onCleanupOrphans)
                    }
                    if (matches(strings.sectionHelp, strings.aboutUsTitle, strings.aboutDeveloperName, strings.loadSampleDataAction, strings.replayOnboardingAction, strings.offlinePrivacyHelpText, "sample onboarding help about kamil whatsapp telegram")) {
                        ToolsAndHelpContent(lang, prefs.sampleDataLoaded, onLoadSampleData, onClearSampleData, onReplayOnboarding, onSuppressNextAutoLock, onShowMessage, onOpenAbout)
                    }
                }
            } else {
                AnimatedContent(targetState = selectedCategory, label = "settingsCategory") { cat ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (cat) {
                            SettingsCategory.GENERAL -> {
                                AppearanceSectionCard(prefs, lang, onThemeModeChange, onAccentChange, onDensityChange, onReduceMotionChange)
                                LanguageAndCalendarCard(prefs, onLanguageChange, onUse24HourChange, onWeekStartChange)
                            }
                            SettingsCategory.SECURITY -> {
                                SecurityLockCard(
                                    prefs = prefs,
                                    securityCapabilities = securityCapabilities,
                                    hasFallbackCredential = hasFallbackCredential,
                                    onConfigureLock = onConfigureLock,
                                    onAutoLockDelayChange = onAutoLockDelayChange,
                                    onOpenPatternHelp = { showPhonePatternHelpDialog = true },
                                    onSetupCredential = { method, fallback ->
                                        settingUpFallbackOnly = fallback
                                        pendingLockSetupMethod = method
                                    },
                                )
                                PrivacyAndNotificationsCard(
                                    prefs = prefs,
                                    onHideNotificationContentChange = onHideNotificationContentChange,
                                    onHideInRecentsChange = onHideInRecentsChange,
                                    onPickRingtone = ::launchRingtonePicker,
                                    onPickCustomMusic = ::launchCustomMusicPicker,
                                    onResetDefaultSound = { onSelectSystemReminderSound("", "") },
                                    onShowMessage = onShowMessage,
                                )
                            }
                            SettingsCategory.BACKUP -> {
                                BackupSectionCard(
                                    prefs = prefs,
                                    lastBackupText = lastBackupText,
                                    isBackupOverdue = isBackupOverdue,
                                    signedInAccountLabel = signedInAccountLabel,
                                    onBackupReminderDaysChange = onBackupReminderDaysChange,
                                    onPromptBackup = { mode ->
                                        if (mode == "DRIVE_UPLOAD" || mode == "DRIVE_RESTORE") {
                                            onPromptDriveBackup(mode)
                                        } else {
                                            backupPasswordPromptMode = mode
                                        }
                                    },
                                    onOpenCloudAccount = onOpenCloudAccount,
                                )
                                StorageSectionCard(state.attachmentStorageBytes, lang, onCleanupOrphans)
                            }
                            SettingsCategory.TOOLS -> {
                                ToolsAndHelpContent(lang, prefs.sampleDataLoaded, onLoadSampleData, onClearSampleData, onReplayOnboarding, onSuppressNextAutoLock, onShowMessage, onOpenAbout)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    // Prompt when phone screen lock / pattern is not yet enabled in Android Settings
    if (showPhonePatternHelpDialog) {
        AlertDialog(
            onDismissRequest = { showPhonePatternHelpDialog = false },
            title = { Text(strings.lockPattern) },
            text = { Text(strings.lockDevicePatternUnavailable) },
            confirmButton = {
                TextButton(onClick = {
                    showPhonePatternHelpDialog = false
                    onSuppressNextAutoLock()
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                    }
                }) { Text(strings.lockOpenSystemSecurity) }
            },
            dismissButton = {
                TextButton(onClick = { showPhonePatternHelpDialog = false }) { Text(strings.cancel) }
            },
        )
    }

    pendingLockSetupMethod?.let { method ->
        SetupCredentialDialog(
            method = method,
            onDismiss = {
                pendingLockSetupMethod = null
                settingUpFallbackOnly = false
            },
            onConfirmSecret = { secret ->
                if (settingUpFallbackOnly) {
                    onConfigureFallbackCredential(method, secret)
                } else {
                    onConfigureLock(method, secret)
                }
                pendingLockSetupMethod = null
                settingUpFallbackOnly = false
            },
        )
    }

    backupPasswordPromptMode?.let { mode ->
        AlertDialog(
            onDismissRequest = {
                backupPasswordPromptMode = null
                backupPassphrase = ""
            },
            title = {
                Text(
                    when (mode) {
                        "RESTORE" -> strings.restoreFromBackup
                        "EXPORT_SHARE" -> strings.backupShareSystem
                        else -> strings.backupSaveToFile
                    }
                )
            },
            text = {
                OutlinedTextField(
                    value = backupPassphrase,
                    onValueChange = { backupPassphrase = it },
                    label = { Text(strings.backupPasswordLabel) },
                    placeholder = { Text(strings.backupPasswordHint) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("backup_passphrase_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val currentMode = mode
                        val pass = backupPassphrase
                        onSetPendingBackupPassphrase(pass)
                        backupPasswordPromptMode = null
                        when (currentMode) {
                            "EXPORT_FILE" -> {
                                onSuppressNextAutoLock()
                                val fileName = "roozchin_backup_${CivilDate.today().epochDay}.rbackup"
                                runCatching {
                                    exportLauncher.launch(fileName)
                                }.onFailure {
                                    backupPassphrase = ""
                                    onExportBackupFallback(pass)
                                }
                            }
                            "EXPORT_SHARE" -> {
                                onSuppressNextAutoLock()
                                backupPassphrase = ""
                                onShareBackup(pass)
                            }
                            else -> {
                                onSuppressNextAutoLock()
                                runCatching {
                                    restoreLauncher.launch(arrayOf("*/*"))
                                }.onFailure {
                                    backupPassphrase = ""
                                    onShowMessage(strings.restoreWrongPasswordOrCorrupt)
                                }
                            }
                        }
                    },
                    enabled = backupPassphrase.length >= 4,
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupPasswordPromptMode = null
                    backupPassphrase = ""
                }) { Text(strings.cancel) }
            },
        )
    }

    state.restorePreview?.let { preview ->
        RestorePreviewDialog(
            preview = preview,
            onConfirmRestore = onConfirmRestore,
            onDismiss = onCancelRestorePreview,
        )
    }
}

@Composable
private fun SettingsCategoryBar(
    selected: SettingsCategory,
    onSelect: (SettingsCategory) -> Unit,
) {
    val strings = LocalAppStrings.current
    val items = listOf(
        Triple(SettingsCategory.GENERAL, Icons.Default.Palette, strings.settingsTabGeneral),
        Triple(SettingsCategory.SECURITY, Icons.Default.Security, strings.settingsTabSecurity),
        Triple(SettingsCategory.BACKUP, Icons.Default.Backup, strings.settingsTabBackup),
        Triple(SettingsCategory.TOOLS, Icons.Default.Tune, strings.settingsTabTools),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (category, icon, label) ->
            val isSelected = selected == category
            val bg by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                label = "catTabBg",
            )
            val fg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            Surface(
                color = bg,
                shape = RoundedCornerShape(16.dp),
                border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(category) },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSectionCard(
    prefs: UserPreferences,
    lang: AppLanguage,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentPalette) -> Unit,
    onDensityChange: (DisplayDensity) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
) {
    val strings = LocalAppStrings.current
    SettingsSectionCard(icon = Icons.Default.Palette, title = strings.sectionAppearance) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                Triple(ThemeMode.SYSTEM, Icons.Default.BrightnessAuto, strings.themeSystem),
                Triple(ThemeMode.LIGHT, Icons.Default.LightMode, strings.themeLight),
                Triple(ThemeMode.DARK, Icons.Default.DarkMode, strings.themeDark),
            ).forEach { (mode, icon, label) ->
                SettingsIconChoicePill(
                    selected = prefs.themeMode == mode,
                    icon = icon,
                    label = label,
                    onClick = { onThemeModeChange(mode) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                Triple(AccentPalette.MINT, MintPrimary, if (lang == AppLanguage.FA) "نعنایی" else "Mint"),
                Triple(AccentPalette.INDIGO, IndigoPrimary, if (lang == AppLanguage.FA) "نیلی" else "Indigo"),
                Triple(AccentPalette.TEAL, TealSecondary, if (lang == AppLanguage.FA) "سبزآبی" else "Teal"),
                Triple(AccentPalette.AMBER, AmberTertiary, if (lang == AppLanguage.FA) "کهربایی" else "Amber"),
                Triple(AccentPalette.ROSE, RoseAccent, if (lang == AppLanguage.FA) "رز" else "Rose"),
            ).forEach { (palette, color, label) ->
                AccentSwatchChip(
                    color = color,
                    label = label,
                    selected = prefs.accentPalette == palette,
                    onClick = { onAccentChange(palette) },
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SettingsIconChoicePill(
                selected = prefs.density == DisplayDensity.COMFORTABLE,
                icon = Icons.Default.ViewAgenda,
                label = strings.densityComfortable,
                onClick = { onDensityChange(DisplayDensity.COMFORTABLE) },
                modifier = Modifier.weight(1f),
            )
            SettingsIconChoicePill(
                selected = prefs.density == DisplayDensity.COMPACT,
                icon = Icons.Default.ViewCompact,
                label = strings.densityCompact,
                onClick = { onDensityChange(DisplayDensity.COMPACT) },
                modifier = Modifier.weight(1f),
            )
        }

        CompactToggleRow(
            icon = Icons.Default.Animation,
            title = strings.reduceMotionLabel,
            checked = prefs.reduceMotion,
            onCheckedChange = onReduceMotionChange,
        )
    }
}

@Composable
private fun LanguageAndCalendarCard(
    prefs: UserPreferences,
    onLanguageChange: (AppLanguage) -> Unit,
    onUse24HourChange: (Boolean) -> Unit,
    onWeekStartChange: (WeekStartDay) -> Unit,
) {
    val strings = LocalAppStrings.current
    SettingsSectionCard(icon = Icons.Default.Language, title = "${strings.sectionLanguage} • ${strings.sectionCalendar}") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SettingsIconChoicePill(
                selected = prefs.language == AppLanguage.FA,
                icon = Icons.Default.Translate,
                label = "فارسی (شمسی)",
                onClick = { onLanguageChange(AppLanguage.FA) },
                modifier = Modifier.weight(1f).testTag("settings_lang_fa"),
            )
            SettingsIconChoicePill(
                selected = prefs.language == AppLanguage.EN,
                icon = Icons.Default.Language,
                label = "English",
                onClick = { onLanguageChange(AppLanguage.EN) },
                modifier = Modifier.weight(1f).testTag("settings_lang_en"),
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SettingsIconChoicePill(
                selected = prefs.use24HourTime,
                icon = Icons.Default.Schedule,
                label = strings.timeFormat24h,
                onClick = { onUse24HourChange(true) },
                modifier = Modifier.weight(1f),
            )
            SettingsIconChoicePill(
                selected = !prefs.use24HourTime,
                icon = Icons.Default.Schedule,
                label = strings.timeFormat12h,
                onClick = { onUse24HourChange(false) },
                modifier = Modifier.weight(1f),
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                WeekStartDay.SATURDAY to strings.weekStartSaturday,
                WeekStartDay.SUNDAY to strings.weekStartSunday,
                WeekStartDay.MONDAY to strings.weekStartMonday,
            ).forEach { (day, label) ->
                SettingsIconChoicePill(
                    selected = prefs.weekStartDay == day,
                    icon = Icons.Default.CalendarToday,
                    label = label,
                    onClick = { onWeekStartChange(day) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SecurityLockCard(
    prefs: UserPreferences,
    securityCapabilities: SecurityCapabilities,
    hasFallbackCredential: Boolean,
    onConfigureLock: (LockMethod, String?) -> Unit,
    onAutoLockDelayChange: (Int) -> Unit,
    onOpenPatternHelp: () -> Unit,
    onSetupCredential: (LockMethod, Boolean) -> Unit,
) {
    val strings = LocalAppStrings.current
    SettingsSectionCard(icon = Icons.Default.Lock, title = strings.sectionSecurity) {
        // 2x3 Compact Lock Method Icon Grid
        val rows = listOf(
            listOf(
                Triple(LockMethod.NONE, Icons.Default.LockOpen, strings.lockNone to "lock_opt_none"),
                Triple(LockMethod.PATTERN, Icons.Default.Pattern, strings.lockPattern to "lock_opt_pattern"),
            ),
            listOf(
                Triple(LockMethod.PASSWORD, Icons.Default.Key, strings.lockPassword to "lock_opt_password"),
                Triple(LockMethod.PIN, Icons.Default.Pin, strings.lockPin to "lock_opt_pin"),
            ),
            listOf(
                Triple(LockMethod.FINGERPRINT, Icons.Default.Fingerprint, strings.lockFingerprint to "lock_opt_fingerprint"),
                Triple(LockMethod.FACE, Icons.Default.Face, strings.lockFace to "lock_opt_face"),
            ),
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEach { (method, icon, labelTag) ->
                        val (label, tag) = labelTag
                        val enabled = when (method) {
                            LockMethod.FINGERPRINT -> securityCapabilities.fingerprintState == BiometricFeatureState.READY
                            LockMethod.FACE -> securityCapabilities.faceState == BiometricFeatureState.READY
                            else -> true
                        }
                        SettingsIconChoicePill(
                            selected = prefs.lockMethod == method,
                            icon = icon,
                            label = label,
                            enabled = enabled,
                            onClick = {
                                when (method) {
                                    LockMethod.NONE, LockMethod.FINGERPRINT, LockMethod.FACE -> onConfigureLock(method, null)
                                    LockMethod.PATTERN -> if (securityCapabilities.deviceCredentialReady) {
                                        onConfigureLock(LockMethod.PATTERN, null)
                                    } else {
                                        onOpenPatternHelp()
                                    }
                                    LockMethod.PASSWORD, LockMethod.PIN -> onSetupCredential(method, false)
                                    LockMethod.BIOMETRIC -> onConfigureLock(method, null)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag(tag),
                        )
                    }
                }
            }
        }

        if (!securityCapabilities.deviceCredentialReady) {
            Text(
                strings.lockDevicePatternUnavailable,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        } else if (securityCapabilities.fingerprintState == BiometricFeatureState.NOT_ENROLLED ||
            securityCapabilities.faceState == BiometricFeatureState.NOT_ENROLLED
        ) {
            Text(
                strings.lockBiometricNotEnrolled,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        if (prefs.lockMethod == LockMethod.FINGERPRINT ||
            prefs.lockMethod == LockMethod.FACE ||
            prefs.lockMethod == LockMethod.BIOMETRIC ||
            prefs.lockMethod == LockMethod.PATTERN
        ) {
            OutlinedButton(
                onClick = { onSetupCredential(LockMethod.PIN, true) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Default.VpnKey, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (hasFallbackCredential) strings.lockFallbackConfigured else strings.lockFallbackCredentialLabel)
            }
        }

        if (prefs.lockMethod != LockMethod.NONE) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    0 to strings.autoLockImmediate,
                    30 to strings.autoLock30s,
                    60 to strings.autoLock60s,
                    300 to strings.autoLock5m,
                ).forEach { (sec, label) ->
                    SettingsIconChoicePill(
                        selected = prefs.autoLockDelaySeconds == sec,
                        icon = Icons.Default.Timer,
                        label = label,
                        onClick = { onAutoLockDelayChange(sec) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyAndNotificationsCard(
    prefs: UserPreferences,
    onHideNotificationContentChange: (Boolean) -> Unit,
    onHideInRecentsChange: (Boolean) -> Unit,
    onPickRingtone: () -> Unit,
    onPickCustomMusic: () -> Unit,
    onResetDefaultSound: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val hasPerm = remember(prefs) { ReminderNotificationHelper.hasNotificationPermission(context) }

    var isPlayingPreview by remember { mutableStateOf(false) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeRingtone by remember { mutableStateOf<Ringtone?>(null) }

    fun stopPreview() {
        runCatching { activeRingtone?.stop() }
        runCatching {
            activePlayer?.stop()
            activePlayer?.release()
        }
        activeRingtone = null
        activePlayer = null
        isPlayingPreview = false
    }

    DisposableEffect(Unit) {
        onDispose { stopPreview() }
    }

    SettingsSectionCard(
        icon = Icons.Default.PrivacyTip,
        title = strings.sectionNotifications,
        badge = if (hasPerm) strings.notificationsStatusAllowed else strings.notificationsStatusDenied,
    ) {
        CompactToggleRow(
            icon = if (prefs.hideNotificationContent) Icons.Default.NotificationsOff else Icons.Default.NotificationsActive,
            title = strings.hideNotificationContentLabel,
            checked = prefs.hideNotificationContent,
            onCheckedChange = onHideNotificationContentChange,
        )
        CompactToggleRow(
            icon = Icons.Default.ScreenLockPortrait,
            title = strings.hideInRecentsLabel,
            checked = prefs.hideInRecents,
            onCheckedChange = onHideInRecentsChange,
        )

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.MusicNote, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Column {
                            Text(strings.reminderSoundLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = prefs.reminderSoundTitle.ifBlank { strings.reminderSoundDefault },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    IconButton(onClick = {
                        if (isPlayingPreview) {
                            stopPreview()
                        } else {
                            val targetUri = prefs.reminderSoundUri.takeIf { it.isNotBlank() }?.let {
                                runCatching { Uri.parse(it) }.getOrNull()
                            } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

                            if (targetUri != null && prefs.reminderSoundUri.contains(".fileprovider")) {
                                val started = runCatching {
                                    val mp = MediaPlayer().apply {
                                        setAudioAttributes(
                                            AudioAttributes.Builder()
                                                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                                .build()
                                        )
                                        setDataSource(context, targetUri)
                                        setOnCompletionListener {
                                            it.release()
                                            activePlayer = null
                                            isPlayingPreview = false
                                        }
                                        prepare()
                                        start()
                                    }
                                    activePlayer = mp
                                    isPlayingPreview = true
                                }.isSuccess
                                if (!started) onShowMessage(strings.reminderSoundError)
                            } else if (targetUri != null) {
                                val started = runCatching {
                                    val r = RingtoneManager.getRingtone(context, targetUri)
                                    r?.play()
                                    activeRingtone = r
                                    isPlayingPreview = true
                                }.isSuccess
                                if (!started) onShowMessage(strings.reminderSoundError)
                            }
                        }
                    }) {
                        Icon(
                            imageVector = if (isPlayingPreview) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (isPlayingPreview) strings.reminderSoundStopPreview else strings.reminderSoundPreview,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            stopPreview()
                            onPickRingtone()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("pick_ringtone_btn"),
                    ) {
                        Icon(Icons.Default.NotificationsActive, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.reminderPickRingtone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            stopPreview()
                            onPickCustomMusic()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("pick_custom_music_btn"),
                    ) {
                        Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.reminderPickCustomMusic, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (prefs.reminderSoundUri.isNotBlank()) {
                    TextButton(
                        onClick = {
                            stopPreview()
                            onResetDefaultSound()
                        },
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text(strings.reminderSoundDefault)
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupSectionCard(
    prefs: UserPreferences,
    lastBackupText: String,
    isBackupOverdue: Boolean,
    signedInAccountLabel: String?,
    onBackupReminderDaysChange: (Int) -> Unit,
    onPromptBackup: (String) -> Unit,
    onOpenCloudAccount: () -> Unit,
) {
    val strings = LocalAppStrings.current
    SettingsSectionCard(icon = Icons.Default.EnhancedEncryption, title = strings.sectionBackup) {
        Surface(
            onClick = onOpenCloudAccount,
            color = if (signedInAccountLabel != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("backup_cloud_account_card"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(strings.accountCloudTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = signedInAccountLabel ?: strings.accountCloudSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }

        Surface(
            color = if (isBackupOverdue) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (isBackupOverdue) Icons.Default.WarningAmber else Icons.Default.History,
                    contentDescription = null,
                    tint = if (isBackupOverdue) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isBackupOverdue) strings.backupOverdueBanner else "${strings.lastBackupLabel}: $lastBackupText",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isBackupOverdue) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                0 to strings.backupReminderOff,
                7 to strings.backupReminderWeekly,
                30 to strings.backupReminderMonthly,
            ).forEach { (days, label) ->
                SettingsIconChoicePill(
                    selected = prefs.backupReminderDays == days,
                    icon = Icons.Default.EventRepeat,
                    label = label,
                    onClick = { onBackupReminderDaysChange(days) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onPromptBackup("EXPORT_FILE") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("export_backup_btn"),
            ) {
                Icon(Icons.Default.SaveAlt, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.backupSaveToFile, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { onPromptBackup("EXPORT_SHARE") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("share_backup_btn"),
            ) {
                Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.backupShareSystem, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        OutlinedButton(
            onClick = { onPromptBackup("RESTORE") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("restore_backup_btn"),
        ) {
            Icon(Icons.Default.Restore, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.restoreFromBackup)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onPromptBackup("DRIVE_UPLOAD") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("settings_drive_upload_btn"),
            ) {
                Icon(Icons.Default.CloudUpload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.driveUploadBackup, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { onPromptBackup("DRIVE_RESTORE") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("settings_drive_restore_btn"),
            ) {
                Icon(Icons.Default.CloudDownload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.driveRestoreBackup, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun StorageSectionCard(
    attachmentStorageBytes: Long,
    lang: AppLanguage,
    onCleanupOrphans: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val kb = (attachmentStorageBytes / 1024L).toInt()
    SettingsSectionCard(
        icon = Icons.Default.FolderZip,
        title = strings.sectionStorage,
        badge = "${PersianDigits.formatNumber(kb, lang)} KB",
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.SdStorage, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text(strings.storageUsageLabel, style = MaterialTheme.typography.bodyMedium)
            }
            OutlinedButton(onClick = onCleanupOrphans, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.CleaningServices, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.cleanupOrphansAction, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ToolsAndHelpContent(
    lang: AppLanguage,
    sampleDataLoaded: Boolean,
    onLoadSampleData: () -> Unit,
    onClearSampleData: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onSuppressNextAutoLock: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenAbout: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    SettingsSectionCard(icon = Icons.Default.Tune, title = strings.settingsTabTools) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!sampleDataLoaded) {
                OutlinedButton(
                    onClick = onLoadSampleData,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Dataset, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.loadSampleDataAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                OutlinedButton(
                    onClick = onClearSampleData,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.DeleteSweep, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.clearSampleDataAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(
                onClick = onReplayOnboarding,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.Replay, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.replayOnboardingAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    SettingsSectionCard(icon = Icons.AutoMirrored.Filled.HelpOutline, title = strings.sectionHelp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Storage, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Icon(Icons.Default.PhonelinkLock, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                Icon(Icons.Default.VerifiedUser, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
            }
            Text(
                text = strings.offlinePrivacyHelpText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    val versionBadge = "${BuildConfig.VERSION_NAME} (${PersianDigits.formatNumber(BuildConfig.VERSION_CODE, lang)})"

    fun openExternalOrCopy(uriString: String, copyValue: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(strings.appName, copyValue))
        onSuppressNextAutoLock()
        val opened = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uriString)))
        }.isSuccess
        if (!opened) {
            onShowMessage("${strings.aboutCopiedMsg}: $copyValue")
        }
    }

    SettingsSectionCard(
        icon = Icons.Default.Info,
        title = strings.aboutUsTitle,
        badge = versionBadge,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Column {
                    Text(strings.aboutDeveloperLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(strings.aboutDeveloperName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = "${strings.aboutVersionLabel}: ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { openExternalOrCopy("https://wa.me/kaminfo09", "@kaminfo09") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("about_whatsapp_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${strings.aboutWhatsappLabel}: @kaminfo09", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { openExternalOrCopy("https://t.me/kaminfo1", "@kaminfo1") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("about_telegram_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${strings.aboutTelegramLabel}: @kaminfo1", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(
                onClick = { openExternalOrCopy("mailto:mirzae.uast@gmail.com", "mirzae.uast@gmail.com") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("about_email_btn"),
            ) {
                Icon(Icons.Default.Email, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("${strings.aboutEmailLabel}: mirzae.uast@gmail.com", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onOpenAbout,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("settings_open_about_btn"),
            ) {
                Icon(Icons.Default.Info, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.aboutFullPageAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
