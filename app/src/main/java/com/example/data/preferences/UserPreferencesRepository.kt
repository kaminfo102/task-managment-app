package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.date.WeekStartDay
import com.example.core.l10n.AppLanguage
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.DisplayDensity
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "roozchin_prefs")

enum class LockMethod { NONE, PIN, PASSWORD, PATTERN, FINGERPRINT, FACE, BIOMETRIC }

@Serializable
data class CustomFocusPreset(
    val id: String,
    val title: String,
    val minutes: Int,
    val isBreak: Boolean = false,
)

@Serializable
data class PortableSettingsSnapshot(
    val language: String,
    val themeMode: String,
    val accentPalette: String,
    val density: String,
    val reduceMotion: Boolean,
    val weekStartDay: String,
    val use24HourTime: Boolean,
    val hideNotificationContent: Boolean,
    val hideInRecents: Boolean,
    val profileName: String = "",
    val profileRole: String = "",
    val profileEmail: String = "",
    val profileBio: String = "",
    val profileAvatarColorIndex: Int = 0,
    val customFocusPresetsJson: String = "",
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.FA,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val accentPalette: AccentPalette = AccentPalette.MINT,
    val density: DisplayDensity = DisplayDensity.COMFORTABLE,
    val reduceMotion: Boolean = false,
    val weekStartDay: WeekStartDay = WeekStartDay.SATURDAY,
    val use24HourTime: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val reminderPermissionAsked: Boolean = false,
    val hideNotificationContent: Boolean = false,
    val hideInRecents: Boolean = false,
    val lockMethod: LockMethod = LockMethod.NONE,
    val autoLockDelaySeconds: Int = 0,
    val lastBackupMillis: Long? = null,
    val backupReminderDays: Int = 0,
    val sampleDataLoaded: Boolean = false,
    val focusSessionsCount: Int = 0,
    val focusMinutesTotal: Int = 0,
    val profileName: String = "",
    val profileRole: String = "",
    val profileEmail: String = "",
    val profileBio: String = "",
    val profileAvatarPath: String = "",
    val profileAvatarColorIndex: Int = 0,
    val profileAvatarUpdatedAt: Long = 0L,
    val reminderSoundUri: String = "",
    val reminderSoundTitle: String = "",
    val customFocusPresetsJson: String = "",
    val verifiedPhoneNumber: String = "",
) {
    val customFocusPresets: List<CustomFocusPreset>
        get() = parseCustomFocusPresets(customFocusPresetsJson)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parseCustomFocusPresets(raw: String): List<CustomFocusPreset> {
            if (raw.isBlank()) return emptyList()
            return runCatching { json.decodeFromString<List<CustomFocusPreset>>(raw) }.getOrDefault(emptyList())
        }

        fun encodeCustomFocusPresets(list: List<CustomFocusPreset>): String {
            return runCatching { json.encodeToString(list) }.getOrDefault("[]")
        }
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent_palette")
        val DENSITY = stringPreferencesKey("density")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val WEEK_START = stringPreferencesKey("week_start")
        val USE_24H = booleanPreferencesKey("use_24h")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val REMINDER_ASKED = booleanPreferencesKey("reminder_permission_asked")
        val HIDE_NOTIF_CONTENT = booleanPreferencesKey("hide_notif_content")
        val HIDE_RECENTS = booleanPreferencesKey("hide_in_recents")
        val LOCK_METHOD = stringPreferencesKey("lock_method")
        val AUTO_LOCK_DELAY = intPreferencesKey("auto_lock_delay")
        val LAST_BACKUP = longPreferencesKey("last_backup_millis")
        val BACKUP_REMINDER_DAYS = intPreferencesKey("backup_reminder_days")
        val SAMPLE_LOADED = booleanPreferencesKey("sample_data_loaded")
        val FOCUS_SESSIONS = intPreferencesKey("focus_sessions_count")
        val FOCUS_MINUTES = intPreferencesKey("focus_minutes_total")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_ROLE = stringPreferencesKey("profile_role")
        val PROFILE_EMAIL = stringPreferencesKey("profile_email")
        val PROFILE_BIO = stringPreferencesKey("profile_bio")
        val PROFILE_AVATAR_PATH = stringPreferencesKey("profile_avatar_path")
        val PROFILE_AVATAR_COLOR = intPreferencesKey("profile_avatar_color")
        val PROFILE_AVATAR_UPDATED = longPreferencesKey("profile_avatar_updated")
        val REMINDER_SOUND_URI = stringPreferencesKey("reminder_sound_uri")
        val REMINDER_SOUND_TITLE = stringPreferencesKey("reminder_sound_title")
        val CUSTOM_FOCUS_PRESETS = stringPreferencesKey("custom_focus_presets")
        val VERIFIED_PHONE_NUMBER = stringPreferencesKey("verified_phone_number")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { p ->
        val lang = runCatching { AppLanguage.valueOf(p[Keys.LANGUAGE] ?: "FA") }.getOrDefault(AppLanguage.FA)
        val defaultWeekStart = if (lang == AppLanguage.FA) WeekStartDay.SATURDAY else WeekStartDay.MONDAY
        UserPreferences(
            language = lang,
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "LIGHT") }.getOrDefault(ThemeMode.LIGHT),
            accentPalette = runCatching { AccentPalette.valueOf(p[Keys.ACCENT] ?: "MINT") }.getOrDefault(AccentPalette.MINT),
            density = runCatching { DisplayDensity.valueOf(p[Keys.DENSITY] ?: "COMFORTABLE") }.getOrDefault(DisplayDensity.COMFORTABLE),
            reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
            weekStartDay = runCatching {
                WeekStartDay.valueOf(p[Keys.WEEK_START] ?: defaultWeekStart.name)
            }.getOrDefault(defaultWeekStart),
            use24HourTime = p[Keys.USE_24H] ?: true,
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            reminderPermissionAsked = p[Keys.REMINDER_ASKED] ?: false,
            hideNotificationContent = p[Keys.HIDE_NOTIF_CONTENT] ?: false,
            hideInRecents = p[Keys.HIDE_RECENTS] ?: false,
            lockMethod = runCatching { LockMethod.valueOf(p[Keys.LOCK_METHOD] ?: "NONE") }.getOrDefault(LockMethod.NONE),
            autoLockDelaySeconds = p[Keys.AUTO_LOCK_DELAY] ?: 0,
            lastBackupMillis = p[Keys.LAST_BACKUP],
            backupReminderDays = p[Keys.BACKUP_REMINDER_DAYS] ?: 0,
            sampleDataLoaded = p[Keys.SAMPLE_LOADED] ?: false,
            focusSessionsCount = p[Keys.FOCUS_SESSIONS] ?: 0,
            focusMinutesTotal = p[Keys.FOCUS_MINUTES] ?: 0,
            profileName = p[Keys.PROFILE_NAME].orEmpty(),
            profileRole = p[Keys.PROFILE_ROLE].orEmpty(),
            profileEmail = p[Keys.PROFILE_EMAIL].orEmpty(),
            profileBio = p[Keys.PROFILE_BIO].orEmpty(),
            profileAvatarPath = p[Keys.PROFILE_AVATAR_PATH].orEmpty(),
            profileAvatarColorIndex = p[Keys.PROFILE_AVATAR_COLOR] ?: 0,
            profileAvatarUpdatedAt = p[Keys.PROFILE_AVATAR_UPDATED] ?: 0L,
            reminderSoundUri = p[Keys.REMINDER_SOUND_URI].orEmpty(),
            reminderSoundTitle = p[Keys.REMINDER_SOUND_TITLE].orEmpty(),
            customFocusPresetsJson = p[Keys.CUSTOM_FOCUS_PRESETS].orEmpty(),
            verifiedPhoneNumber = p[Keys.VERIFIED_PHONE_NUMBER].orEmpty(),
        )
    }

    suspend fun getCurrent(): UserPreferences = preferencesFlow.first()

    suspend fun setLanguage(language: AppLanguage, updateWeekStartDefault: Boolean = true) {
        context.dataStore.edit { p ->
            p[Keys.LANGUAGE] = language.name
            if (updateWeekStartDefault && Keys.WEEK_START !in p) {
                p[Keys.WEEK_START] = if (language == AppLanguage.FA) WeekStartDay.SATURDAY.name else WeekStartDay.MONDAY.name
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAccentPalette(accent: AccentPalette) = context.dataStore.edit { it[Keys.ACCENT] = accent.name }
    suspend fun setDensity(density: DisplayDensity) = context.dataStore.edit { it[Keys.DENSITY] = density.name }
    suspend fun setReduceMotion(reduce: Boolean) = context.dataStore.edit { it[Keys.REDUCE_MOTION] = reduce }
    suspend fun setWeekStartDay(day: WeekStartDay) = context.dataStore.edit { it[Keys.WEEK_START] = day.name }
    suspend fun setUse24HourTime(use24: Boolean) = context.dataStore.edit { it[Keys.USE_24H] = use24 }
    suspend fun setOnboardingCompleted(done: Boolean) = context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    suspend fun setReminderPermissionAsked(asked: Boolean) = context.dataStore.edit { it[Keys.REMINDER_ASKED] = asked }
    suspend fun setHideNotificationContent(hide: Boolean) = context.dataStore.edit { it[Keys.HIDE_NOTIF_CONTENT] = hide }
    suspend fun setHideInRecents(hide: Boolean) = context.dataStore.edit { it[Keys.HIDE_RECENTS] = hide }
    suspend fun setLockMethod(method: LockMethod) = context.dataStore.edit { it[Keys.LOCK_METHOD] = method.name }
    suspend fun setAutoLockDelaySeconds(seconds: Int) = context.dataStore.edit { it[Keys.AUTO_LOCK_DELAY] = seconds }
    suspend fun setLastBackupMillis(millis: Long) = context.dataStore.edit { it[Keys.LAST_BACKUP] = millis }
    suspend fun setBackupReminderDays(days: Int) = context.dataStore.edit { it[Keys.BACKUP_REMINDER_DAYS] = days }
    suspend fun setSampleDataLoaded(loaded: Boolean) = context.dataStore.edit { it[Keys.SAMPLE_LOADED] = loaded }

    suspend fun setReminderSound(uri: String, title: String) {
        context.dataStore.edit { p ->
            p[Keys.REMINDER_SOUND_URI] = uri
            p[Keys.REMINDER_SOUND_TITLE] = title
        }
    }

    suspend fun saveCustomFocusPresets(presets: List<CustomFocusPreset>) {
        context.dataStore.edit { p ->
            p[Keys.CUSTOM_FOCUS_PRESETS] = UserPreferences.encodeCustomFocusPresets(presets)
        }
    }

    suspend fun recordFocusSession(minutes: Int) {
        context.dataStore.edit { p ->
            p[Keys.FOCUS_SESSIONS] = (p[Keys.FOCUS_SESSIONS] ?: 0) + 1
            p[Keys.FOCUS_MINUTES] = (p[Keys.FOCUS_MINUTES] ?: 0) + minutes
        }
    }

    suspend fun updateUserProfile(
        name: String,
        role: String,
        email: String,
        bio: String,
        avatarColorIndex: Int,
    ) {
        context.dataStore.edit { p ->
            p[Keys.PROFILE_NAME] = name.trim()
            p[Keys.PROFILE_ROLE] = role.trim()
            p[Keys.PROFILE_EMAIL] = email.trim()
            p[Keys.PROFILE_BIO] = bio.trim()
            p[Keys.PROFILE_AVATAR_COLOR] = avatarColorIndex.coerceIn(0, 4)
        }
    }

    suspend fun updateProfileAvatarPath(path: String) {
        context.dataStore.edit { p ->
            p[Keys.PROFILE_AVATAR_PATH] = path
            p[Keys.PROFILE_AVATAR_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun setVerifiedPhoneNumber(phone: String) {
        context.dataStore.edit { p ->
            p[Keys.VERIFIED_PHONE_NUMBER] = phone.trim()
        }
    }

    suspend fun exportPortableSnapshot(): PortableSettingsSnapshot {
        val current = getCurrent()
        return PortableSettingsSnapshot(
            language = current.language.name,
            themeMode = current.themeMode.name,
            accentPalette = current.accentPalette.name,
            density = current.density.name,
            reduceMotion = current.reduceMotion,
            weekStartDay = current.weekStartDay.name,
            use24HourTime = current.use24HourTime,
            hideNotificationContent = current.hideNotificationContent,
            hideInRecents = current.hideInRecents,
            profileName = current.profileName,
            profileRole = current.profileRole,
            profileEmail = current.profileEmail,
            profileBio = current.profileBio,
            profileAvatarColorIndex = current.profileAvatarColorIndex,
            customFocusPresetsJson = current.customFocusPresetsJson,
        )
    }

    /** Applies portable settings during backup restore without touching device lock/biometric settings! */
    suspend fun applyPortableSnapshot(snapshot: PortableSettingsSnapshot) {
        context.dataStore.edit { p ->
            p[Keys.LANGUAGE] = snapshot.language
            p[Keys.THEME_MODE] = snapshot.themeMode
            p[Keys.ACCENT] = snapshot.accentPalette
            p[Keys.DENSITY] = snapshot.density
            p[Keys.REDUCE_MOTION] = snapshot.reduceMotion
            p[Keys.WEEK_START] = snapshot.weekStartDay
            p[Keys.USE_24H] = snapshot.use24HourTime
            p[Keys.HIDE_NOTIF_CONTENT] = snapshot.hideNotificationContent
            p[Keys.HIDE_RECENTS] = snapshot.hideInRecents
            p[Keys.PROFILE_NAME] = snapshot.profileName
            p[Keys.PROFILE_ROLE] = snapshot.profileRole
            p[Keys.PROFILE_EMAIL] = snapshot.profileEmail
            p[Keys.PROFILE_BIO] = snapshot.profileBio
            p[Keys.PROFILE_AVATAR_COLOR] = snapshot.profileAvatarColorIndex
            if (snapshot.customFocusPresetsJson.isNotBlank()) {
                p[Keys.CUSTOM_FOCUS_PRESETS] = snapshot.customFocusPresetsJson
            }
        }
    }
}
