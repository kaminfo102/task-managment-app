package com.example.core.l10n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage { FA, EN }

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { PersianStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.FA }

@Immutable
interface AppStrings {
    val appName: String
    val appTagline: String
    // Bottom Navigation
    val navToday: String
    val navCalendar: String
    val navGoals: String
    val navSettings: String
    // Common Actions
    val addTask: String
    val quickAddPlaceholder: String
    val titleRequiredError: String
    val save: String
    val cancel: String
    val delete: String
    val deleteForever: String
    val archive: String
    val restore: String
    val edit: String
    val undo: String
    val skip: String
    val next: String
    val getStarted: String
    val close: String
    val confirm: String
    val search: String
    val clearFilters: String
    val today: String
    val tomorrow: String
    val noDateInbox: String
    val allDay: String
    val pickDate: String
    val pickTime: String
    val clearTime: String
    val moreDetails: String
    val lessDetails: String
    // Today Screen
    val todayTitle: String
    val overdueSection: String
    val dueTodaySection: String
    val inboxSection: String
    val completedTodaySection: String
    val archivedTrashTitle: String
    val emptyTodayTitle: String
    val emptyTodayHint: String
    val emptyInboxTitle: String
    val emptyInboxHint: String
    val taskDeletedUndo: String
    val taskArchivedUndo: String
    val searchHint: String
    val filterAll: String
    val filterPriority: String
    val filterStatus: String
    val filterGoal: String
    val sortLabel: String
    val sortDueDate: String
    val sortPriority: String
    val sortTitle: String
    val statusActive: String
    val statusInProgress: String
    val statusCompleted: String
    val statusArchived: String
    val statusTrashed: String
    // Priorities
    val priorityLow: String
    val priorityMedium: String
    val priorityHigh: String
    val priorityUrgent: String
    // Task Detail / Editor
    val taskTitleLabel: String
    val taskDescLabel: String
    val priorityLabel: String
    val durationLabel: String
    val durationMinutesSuffix: String
    val projectLabel: String
    val tagsLabel: String
    val tagsHint: String
    val linkedGoalLabel: String
    val noGoal: String
    val checklistLabel: String
    val addChecklistItem: String
    val attachmentsLabel: String
    val addAttachment: String
    val attachmentLimitNote: String
    val attachmentTooLarge: String
    val attachmentInsufficientSpace: String
    val attachmentCopyFailed: String
    val attachmentMissingFile: String
    val openAttachment: String
    val shareAttachment: String
    val previewAttachment: String
    val reminderLabel: String
    val reminderNone: String
    val reminderAtDueTime: String
    val reminder15MinBefore: String
    val reminder1HourBefore: String
    val reminderPermissionDeniedNote: String
    val recurrenceLabel: String
    val recurrenceNone: String
    val recurrenceDaily: String
    val recurrenceWeekly: String
    val recurrenceMonthly: String
    val recurrenceMonthlyPolicyTitle: String
    val recurrencePolicyLastValid: String
    val recurrencePolicySkipMonth: String
    val recurrencePolicyExplain: String
    val recurrenceEndLabel: String
    val recurrenceEndNever: String
    val recurrenceEndUntil: String
    val recurrenceEndCount: String
    val recurringEditPromptTitle: String
    val recurringEditThisOnly: String
    val recurringEditThisAndFuture: String
    val reschedule: String
    // Calendar Screen
    val calendarMonth: String
    val calendarWeek: String
    val calendarDay: String
    val thisWeekTitle: String
    val addForSelectedDay: String
    val noTasksForDay: String
    val jumpToToday: String
    val manualDateLabel: String
    val manualDatePlaceholderJalali: String
    val manualDatePlaceholderGregorian: String
    val dateInvalidFormat: String
    val dateInvalidMonth: String
    val dateInvalidDayPrefix: String
    val dateOutOfBounds: String
    val dateRangeOrderError: String
    val selectRangeMode: String
    val rangeStartLabel: String
    val rangeEndLabel: String
    // Goals & Reports
    val goalsTitle: String
    val addGoal: String
    val goalTitleLabel: String
    val goalDescLabel: String
    val goalCategoryLabel: String
    val goalProgressModeLabel: String
    val progressModeManual: String
    val progressModeMilestones: String
    val progressModeLinkedTasks: String
    val goalNoMembersYet: String
    val goalRecurringNote: String
    val milestonesLabel: String
    val addMilestone: String
    val linkedTasksLabel: String
    val templatesAndReviewTitle: String
    val weeklyReviewTemplate: String
    val goalTemplateFitness: String
    val goalTemplateLearning: String
    val localReportsTitle: String
    val reportCompletedLast7Days: String
    val reportCompletedThisMonth: String
    val reportCriteriaNote: String
    val emptyGoalsTitle: String
    val emptyGoalsHint: String
    // Settings
    val settingsTitle: String
    val settingsSearchHint: String
    val sectionAppearance: String
    val sectionLanguage: String
    val sectionCalendar: String
    val sectionNotifications: String
    val sectionSecurity: String
    val sectionBackup: String
    val sectionStorage: String
    val sectionHelp: String
    val themeModeLabel: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val accentColorLabel: String
    val densityLabel: String
    val densityComfortable: String
    val densityCompact: String
    val reduceMotionLabel: String
    val languageLabel: String
    val timeFormatLabel: String
    val timeFormat24h: String
    val timeFormat12h: String
    val weekStartLabel: String
    val weekStartSaturday: String
    val weekStartSunday: String
    val weekStartMonday: String
    val notificationsStatusAllowed: String
    val notificationsStatusDenied: String
    val hideNotificationContentLabel: String
    val hideInRecentsLabel: String
    val lockMethodLabel: String
    val lockNone: String
    val lockPin: String
    val lockPassword: String
    val lockPattern: String
    val lockBiometric: String
    val lockFingerprint: String
    val lockFace: String
    val lockBiometricUnavailable: String
    val lockBiometricNotEnrolled: String
    val lockFallbackCredentialLabel: String
    val lockFallbackConfigured: String
    val autoLockDelayLabel: String
    val autoLockImmediate: String
    val autoLock30s: String
    val autoLock60s: String
    val autoLock5m: String
    val lockWarningBeforeSetup: String
    val enterCredentialPrompt: String
    val confirmCredentialPrompt: String
    val wrongCredentialError: String
    val tooManyAttemptsLocked: String
    val unlockWithBiometric: String
    val unlockWithFingerprint: String
    val unlockWithFace: String
    val useFallbackCredential: String
    val lastBackupLabel: String
    val neverBackedUp: String
    val backupReminderLabel: String
    val backupReminderOff: String
    val backupReminderWeekly: String
    val backupReminderMonthly: String
    val backupOverdueBanner: String
    val createEncryptedBackup: String
    val backupSaveToFile: String
    val backupShareSystem: String
    val backupExportedSuccess: String
    val restoreFromBackup: String
    val backupPasswordLabel: String
    val backupPasswordHint: String
    val restorePreviewTitle: String
    val restorePreviewIntegrityOk: String
    val restorePreviewDetailsFormat: String
    val restoreReplaceWarning: String
    val restoreSuccessMsg: String
    val restoreWrongPasswordOrCorrupt: String
    val storageUsageLabel: String
    val cleanupOrphansAction: String
    val loadSampleDataAction: String
    val clearSampleDataAction: String
    val replayOnboardingAction: String
    val offlinePrivacyHelpText: String
    // Onboarding
    val onboardingChooseLang: String
    val onboardingSlide1Title: String
    val onboardingSlide1Body: String
    val onboardingSlide2Title: String
    val onboardingSlide2Body: String
    val onboardingSlide3Title: String
    val onboardingSlide3Body: String
    // Notification content
    val notifPrivateTitle: String
    val notifPrivateBody: String
    val notifSnooze15: String
    val notifBackupReminderTitle: String
    val notifBackupReminderBody: String
    // Image 1 Home & Schedule Polish
    val greetingMorning: String
    val greetingAfternoon: String
    val greetingEvening: String
    val totalTasksLabel: String
    val completeStatusLabel: String
    val pendingStatusLabel: String
    val onGoingSection: String
    val seeAll: String
    val upcomingTabLabel: String
    // Image 2 Focus Timer & Analytics
    val focusTimerTitle: String
    val focusModeLabel: String
    val focusShortBreak: String
    val focusLongBreak: String
    val focusStart: String
    val focusPause: String
    val focusStop: String
    val focusingOnLabel: String
    val focusSelectTaskHint: String
    val focusSessionCompleted: String
    val focusActionLabel: String
    val analyticsStreakLabel: String
    val analyticsFocusTotalLabel: String
    val analyticsBestDayLabel: String
    val analyticsWeeklyRateLabel: String
    val analyticsDailyActivityTitle: String
    val analyticsDaysSuffix: String
    val analyticsSessionsLabel: String
    // Phone System Pattern Lock & Backup Fallback
    val lockDevicePatternUnavailable: String
    val lockOpenSystemSecurity: String
    val unlockWithPhonePattern: String
    val backupSavedLocalFallback: String
    // Categorized Settings Tabs & Badges
    val settingsTabGeneral: String
    val settingsTabSecurity: String
    val settingsTabBackup: String
    val settingsTabTools: String
    val settingsLockedBadge: String
    val settingsUnlockedBadge: String
    // User Profile
    val profileTitle: String
    val editProfile: String
    val profileSetupPrompt: String
    val profileSubtitleHint: String
    val profileNameLabel: String
    val profileRoleLabel: String
    val profileEmailLabel: String
    val profileBioLabel: String
    val profileChangePhoto: String
    val profileRemovePhoto: String
    val profileSavedMsg: String
    val profilePhotoErrorMsg: String
    val profileAvatarStyleLabel: String
    // Reminder Sound & Interactive Notification Actions
    val notifMarkDone: String
    val notifMarkInProgress: String
    val reminderSoundLabel: String
    val reminderSoundDefault: String
    val reminderPickRingtone: String
    val reminderPickCustomMusic: String
    val reminderSoundPreview: String
    val reminderSoundStopPreview: String
    val reminderSoundSaved: String
    val reminderSoundError: String
    // Custom Focus Presets & Manual Duration
    val focusCustomPresetAdd: String
    val focusCustomPresetTitleLabel: String
    val focusDurationMinutesLabel: String
    val focusEditDuration: String
    val focusCustomPresetEdit: String
    // About Us & Developer Contact
    val aboutUsTitle: String
    val aboutVersionLabel: String
    val aboutDeveloperLabel: String
    val aboutDeveloperName: String
    val aboutWhatsappLabel: String
    val aboutTelegramLabel: String
    val aboutEmailLabel: String
    val aboutCopiedMsg: String
    // Cloud Account, Gmail Sign-In, Phone OTP, Firestore & Google Drive
    val accountCloudTitle: String
    val accountCloudSubtitle: String
    val accountSignedOutBadge: String
    val accountSignedInBadge: String
    val authSignInWithGoogle: String
    val authPhoneTab: String
    val authGoogleTab: String
    val authPhoneLabel: String
    val authPhoneHint: String
    val authSendOtp: String
    val authResendOtp: String
    val authOtpCodeLabel: String
    val authVerifyOtp: String
    val authOtpSentMsg: String
    val authInvalidPhoneMsg: String
    val authInvalidOtpMsg: String
    val authSignedInSuccessMsg: String
    val authSignOut: String
    val cloudSyncNow: String
    val cloudRestoreFromCloud: String
    val cloudSyncSuccessFormat: String
    val cloudRestoreSuccessFormat: String
    val cloudSyncFailedMsg: String
    val cloudLastSyncTasksGoalsFormat: String
    val driveBackupTitle: String
    val driveUploadBackup: String
    val driveRestoreBackup: String
    val driveUploadSuccessMsg: String
    val driveRestoreNoFileMsg: String
    val driveActionFailedMsg: String
    val driveSignInRequiredMsg: String
    val smsIrMissingKeyMsg: String
    val smsIrOtpExpiredMsg: String
    val smsIrTooManyAttemptsMsg: String
    val smsIrTemplateNote: String
    val authConnectGoogleForCloudMsg: String
    val aboutHighlightsTitle: String
    val aboutFeatureOffline: String
    val aboutFeatureEncrypted: String
    val aboutFeatureCalendar: String
    val aboutDeveloperBio: String
    val aboutFullPageAction: String
    // External Admin Remote Config
    val authMethodDisabledByAdmin: String
    val cloudFeatureDisabledByAdmin: String
    val adminMaintenanceTitle: String
    val adminMaintenanceBody: String
    val adminAnnouncementLabel: String
    val dismissLabel: String
    // Network Connectivity & Online Sync Status
    val noInternetBannerTitle: String
    val noInternetBannerBody: String
    val noInternetActionError: String
    val internetRestoredMsg: String
    val retryConnectionLabel: String
    val remoteConfigSyncedOnlineLabel: String
    val remoteConfigOfflineCacheLabel: String
    val refreshRemoteConfigLabel: String
}

