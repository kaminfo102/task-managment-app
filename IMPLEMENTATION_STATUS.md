# Roozchin Implementation Status

## Platform
- Native Android (Kotlin + Jetpack Compose + Material 3 + Room + DataStore + Navigation Compose)

## Completed Stages
1. **Stage 1 (Foundation, Theme, Jalali Core & Basic Tasks):**
   - Bundled `Vazirmatn` & `Inter` fonts (`res/font/`), custom adaptive launcher icon, Indigo/Teal/Amber Material 3 theme, light/dark/system, accent palettes, density, reduce-motion.
   - Exact Jalali <-> Gregorian <-> `CivilDate` conversion, Persian/Latin digit formatting, manual date validation, Persian search normalization.
   - Room database (`tasks`, `goals`, `milestones`, `task_checklist_items`, `task_occurrence_completions`, `recurrence_exceptions`, `attachments`) and DataStore preferences.
2. **Stage 2 (Calendar Views, Goals, Recurrence, Attachments & Reminders):**
   - Month, Week, and Day calendar views with This Week strip and direct day scheduling/rescheduling.
   - Daily, Weekly, and Jalali-aware Monthly recurrence (`LAST_VALID_DAY` / `SKIP_MONTH`), plus "this occurrence only" vs "this and future" edits.
   - Goals with Milestones, Linked Tasks, Weekly Review & templates, and honest local reports.
   - Private attachment copy (25 MB guard), preview/open/share via `FileProvider`, and local reminders with snooze & reboot/timezone rescheduling.
3. **Stage 3 (App Lock, Portable Encrypted Backup & Onboarding):**
   - Lock method selection for Password, 3x3 drag-and-tap Pattern, PIN, Fingerprint, and Face Recognition (`BiometricPrompt` + hardware/enrollment checks), with configurable fallback credential, auto-lock delay, `FLAG_SECURE` recents protection, `AndroidKeyStore` + PBKDF2 hashing, and 30s rate-limit lockout.
   - Portable PBKDF2 + AES-256-GCM encrypted backup export (via File Picker or System Share Sheet) and restore with versioned manifest, SHA-256 payload & attachment integrity verification in temp storage, "replaces current data" preview confirmation, strict exclusion of device lock/biometric secrets, periodic backup reminders (banner + scheduled notification), and atomic rollback on failure or interruption.
   - Bilingual 3-slide onboarding wizard with generated illustrations and replay support in searchable Settings.
4. **Stage 4 (Verification & Documentation):**
   - JVM unit tests (`JalaliAndRecurrenceUnitTest`, `RoozchinCoreJvmTest`, and `BackupRestoreAndSecurityJvmTest` covering fresh-install restore, multi-attachment integrity, lock isolation, corrupt/wrong-password rejection, and rollback recovery) + `README.md`.
