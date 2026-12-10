# روزچین | Roozchin

**Roozchin** is a 100% offline-first native Android productivity app combining fast daily task capture, a real Persian (Jalali) & Gregorian calendar, and honest long-term goal tracking.

> **Environment Note:** Because this workspace is an Android Gradle (Kotlin + Jetpack Compose) build environment, Roozchin is implemented natively in **Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Navigation Compose** so it builds and runs directly on Android.

## Key Capabilities

- **Bilingual & Bidirectional (`fa-IR` RTL / `en-US` LTR):** Instant in-app language switching between Persian (Vazirmatn font, Persian numerals, Jalali calendar) and English (Inter font, Latin numerals, Gregorian calendar) without altering stored dates.
- **Timezone-Independent Date & Recurrence Engine:** All-day due dates are stored as civil `epochDay` values; timed tasks preserve local timezone IDs; Jalali monthly recurrences support `LAST_VALID_DAY` (default) and `SKIP_MONTH` rules, with idempotent per-occurrence completion tracking.
- **Today, Calendar, Goals & Settings:**
  - **Today:** Overdue, Due Today, Inbox, global search with Persian `ی/ي` & `ک/ك` normalization, priority/status/goal filters, sort options, archive/trash with undo.
  - **Calendar:** Month, Week, and Day views, This Week strip, direct day task creation, and calendar rescheduling.
  - **Goals & Reports:** Manual, Milestone-based, and Linked-Task progress modes (never showing misleading percentages when empty), Weekly Review & Goal templates, and local 7-day / monthly reports.
- **Attachments, Reminders, App Lock & Encrypted Backup:**
  - Zero-permission System File Picker (`OpenDocument`), private file copy with 25 MB cap, preview/open/share via `FileProvider`, and safe orphan cleanup.
  - Contextual `POST_NOTIFICATIONS` permission on first reminder opt-in, snooze action, privacy generic mode, and reboot/timezone rescheduling.
  - App Lock via PBKDF2WithHmacSHA256 + AndroidKeyStore AES-GCM (PIN, Password, 3x3 Pattern, or System Biometrics), 5-attempt 30s lockout, and `FLAG_SECURE` recents protection.
  - Portable PBKDF2 + AES-256-GCM encrypted backups with SHA-256 integrity manifest, restore preview, and automatic rollback on failure or wrong passphrase.

## Tech Stack & Dependencies

- **Compile / Target / Min SDK:** `36` / `36` / `24`
- **Core:** Kotlin `2.4.21`, Jetpack Compose BOM `2024.09.00`, Material 3, Navigation Compose `2.8.9`, Room `2.7.0` (KSP), DataStore Preferences `1.1.7`, Biometric `1.1.0`, Kotlinx Serialization JSON `1.7.3`.

## Commands

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:bundleRelease
```

## Security Scope & OS Limitations

- **App Lock vs. Storage:** App Lock gates UI and notification deep-links inside the app (`onStart`/`onStop` + cold launch). Lock credentials are stored only in `AndroidKeyStore`-encrypted device metadata and are intentionally omitted from backups.
- **Notifications:** Exact alarm delivery on Android depends on system Doze/battery policies; `BootAndTimezoneReceiver` reschedules active reminders after reboot or timezone changes.
- **iOS:** This repository targets native Android; an iOS port requires Xcode on macOS or a separate cross-platform module.