object PersianStrings : AppStrings {
    override val appName = "روزچین"
    override val appTagline = "کارها، تقویم شمسی و اهداف؛ کاملاً آفلاین"
    override val navToday = "امروز"
    override val navCalendar = "تقویم"
    override val navGoals = "اهداف"
    override val navSettings = "تنظیمات"
    override val addTask = "افزودن کار"
    override val quickAddPlaceholder = "عنوان کار را بنویسید..."
    override val titleRequiredError = "عنوان کار نمی‌تواند خالی باشد."
    override val save = "ذخیره"
    override val cancel = "انصراف"
    override val delete = "حذف"
    override val deleteForever = "حذف نهایی"
    override val archive = "بایگانی"
    override val restore = "بازیابی"
    override val edit = "ویرایش"
    override val undo = "واگرد"
    override val skip = "رد کردن"
    override val next = "بعدی"
    override val getStarted = "شروع"
    override val close = "بستن"
    override val confirm = "تأیید"
    override val search = "جست‌وجو"
    override val clearFilters = "پاک‌کردن فیلترها"
    override val today = "امروز"
    override val tomorrow = "فردا"
    override val noDateInbox = "صندوق ورودی (بدون تاریخ)"
    override val allDay = "تمام‌روز"
    override val pickDate = "انتخاب تاریخ"
    override val pickTime = "انتخاب ساعت"
    override val clearTime = "حذف ساعت"
    override val moreDetails = "جزئیات بیشتر"
    override val lessDetails = "جزئیات کمتر"
    override val todayTitle = "امروز"
    override val overdueSection = "عقب‌افتاده"
    override val dueTodaySection = "کارهای امروز"
    override val inboxSection = "صندوق ورودی"
    override val completedTodaySection = "تکمیل‌شده‌های امروز"
    override val archivedTrashTitle = "بایگانی و سطل زباله"
    override val emptyTodayTitle = "امروز خلوت است"
    override val emptyTodayHint = "با دکمهٔ + در چند ثانیه یک کار تازه ثبت کنید."
    override val emptyInboxTitle = "صندوق ورودی خالی است"
    override val emptyInboxHint = "کارهای بدون تاریخ در این بخش نگه داشته می‌شوند."
    override val taskDeletedUndo = "کار به سطل زباله منتقل شد"
    override val taskArchivedUndo = "کار بایگانی شد"
    override val searchHint = "جست‌وجو در عنوان و توضیح..."
    override val filterAll = "همه"
    override val filterPriority = "اولویت"
    override val filterStatus = "وضعیت"
    override val filterGoal = "هدف"
    override val sortLabel = "مرتب‌سازی"
    override val sortDueDate = "تاریخ موعد"
    override val sortPriority = "اولویت"
    override val sortTitle = "عنوان"
    override val statusActive = "فعال"
    override val statusInProgress = "در حال انجام"
    override val statusCompleted = "تکمیل‌شده"
    override val statusArchived = "بایگانی"
    override val statusTrashed = "سطل زباله"
    override val priorityLow = "کم"
    override val priorityMedium = "متوسط"
    override val priorityHigh = "بالا"
    override val priorityUrgent = "فوری"
    override val taskTitleLabel = "عنوان کار"
    override val taskDescLabel = "توضیحات"
    override val priorityLabel = "اولویت"
    override val durationLabel = "مدت تخمینی"
    override val durationMinutesSuffix = "دقیقه"
    override val projectLabel = "پروژه"
    override val tagsLabel = "برچسب‌ها"
    override val tagsHint = "با ویرگول جدا کنید (مثلاً: کار، مطالعه)"
    override val linkedGoalLabel = "هدف مرتبط"
    override val noGoal = "بدون هدف"
    override val checklistLabel = "چک‌لیست"
    override val addChecklistItem = "افزودن مورد جدید..."
    override val attachmentsLabel = "پیوست‌ها"
    override val addAttachment = "افزودن فایل پیوست"
    override val attachmentLimitNote = "سقف هر فایل ۲۵ مگابایت است و فایل در فضای خصوصی برنامه کپی می‌شود."
    override val attachmentTooLarge = "اندازهٔ فایل از سقف مجاز ۲۵ مگابایت بیشتر است."
    override val attachmentInsufficientSpace = "فضای ذخیره‌سازی کافی برای کپی فایل وجود ندارد."
    override val attachmentCopyFailed = "کپی فایل کامل نشد و عملیات لغو شد."
    override val attachmentMissingFile = "فایل پیوست در فضای برنامه یافت نشد."
    override val openAttachment = "باز کردن"
    override val shareAttachment = "اشتراک‌گذاری"
    override val previewAttachment = "پیش‌نمایش"
    override val reminderLabel = "یادآور محلی"
    override val reminderNone = "بدون یادآور"
    override val reminderAtDueTime = "دقیقاً سر موعد"
    override val reminder15MinBefore = "۱۵ دقیقه قبل"
    override val reminder1HourBefore = "۱ ساعت قبل"
    override val reminderPermissionDeniedNote = "مجوز اعلان داده نشده است؛ کار ذخیره می‌شود اما اعلان نمایش داده نمی‌شود."
    override val recurrenceLabel = "تکرار"
    override val recurrenceNone = "بدون تکرار"
    override val recurrenceDaily = "روزانه"
    override val recurrenceWeekly = "هفتگی"
    override val recurrenceMonthly = "ماهانه (شمسی)"
    override val recurrenceMonthlyPolicyTitle = "وقتی شمارهٔ روز در ماه مقصد وجود ندارد:"
    override val recurrencePolicyLastValid = "آخرین روز معتبر ماه"
    override val recurrencePolicySkipMonth = "رد کردن آن ماه"
    override val recurrencePolicyExplain = "مثلاً روز ۳۱ در مهر ۳۰روزه یا اسفند ۲۹روزه، به‌طور پیش‌فرض روی آخرین روز معتبر همان ماه قرار می‌گیرد."
    override val recurrenceEndLabel = "پایان تکرار"
    override val recurrenceEndNever = "همیشگی"
    override val recurrenceEndUntil = "تا تاریخ"
    override val recurrenceEndCount = "تعداد دفعات"
    override val recurringEditPromptTitle = "ویرایش کار تکرارشونده"
    override val recurringEditThisOnly = "فقط این نوبت"
    override val recurringEditThisAndFuture = "این نوبت و نوبت‌های بعدی"
    override val reschedule = "جابه‌جایی تاریخ"
    override val calendarMonth = "ماه"
    override val calendarWeek = "هفته"
    override val calendarDay = "روز"
    override val thisWeekTitle = "این هفته"
    override val addForSelectedDay = "افزودن کار برای این روز"
    override val noTasksForDay = "برای این روز کاری ثبت نشده است."
    override val jumpToToday = "پرش به امروز"
    override val manualDateLabel = "ورود دستی تاریخ (مثال ۱۴۰۴/۰۱/۱۵)"
    override val manualDatePlaceholderJalali = "۱۴۰۴/۰۱/۱۵"
    override val manualDatePlaceholderGregorian = "2026-03-21"
    override val dateInvalidFormat = "قالب تاریخ معتبر نیست (سال/ماه/روز)."
    override val dateInvalidMonth = "شمارهٔ ماه باید بین ۱ تا ۱۲ باشد."
    override val dateInvalidDayPrefix = "روز معتبر این ماه بین ۱ تا "
    override val dateOutOfBounds = "تاریخ خارج از بازهٔ مجاز است."
    override val dateRangeOrderError = "تاریخ شروع نباید بعد از تاریخ پایان باشد."
    override val selectRangeMode = "انتخاب بازهٔ زمانی"
    override val rangeStartLabel = "از تاریخ"
    override val rangeEndLabel = "تا تاریخ"
    override val goalsTitle = "اهداف"
    override val addGoal = "هدف جدید"
    override val goalTitleLabel = "عنوان هدف"
    override val goalDescLabel = "توضیح هدف"
    override val goalCategoryLabel = "دسته‌بندی"
    override val goalProgressModeLabel = "روش محاسبهٔ پیشرفت"
    override val progressModeManual = "پیشرفت دستی"
    override val progressModeMilestones = "بر اساس نقاط عطف"
    override val progressModeLinkedTasks = "بر اساس کارهای مرتبط"
    override val goalNoMembersYet = "هنوز عضوی ثبت نشده؛ درصد نمایش داده نمی‌شود."
    override val goalRecurringNote = "نوبت‌های آیندهٔ کارهای تکرارشونده وارد مخرج پیشرفت نمی‌شوند."
    override val milestonesLabel = "نقاط عطف"
    override val addMilestone = "افزودن نقطهٔ عطف..."
    override val linkedTasksLabel = "کارهای مرتبط"
    override val templatesAndReviewTitle = "مرور هفتگی و الگوهای آماده"
    override val weeklyReviewTemplate = "الگوی مرور هفتگی"
    override val goalTemplateFitness = "الگوی تندرستی و ورزش"
    override val goalTemplateLearning = "الگوی یادگیری مهارت"
    override val localReportsTitle = "گزارش عملکرد واقعی"
    override val reportCompletedLast7Days = "تکمیل‌شده در ۷ روز گذشته"
    override val reportCompletedThisMonth = "تکمیل‌شده در این ماه شمسی"
    override val reportCriteriaNote = "محاسبه‌شده از کارها و نوبت‌های تکمیل‌شدهٔ واقعی روی دستگاه (بدون کارهای حذف‌شده)."
    override val emptyGoalsTitle = "هنوز هدفی تعریف نکرده‌اید"
    override val emptyGoalsHint = "کارهای روزانه را به اهداف بلندمدت وصل کنید تا پیشرفت واقعی را ببینید."
    override val settingsTitle = "تنظیمات"
    override val settingsSearchHint = "جست‌وجو در تنظیمات..."
    override val sectionAppearance = "ظاهر و نمایش"
    override val sectionLanguage = "زبان و زمان"
    override val sectionCalendar = "تقویم"
    override val sectionNotifications = "اعلان‌ها"
    override val sectionSecurity = "امنیت و حریم خصوصی"
    override val sectionBackup = "پشتیبان‌گیری و بازیابی"
    override val sectionStorage = "فضای ذخیره‌سازی و داده‌ها"
    override val sectionHelp = "راهنما و محدودهٔ حفاظت"
    override val themeModeLabel = "حالت تم"
    override val themeSystem = "تابع سیستم"
    override val themeLight = "روشن"
    override val themeDark = "تاریک"
    override val accentColorLabel = "رنگ تأکیدی"
    override val densityLabel = "تراکم چیدمان"
    override val densityComfortable = "راحت"
    override val densityCompact = "فشرده"
    override val reduceMotionLabel = "کاهش حرکت و انیمیشن"
    override val languageLabel = "زبان برنامه"
    override val timeFormatLabel = "قالب ساعت"
    override val timeFormat24h = "۲۴ ساعته"
    override val timeFormat12h = "۱۲ ساعته"
    override val weekStartLabel = "شروع هفته"
    override val weekStartSaturday = "شنبه"
    override val weekStartSunday = "یکشنبه"
    override val weekStartMonday = "دوشنبه"
    override val notificationsStatusAllowed = "مجوز اعلان فعال است"
    override val notificationsStatusDenied = "مجوز اعلان فعال نیست"
    override val hideNotificationContentLabel = "پنهان‌کردن جزئیات کار در اعلان‌ها"
    override val hideInRecentsLabel = "پوشاندن صفحه در برنامه‌های اخیر"
    override val lockMethodLabel = "روش قفل برنامه"
    override val lockNone = "بدون قفل"
    override val lockPin = "پین عددی"
    override val lockPassword = "رمز عبور"
    override val lockPattern = "الگو / قفل گوشی"
    override val lockBiometric = "بیومتریک سیستم"
    override val lockFingerprint = "اثرانگشت"
    override val lockFace = "تشخیص چهره"
    override val lockBiometricUnavailable = "حسگر اثرانگشت یا تشخیص چهره روی این دستگاه پشتیبانی نمی‌شود یا در سیستم فعال نیست."
    override val lockBiometricNotEnrolled = "سخت‌افزار پشتیبانی می‌شود اما هنوز در تنظیمات اندروید ثبت نشده است."
    override val lockFallbackCredentialLabel = "تنظیم رمز جایگزین (در صورت تغییر بیومتریک)"
    override val lockFallbackConfigured = "رمز جایگزین فعال است"
    override val autoLockDelayLabel = "قفل خودکار پس از خروج"
    override val autoLockImmediate = "بلافاصله"
    override val autoLock30s = "۳۰ ثانیه"
    override val autoLock60s = "۱ دقیقه"
    override val autoLock5m = "۵ دقیقه"
    override val lockWarningBeforeSetup = "توجه: رمز، الگو و تنظیمات قفل به‌صورت امن روی همین دستگاه نگه داشته می‌شوند و در فایل بکاپ ذخیره نمی‌شوند. در صورت فراموشی، برای دسترسی باید برنامه را پاک و از بکاپ رمزگذاری‌شده روی نصب تازه بازیابی کنید."
    override val enterCredentialPrompt = "رمز، پین یا الگوی قفل را وارد کنید"
    override val confirmCredentialPrompt = "تکرار رمز یا پین"
    override val wrongCredentialError = "اطلاعات واردشده نادرست است."
    override val tooManyAttemptsLocked = "تلاش‌های ناموفق زیاد بود؛ لطفاً ۳۰ ثانیه صبر کنید."
    override val unlockWithBiometric = "باز کردن با بیومتریک سیستم"
    override val unlockWithFingerprint = "باز کردن با اثرانگشت"
    override val unlockWithFace = "باز کردن با تشخیص چهره"
    override val useFallbackCredential = "ورود با رمز جایگزین"
    override val lastBackupLabel = "آخرین پشتیبان‌گیری"
    override val neverBackedUp = "هنوز پشتیبان گرفته نشده است"
    override val backupReminderLabel = "یادآور دوره‌ای بکاپ"
    override val backupReminderOff = "خاموش"
    override val backupReminderWeekly = "هر ۷ روز"
    override val backupReminderMonthly = "هر ۳۰ روز"
    override val backupOverdueBanner = "زمان پشتیبان‌گیری دوره‌ای فرارسیده است؛ یک نسخهٔ رمزگذاری‌شده ذخیره کنید."
    override val createEncryptedBackup = "ساخت بکاپ رمزگذاری‌شده"
    override val backupSaveToFile = "ذخیره در فایل"
    override val backupShareSystem = "اشتراک‌گذاری سیستم"
    override val backupExportedSuccess = "فایل بکاپ رمزگذاری‌شده با موفقیت آماده شد."
    override val restoreFromBackup = "بازیابی از بکاپ"
    override val backupPasswordLabel = "گذرواژهٔ بکاپ"
    override val backupPasswordHint = "گذرواژه برای رمزگذاری PBKDF2 + AES-GCM"
    override val restorePreviewTitle = "بررسی سلامت و پیش‌نمایش بکاپ"
    override val restorePreviewIntegrityOk = "نسخه، ساختار، کنترل یکپارچگی SHA-256 و تمام پیوست‌ها تأیید شدند."
    override val restorePreviewDetailsFormat = "نسخهٔ قالب: %d • زبان: %s • تم: %s"
    override val restoreReplaceWarning = "با تأیید بازیابی، تمام کارها، اهداف، قواعد تکرار، پیوست‌ها و تنظیمات عمومی فعلی با محتوای این بکاپ جایگزین می‌شوند. پیش از اجرا نقطهٔ بازگشت امن ساخته می‌شود."
    override val restoreSuccessMsg = "بازیابی با موفقیت و به‌صورت کامل انجام شد."
    override val restoreWrongPasswordOrCorrupt = "گذرواژه اشتباه است یا فایل بکاپ معتبر نیست؛ هیچ داده‌ای تغییر نکرد."
    override val storageUsageLabel = "فضای مصرفی پیوست‌ها"
    override val cleanupOrphansAction = "پاک‌سازی فایل‌های بدون مرجع"
    override val loadSampleDataAction = "بارگذاری دادهٔ نمونه برای آشنایی"
    override val clearSampleDataAction = "حذف داده‌های نمونه"
    override val replayOnboardingAction = "نمایش دوبارهٔ راهنمای شروع"
    override val offlinePrivacyHelpText = "همهٔ داده‌ها کاملاً آفلاین در دیتابیس محلی (Room/SQLite) و فایل‌های پیوست در فضای خصوصی برنامه ذخیره می‌شوند. قفل رابط جلوی نمایش صفحه بدون احراز هویت را می‌گیرد و بکاپ با کلید مشتق‌شده از گذرواژه (PBKDF2 + AES-256-GCM) رمزگذاری می‌شود."
    override val onboardingChooseLang = "زبان خود را انتخاب کنید"
    override val onboardingSlide1Title = "کار را در چند ثانیه ثبت کن"
    override val onboardingSlide1Body = "فقط عنوان را بنویس یا تاریخ شمسی، یادآور، چک‌لیست و پیوست اضافه کن."
    override val onboardingSlide2Title = "روزت را در تقویم شمسی ببین"
    override val onboardingSlide2Body = "نمای ماهانه، هفتگی و روزانه با جابه‌جایی سریع تاریخ و تفکیک کارهای تمام‌روز."
    override val onboardingSlide3Title = "پیشرفت هدفت را دنبال کن"
    override val onboardingSlide3Body = "کارهای روزانه را به اهداف و نقاط عطف وصل کن و گزارش واقعی پیشرفتت را ببین."
    override val notifPrivateTitle = "یادآور روزچین"
    override val notifPrivateBody = "یک کار زمان‌بندی‌شده منتظر بررسی شماست."
    override val notifSnooze15 = "تعویق ۱۵ دقیقه"
    override val notifBackupReminderTitle = "یادآور پشتیبان‌گیری روزچین"
    override val notifBackupReminderBody = "زمان تهیهٔ نسخهٔ پشتیبان رمزگذاری‌شده فرا رسیده است."
    override val greetingMorning = "صبح بخیر"
    override val greetingAfternoon = "روز بخیر"
    override val greetingEvening = "عصر بخیر"
    override val totalTasksLabel = "کل کارها"
    override val completeStatusLabel = "تکمیل‌شده"
    override val pendingStatusLabel = "در انتظار"
    override val onGoingSection = "در حال انجام"
    override val seeAll = "مشاهدهٔ همه"
    override val upcomingTabLabel = "پیش‌رو"
    override val focusTimerTitle = "تایمر تمرکز"
    override val focusModeLabel = "تمرکز"
    override val focusShortBreak = "استراحت کوتاه"
    override val focusLongBreak = "استراحت طولانی"
    override val focusStart = "شروع"
    override val focusPause = "توقف موقت"
    override val focusStop = "پایان"
    override val focusingOnLabel = "تمرکز روی:"
    override val focusSelectTaskHint = "انتخاب کار برای تمرکز"
    override val focusSessionCompleted = "یک جلسهٔ تمرکز با موفقیت ثبت شد!"
    override val focusActionLabel = "تمرکز"
    override val analyticsStreakLabel = "رشتهٔ روزانه"
    override val analyticsFocusTotalLabel = "دقیقه تمرکز"
    override val analyticsBestDayLabel = "پربازده‌ترین روز"
    override val analyticsWeeklyRateLabel = "نرخ تکمیل هفته"
    override val analyticsDailyActivityTitle = "عملکرد ۷ روز اخیر"
    override val analyticsDaysSuffix = "روز"
    override val analyticsSessionsLabel = "جلسات تمرکز"
    override val lockDevicePatternUnavailable = "ابتدا در تنظیمات امنیتی گوشی، الگو یا قفل صفحهٔ دستگاه را تنظیم کنید."
    override val lockOpenSystemSecurity = "تنظیمات امنیت گوشی"
    override val unlockWithPhonePattern = "باز کردن با الگوی / قفل گوشی"
    override val backupSavedLocalFallback = "انتخابگر فایل در دسترس نبود؛ نسخهٔ بکاپ با موفقیت آماده شد."
    override val settingsTabGeneral = "ظاهر و زمان"
    override val settingsTabSecurity = "امنیت"
    override val settingsTabBackup = "پشتیبان"
    override val settingsTabTools = "ابزارها"
    override val settingsLockedBadge = "قفل فعال"
    override val settingsUnlockedBadge = "بدون قفل"
    override val profileTitle = "پروفایل کاربری"
    override val editProfile = "ویرایش پروفایل"
    override val profileSetupPrompt = "تکمیل پروفایل کاربری"
    override val profileSubtitleHint = "تصویر و مشخصات خود را مدیریت کنید"
    override val profileNameLabel = "نام و نام خانوادگی"
    override val profileRoleLabel = "عنوان یا تخصص (مثلاً طراح، دانشجو)"
    override val profileEmailLabel = "ایمیل (اختیاری)"
    override val profileBioLabel = "معرفی کوتاه یا شعار شخصی"
    override val profileChangePhoto = "انتخاب تصویر"
    override val profileRemovePhoto = "حذف تصویر"
    override val profileSavedMsg = "پروفایل کاربری با موفقیت ذخیره شد."
    override val profilePhotoErrorMsg = "بارگذاری تصویر انتخاب‌شده انجام نشد."
    override val profileAvatarStyleLabel = "رنگ آواتار پیش‌فرض"
    override val notifMarkDone = "انجام شد"
    override val notifMarkInProgress = "در حال انجام"
    override val reminderSoundLabel = "زنگ و صدای یادآور"
    override val reminderSoundDefault = "صدای پیش‌فرض سیستم"
    override val reminderPickRingtone = "زنگ‌های گوشی"
    override val reminderPickCustomMusic = "انتخاب موزیک"
    override val reminderSoundPreview = "پخش آزمایشی"
    override val reminderSoundStopPreview = "توقف پخش"
    override val reminderSoundSaved = "صدای یادآور ذخیره شد."
    override val reminderSoundError = "بارگذاری فایل صوتی ممکن نشد."
    override val focusCustomPresetAdd = "تمرکز اختصاصی"
    override val focusCustomPresetTitleLabel = "عنوان تمرکز (مثلاً مطالعه عمیق)"
    override val focusDurationMinutesLabel = "مدت زمان (دقیقه)"
    override val focusEditDuration = "تغییر دستی زمان"
    override val focusCustomPresetEdit = "ویرایش تمرکز اختصاصی"
    override val aboutUsTitle = "درباره ما و ارتباط"
    override val aboutVersionLabel = "نسخهٔ برنامه"
    override val aboutDeveloperLabel = "برنامه‌نویس"
    override val aboutDeveloperName = "کامیل میرزائی"
    override val aboutWhatsappLabel = "واتس‌اپ"
    override val aboutTelegramLabel = "تلگرام"
    override val aboutEmailLabel = "ایمیل"
    override val aboutCopiedMsg = "کپی شد"
    override val accountCloudTitle = "حساب کاربری و همگام‌سازی ابری"
    override val accountCloudSubtitle = "ورود با جیمیل یا شماره موبایل، همگام‌سازی و گوگل درایو"
    override val accountSignedOutBadge = "آفلاین"
    override val accountSignedInBadge = "متصل"
    override val authSignInWithGoogle = "ورود / ثبت‌نام با جیمیل"
    override val authPhoneTab = "شماره موبایل (OTP)"
    override val authGoogleTab = "حساب جیمیل"
    override val authPhoneLabel = "شماره موبایل (مثلاً 09123456789 یا +98...)"
    override val authPhoneHint = "+989123456789"
    override val authSendOtp = "ارسال کد یکبار مصرف"
    override val authResendOtp = "ارسال مجدد کد"
    override val authOtpCodeLabel = "کد تایید ۶ رقمی"
    override val authVerifyOtp = "تایید کد و ورود"
    override val authOtpSentMsg = "کد یکبار مصرف ارسال شد."
    override val authInvalidPhoneMsg = "شماره موبایل معتبر وارد کنید (مثلاً +989123456789)."
    override val authInvalidOtpMsg = "کد تایید واردشده نامعتبر است."
    override val authSignedInSuccessMsg = "ورود با موفقیت انجام شد."
    override val authSignOut = "خروج از حساب"
    override val cloudSyncNow = "همگام‌سازی با ابر"
    override val cloudRestoreFromCloud = "بازیابی از ابر"
    override val cloudSyncSuccessFormat = "%d کار و هدف با ابر همگام‌سازی شد."
    override val cloudRestoreSuccessFormat = "%d مورد از ابر دریافت و ذخیره شد."
    override val cloudSyncFailedMsg = "همگام‌سازی ابری ناموفق بود؛ اتصال اینترنت را بررسی کنید."
    override val cloudLastSyncTasksGoalsFormat = "دادهٔ ابری: %d کار • %d هدف"
    override val driveBackupTitle = "پشتیبان ابری در Google Drive (جیمیل)"
    override val driveUploadBackup = "ذخیره بکاپ و تنظیمات در Drive"
    override val driveRestoreBackup = "بازیابی از Google Drive"
    override val driveUploadSuccessMsg = "بکاپ رمزگذاری‌شده و تنظیمات در Google Drive شما ذخیره شد."
    override val driveRestoreNoFileMsg = "هیچ بکاپ روزچین در Google Drive پیدا نشد."
    override val driveActionFailedMsg = "ارتباط با Google Drive انجام نشد."
    override val driveSignInRequiredMsg = "ابتدا با حساب جیمیل خود وارد شوید."
    override val smsIrMissingKeyMsg = "کلید SMS_IR_API_KEY در بخش Secrets تنظیم نشده است."
    override val smsIrOtpExpiredMsg = "اعتبار کد تایید به پایان رسید؛ دوباره درخواست دهید."
    override val smsIrTooManyAttemptsMsg = "تعداد تلاش ناموفق زیاد است؛ کد جدید دریافت کنید."
    override val smsIrTemplateNote = "ارسال پیامک کد فعال‌سازی از طریق سامانه sms.ir (قالب ksmk-otp)"
    override val authConnectGoogleForCloudMsg = "برای همگام‌سازی ابری و Google Drive حساب جیمیل خود را نیز متصل کنید."
    override val aboutHighlightsTitle = "امکانات کلیدی روزچین"
    override val aboutFeatureOffline = "عملکرد ۱۰۰٪ آفلاین و ذخیره خصوصی روی دستگاه"
    override val aboutFeatureEncrypted = "قفل برنامه و بکاپ رمزگذاری‌شده AES-256"
    override val aboutFeatureCalendar = "تقویم شمسی و میلادی + اهداف و تایمر تمرکز"
    override val aboutDeveloperBio = "طراحی و توسعه برای مدیریت ساده، دقیق و بدون حاشیهٔ کارهای روزانه و اهداف بلندمدت."
    override val aboutFullPageAction = "مشاهده صفحه کامل درباره ما"
    override val authMethodDisabledByAdmin = "این روش ورود از طریق پنل مدیریت غیرفعال شده است."
    override val cloudFeatureDisabledByAdmin = "این بخش ابری از طریق پنل مدیریت به‌صورت موقت غیرفعال است."
    override val adminMaintenanceTitle = "وضعیت نگهداری و بروزرسانی"
    override val adminMaintenanceBody = "خدمات ابری به‌صورت موقت در حال بروزرسانی است؛ امکانات آفلاین برنامه بدون وقفه فعال هستند."
    override val adminAnnouncementLabel = "اطلاعیهٔ مدیریت"
    override val dismissLabel = "بستن پیام"
    override val noInternetBannerTitle = "ارتباط با اینترنت برقرار نیست"
    override val noInternetBannerBody = "دستگاه به اینترنت دسترسی ندارد. امکانات آفلاین فعال هستند اما همگام‌سازی ابری، ارسال پیامک و دریافت تنظیمات آنلاین نیازمند اینترنت است."
    override val noInternetActionError = "اتصال به اینترنت برقرار نیست. لطفاً Wi-Fi یا دادهٔ موبایل را بررسی کنید و دوباره تلاش کنید."
    override val internetRestoredMsg = "اتصال اینترنت برقرار شد و تنظیمات آنلاین بروزرسانی گردید."
    override val retryConnectionLabel = "بررسی مجدد"
    override val remoteConfigSyncedOnlineLabel = "تنظیمات پیامک آنلاین دریافت شد"
    override val remoteConfigOfflineCacheLabel = "در انتظار اتصال برای دریافت تنظیمات آنلاین"
    override val refreshRemoteConfigLabel = "بروزرسانی تنظیمات"
}

object EnglishStrings : AppStrings {
    override val appName = "Roozchin"
    override val appTagline = "Tasks, calendar & goals — 100% offline"
    override val navToday = "Today"
    override val navCalendar = "Calendar"
    override val navGoals = "Goals"
    override val navSettings = "Settings"
    override val addTask = "Add Task"
    override val quickAddPlaceholder = "What needs to get done?"
    override val titleRequiredError = "Task title cannot be empty."
    override val save = "Save"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val deleteForever = "Delete forever"
    override val archive = "Archive"
    override val restore = "Restore"
    override val edit = "Edit"
    override val undo = "Undo"
    override val skip = "Skip"
    override val next = "Next"
    override val getStarted = "Get Started"
    override val close = "Close"
    override val confirm = "Confirm"
    override val search = "Search"
    override val clearFilters = "Clear filters"
    override val today = "Today"
    override val tomorrow = "Tomorrow"
    override val noDateInbox = "Inbox (No date)"
    override val allDay = "All day"
    override val pickDate = "Pick date"
    override val pickTime = "Pick time"
    override val clearTime = "Clear time"
    override val moreDetails = "More details"
    override val lessDetails = "Less details"
    override val todayTitle = "Today"
    override val overdueSection = "Overdue"
    override val dueTodaySection = "Due Today"
    override val inboxSection = "Inbox"
    override val completedTodaySection = "Completed Today"
    override val archivedTrashTitle = "Archive & Trash"
    override val emptyTodayTitle = "Your day is clear"
    override val emptyTodayHint = "Tap + to capture a task in seconds."
    override val emptyInboxTitle = "Inbox is empty"
    override val emptyInboxHint = "Tasks without a due date stay organized here."
    override val taskDeletedUndo = "Moved to trash"
    override val taskArchivedUndo = "Task archived"
    override val searchHint = "Search titles & descriptions..."
    override val filterAll = "All"
    override val filterPriority = "Priority"
    override val filterStatus = "Status"
    override val filterGoal = "Goal"
    override val sortLabel = "Sort"
    override val sortDueDate = "Due date"
    override val sortPriority = "Priority"
    override val sortTitle = "Title"
    override val statusActive = "Active"
    override val statusInProgress = "In Progress"
    override val statusCompleted = "Completed"
    override val statusArchived = "Archived"
    override val statusTrashed = "Trash"
    override val priorityLow = "Low"
    override val priorityMedium = "Medium"
    override val priorityHigh = "High"
    override val priorityUrgent = "Urgent"
    override val taskTitleLabel = "Task title"
    override val taskDescLabel = "Description"
    override val priorityLabel = "Priority"
    override val durationLabel = "Estimated duration"
    override val durationMinutesSuffix = "min"
    override val projectLabel = "Project"
    override val tagsLabel = "Tags"
    override val tagsHint = "Comma-separated (e.g. work, study)"
    override val linkedGoalLabel = "Linked goal"
    override val noGoal = "No goal"
    override val checklistLabel = "Checklist"
    override val addChecklistItem = "Add checklist item..."
    override val attachmentsLabel = "Attachments"
    override val addAttachment = "Attach file"
    override val attachmentLimitNote = "Max 25 MB per file. Copied privately into app storage."
    override val attachmentTooLarge = "File exceeds the 25 MB attachment limit."
    override val attachmentInsufficientSpace = "Not enough free storage space to copy this file."
    override val attachmentCopyFailed = "File copy was incomplete and cancelled safely."
    override val attachmentMissingFile = "Attachment file is missing from private storage."
    override val openAttachment = "Open"
    override val shareAttachment = "Share"
    override val previewAttachment = "Preview"
    override val reminderLabel = "Local Reminder"
    override val reminderNone = "No reminder"
    override val reminderAtDueTime = "At due time"
    override val reminder15MinBefore = "15 min before"
    override val reminder1HourBefore = "1 hour before"
    override val reminderPermissionDeniedNote = "Notification permission is not granted; task saves normally without alerts."
    override val recurrenceLabel = "Repeat"
    override val recurrenceNone = "Does not repeat"
    override val recurrenceDaily = "Daily"
    override val recurrenceWeekly = "Weekly"
    override val recurrenceMonthly = "Monthly"
    override val recurrenceMonthlyPolicyTitle = "When the day does not exist in target month:"
    override val recurrencePolicyLastValid = "Last valid day of month"
    override val recurrencePolicySkipMonth = "Skip that month"
    override val recurrencePolicyExplain = "For example, day 31 in a 30-day or 29-day month defaults to the last valid day of that month."
    override val recurrenceEndLabel = "Ends"
    override val recurrenceEndNever = "Never"
    override val recurrenceEndUntil = "On date"
    override val recurrenceEndCount = "After count"
    override val recurringEditPromptTitle = "Edit recurring task"
    override val recurringEditThisOnly = "This occurrence only"
    override val recurringEditThisAndFuture = "This and future occurrences"
    override val reschedule = "Reschedule"
    override val calendarMonth = "Month"
    override val calendarWeek = "Week"
    override val calendarDay = "Day"
    override val thisWeekTitle = "This Week"
    override val addForSelectedDay = "Add task for this day"
    override val noTasksForDay = "No tasks scheduled for this day."
    override val jumpToToday = "Jump to today"
    override val manualDateLabel = "Manual date entry (e.g. 2026-03-21)"
    override val manualDatePlaceholderJalali = "1404/01/15"
    override val manualDatePlaceholderGregorian = "2026-03-21"
    override val dateInvalidFormat = "Invalid date format."
    override val dateInvalidMonth = "Month must be between 1 and 12."
    override val dateInvalidDayPrefix = "Valid day for this month is 1.."
    override val dateOutOfBounds = "Date is outside the allowed range."
    override val dateRangeOrderError = "Start date cannot be after end date."
    override val selectRangeMode = "Select date range"
    override val rangeStartLabel = "Start"
    override val rangeEndLabel = "End"
    override val goalsTitle = "Goals"
    override val addGoal = "New Goal"
    override val goalTitleLabel = "Goal title"
    override val goalDescLabel = "Goal description"
    override val goalCategoryLabel = "Category"
    override val goalProgressModeLabel = "Progress calculation"
    override val progressModeManual = "Manual progress"
    override val progressModeMilestones = "By milestones"
    override val progressModeLinkedTasks = "By linked tasks"
    override val goalNoMembersYet = "No items linked yet; progress percentage is hidden."
    override val goalRecurringNote = "Future occurrences of recurring tasks are excluded from the denominator."
    override val milestonesLabel = "Milestones"
    override val addMilestone = "Add milestone..."
    override val linkedTasksLabel = "Linked tasks"
    override val templatesAndReviewTitle = "Weekly Review & Templates"
    override val weeklyReviewTemplate = "Weekly Review Template"
    override val goalTemplateFitness = "Fitness Habit Template"
    override val goalTemplateLearning = "Skill Learning Template"
    override val localReportsTitle = "Local Progress Report"
    override val reportCompletedLast7Days = "Completed in last 7 days"
    override val reportCompletedThisMonth = "Completed this month"
    override val reportCriteriaNote = "Calculated from real non-trashed task & occurrence completions stored locally."
    override val emptyGoalsTitle = "No goals yet"
    override val emptyGoalsHint = "Connect your daily tasks to long-term goals and milestones."
    override val settingsTitle = "Settings"
    override val settingsSearchHint = "Search settings..."
    override val sectionAppearance = "Appearance"
    override val sectionLanguage = "Language & Time"
    override val sectionCalendar = "Calendar"
    override val sectionNotifications = "Notifications"
    override val sectionSecurity = "Security & Privacy"
    override val sectionBackup = "Backup & Restore"
    override val sectionStorage = "Storage & Data"
    override val sectionHelp = "Guide & Security Scope"
    override val themeModeLabel = "Theme mode"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val accentColorLabel = "Accent color"
    override val densityLabel = "Layout density"
    override val densityComfortable = "Comfortable"
    override val densityCompact = "Compact"
    override val reduceMotionLabel = "Reduce motion"
    override val languageLabel = "App language"
    override val timeFormatLabel = "Time format"
    override val timeFormat24h = "24-hour"
    override val timeFormat12h = "12-hour"
    override val weekStartLabel = "Week starts on"
    override val weekStartSaturday = "Saturday"
    override val weekStartSunday = "Sunday"
    override val weekStartMonday = "Monday"
    override val notificationsStatusAllowed = "Notification permission granted"
    override val notificationsStatusDenied = "Notification permission not granted"
    override val hideNotificationContentLabel = "Hide task details in notifications"
    override val hideInRecentsLabel = "Hide screen in recent apps"
    override val lockMethodLabel = "App lock method"
    override val lockNone = "Unlocked"
    override val lockPin = "PIN"
    override val lockPassword = "Password"
    override val lockPattern = "Phone Pattern / Lock"
    override val lockBiometric = "System Biometrics"
    override val lockFingerprint = "Fingerprint"
    override val lockFace = "Face Recognition"
    override val lockBiometricUnavailable = "Fingerprint or face biometrics are unavailable or not enrolled on this device."
    override val lockBiometricNotEnrolled = "Hardware supported, but not enrolled in Android system settings yet."
    override val lockFallbackCredentialLabel = "Set fallback credential (if biometrics change)"
    override val lockFallbackConfigured = "Fallback credential configured"
    override val autoLockDelayLabel = "Auto-lock after leaving app"
    override val autoLockImmediate = "Immediately"
    override val autoLock30s = "30 seconds"
    override val autoLock60s = "1 minute"
    override val autoLock5m = "5 minutes"
    override val lockWarningBeforeSetup = "Note: Your lock credential stays strictly on this device and is never included in backups. If forgotten, you can reinstall and restore from an encrypted backup."
    override val enterCredentialPrompt = "Enter your PIN, password, or pattern"
    override val confirmCredentialPrompt = "Confirm PIN or password"
    override val wrongCredentialError = "Incorrect credential."
    override val tooManyAttemptsLocked = "Too many failed attempts. Please wait 30 seconds."
    override val unlockWithBiometric = "Unlock with Biometrics"
    override val unlockWithFingerprint = "Unlock with Fingerprint"
    override val unlockWithFace = "Unlock with Face Recognition"
    override val useFallbackCredential = "Use fallback credential"
    override val lastBackupLabel = "Last backup"
    override val neverBackedUp = "No backup created yet"
    override val backupReminderLabel = "Periodic backup reminder"
    override val backupReminderOff = "Off"
    override val backupReminderWeekly = "Every 7 days"
    override val backupReminderMonthly = "Every 30 days"
    override val backupOverdueBanner = "Periodic backup is due; export an encrypted backup to stay protected."
    override val createEncryptedBackup = "Create Encrypted Backup"
    override val backupSaveToFile = "Save via File Picker"
    override val backupShareSystem = "Share via System"
    override val backupExportedSuccess = "Encrypted backup created successfully."
    override val restoreFromBackup = "Restore from Backup"
    override val backupPasswordLabel = "Backup passphrase"
    override val backupPasswordHint = "Enter passphrase for PBKDF2 + AES-GCM encryption"
    override val restorePreviewTitle = "Backup Preview & Integrity Check"
    override val restorePreviewIntegrityOk = "Schema version, structure, SHA-256 checksum, and all attachments verified."
    override val restorePreviewDetailsFormat = "Schema v%d • Language: %s • Theme: %s"
    override val restoreReplaceWarning = "Restoring will replace all current tasks, goals, recurrences, attachments, and general settings. A rollback snapshot is created before applying."
    override val restoreSuccessMsg = "Backup restored cleanly."
    override val restoreWrongPasswordOrCorrupt = "Wrong passphrase or invalid backup file; existing data is untouched."
    override val storageUsageLabel = "Attachment storage used"
    override val cleanupOrphansAction = "Clean up unreferenced files"
    override val loadSampleDataAction = "Load sample dataset"
    override val clearSampleDataAction = "Remove sample data"
    override val replayOnboardingAction = "Replay welcome wizard"
    override val offlinePrivacyHelpText = "All tasks, goals, and copied attachments stay 100% offline inside private app storage. App lock protects UI access, and backups use PBKDF2 + AES-256-GCM authenticated encryption."
    override val onboardingChooseLang = "Choose your language"
    override val onboardingSlide1Title = "Capture tasks in seconds"
    override val onboardingSlide1Body = "Type just a title, or add Jalali/Gregorian dates, checklists, reminders, and files."
    override val onboardingSlide2Title = "See your day on the calendar"
    override val onboardingSlide2Body = "Switch seamlessly between Month, Week, and Day views and reschedule with one tap."
    override val onboardingSlide3Title = "Track real goal progress"
    override val onboardingSlide3Body = "Link daily tasks and milestones to long-term goals with honest local reports."
    override val notifPrivateTitle = "Roozchin Reminder"
    override val notifPrivateBody = "You have a scheduled task waiting."
    override val notifSnooze15 = "Snooze 15m"
    override val notifBackupReminderTitle = "Roozchin Backup Reminder"
    override val notifBackupReminderBody = "Time to create a fresh encrypted backup of your tasks and goals."
    override val greetingMorning = "Good Morning"
    override val greetingAfternoon = "Good Afternoon"
    override val greetingEvening = "Good Evening"
    override val totalTasksLabel = "Total Tasks"
    override val completeStatusLabel = "Complete"
    override val pendingStatusLabel = "Pending"
    override val onGoingSection = "On Going"
    override val seeAll = "See all"
    override val upcomingTabLabel = "Upcoming"
    override val focusTimerTitle = "Focus Timer"
    override val focusModeLabel = "Focus"
    override val focusShortBreak = "Short break"
    override val focusLongBreak = "Long break"
    override val focusStart = "Start"
    override val focusPause = "Pause"
    override val focusStop = "Stop"
    override val focusingOnLabel = "Focusing On:"
    override val focusSelectTaskHint = "Choose a task to focus on"
    override val focusSessionCompleted = "Focus session completed and logged!"
    override val focusActionLabel = "Focus"
    override val analyticsStreakLabel = "Streak"
    override val analyticsFocusTotalLabel = "Focus Time"
    override val analyticsBestDayLabel = "Best Day"
    override val analyticsWeeklyRateLabel = "Weekly Completion"
    override val analyticsDailyActivityTitle = "Last 7 Days Activity"
    override val analyticsDaysSuffix = "Days"
    override val analyticsSessionsLabel = "Focus Sessions"
    override val lockDevicePatternUnavailable = "Set up a screen lock pattern, PIN, or password in your phone's Android Settings first."
    override val lockOpenSystemSecurity = "Open Phone Security"
    override val unlockWithPhonePattern = "Unlock with Phone Pattern / Lock"
    override val backupSavedLocalFallback = "File picker unavailable on this device; encrypted backup saved securely."
    override val settingsTabGeneral = "General"
    override val settingsTabSecurity = "Security"
    override val settingsTabBackup = "Backup"
    override val settingsTabTools = "Tools"
    override val settingsLockedBadge = "Protected"
    override val settingsUnlockedBadge = "Unlocked"
    override val profileTitle = "User Profile"
    override val editProfile = "Edit Profile"
    override val profileSetupPrompt = "Set up your profile"
    override val profileSubtitleHint = "Manage your avatar & personal info"
    override val profileNameLabel = "Full name"
    override val profileRoleLabel = "Title or role (e.g. Designer)"
    override val profileEmailLabel = "Email (optional)"
    override val profileBioLabel = "Bio or personal motto"
    override val profileChangePhoto = "Choose Photo"
    override val profileRemovePhoto = "Remove Photo"
    override val profileSavedMsg = "Profile updated successfully."
    override val profilePhotoErrorMsg = "Could not load the selected image."
    override val profileAvatarStyleLabel = "Default avatar color"
    override val notifMarkDone = "Done"
    override val notifMarkInProgress = "In Progress"
    override val reminderSoundLabel = "Reminder Ringtone & Sound"
    override val reminderSoundDefault = "System Default Sound"
    override val reminderPickRingtone = "Phone Ringtones"
    override val reminderPickCustomMusic = "Custom Music"
    override val reminderSoundPreview = "Preview"
    override val reminderSoundStopPreview = "Stop"
    override val reminderSoundSaved = "Reminder sound updated."
    override val reminderSoundError = "Could not load selected audio."
    override val focusCustomPresetAdd = "Custom Preset"
    override val focusCustomPresetTitleLabel = "Preset title (e.g. Deep Study)"
    override val focusDurationMinutesLabel = "Duration (minutes)"
    override val focusEditDuration = "Set Minutes"
    override val focusCustomPresetEdit = "Edit Custom Preset"
    override val aboutUsTitle = "About & Contact"
    override val aboutVersionLabel = "App Version"
    override val aboutDeveloperLabel = "Developer"
    override val aboutDeveloperName = "Kamil Mirzaei"
    override val aboutWhatsappLabel = "WhatsApp"
    override val aboutTelegramLabel = "Telegram"
    override val aboutEmailLabel = "Email"
    override val aboutCopiedMsg = "Copied"
    override val accountCloudTitle = "Cloud Account & Sync"
    override val accountCloudSubtitle = "Sign in with Gmail or Phone OTP & Google Drive"
    override val accountSignedOutBadge = "Offline"
    override val accountSignedInBadge = "Connected"
    override val authSignInWithGoogle = "Sign in / Register with Gmail"
    override val authPhoneTab = "Phone (OTP)"
    override val authGoogleTab = "Gmail Account"
    override val authPhoneLabel = "Phone number (e.g. +989123456789)"
    override val authPhoneHint = "+989123456789"
    override val authSendOtp = "Send OTP Code"
    override val authResendOtp = "Resend Code"
    override val authOtpCodeLabel = "6-digit verification code"
    override val authVerifyOtp = "Verify & Sign In"
    override val authOtpSentMsg = "Verification code sent."
    override val authInvalidPhoneMsg = "Enter a valid phone number (e.g. +989123456789)."
    override val authInvalidOtpMsg = "Invalid verification code."
    override val authSignedInSuccessMsg = "Signed in successfully."
    override val authSignOut = "Sign Out"
    override val cloudSyncNow = "Sync to Cloud"
    override val cloudRestoreFromCloud = "Restore from Cloud"
    override val cloudSyncSuccessFormat = "Synced %d tasks & goals to cloud."
    override val cloudRestoreSuccessFormat = "Restored %d items from cloud."
    override val cloudSyncFailedMsg = "Cloud sync failed; please check connectivity."
    override val cloudLastSyncTasksGoalsFormat = "Cloud data: %d tasks • %d goals"
    override val driveBackupTitle = "Google Drive Backup (Gmail)"
    override val driveUploadBackup = "Save Backup & Settings to Drive"
    override val driveRestoreBackup = "Restore from Google Drive"
    override val driveUploadSuccessMsg = "Encrypted backup & settings saved to Google Drive."
    override val driveRestoreNoFileMsg = "No Roozchin backup file found in Google Drive."
    override val driveActionFailedMsg = "Google Drive operation failed."
    override val driveSignInRequiredMsg = "Please sign in with your Gmail account first."
    override val smsIrMissingKeyMsg = "SMS_IR_API_KEY is not configured in Secrets."
    override val smsIrOtpExpiredMsg = "Verification code expired; please request a new one."
    override val smsIrTooManyAttemptsMsg = "Too many invalid attempts; request a new code."
    override val smsIrTemplateNote = "OTP SMS powered by sms.ir gateway (template ksmk-otp)"
    override val authConnectGoogleForCloudMsg = "Connect your Gmail account as well to enable Cloud Sync & Google Drive."
    override val aboutHighlightsTitle = "Key Highlights"
    override val aboutFeatureOffline = "100% offline core with private on-device storage"
    override val aboutFeatureEncrypted = "App lock & AES-256 encrypted backups"
    override val aboutFeatureCalendar = "Jalali & Gregorian calendar, Goals & Focus Timer"
    override val aboutDeveloperBio = "Crafted for fast, distraction-free daily task planning and meaningful goal tracking."
    override val aboutFullPageAction = "Open Full About Page"
    override val authMethodDisabledByAdmin = "This sign-in method is disabled in the Admin Panel."
    override val cloudFeatureDisabledByAdmin = "This cloud feature is temporarily disabled by the administrator."
    override val adminMaintenanceTitle = "Maintenance Notice"
    override val adminMaintenanceBody = "Cloud services are under maintenance; offline features continue working normally."
    override val adminAnnouncementLabel = "Admin Notice"
    override val dismissLabel = "Dismiss"
    override val noInternetBannerTitle = "No Internet Connection"
    override val noInternetBannerBody = "This device cannot reach the internet. Offline planning works normally, while cloud sync, SMS OTP, and online config require internet access."
    override val noInternetActionError = "No internet connection available. Please check Wi-Fi or mobile data and try again."
    override val internetRestoredMsg = "Internet connected and online settings refreshed."
    override val retryConnectionLabel = "Retry"
    override val remoteConfigSyncedOnlineLabel = "Online SMS config synced"
    override val remoteConfigOfflineCacheLabel = "Offline or cached SMS settings"
    override val refreshRemoteConfigLabel = "Refresh"
}

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.FA) PersianStrings else EnglishStrings
