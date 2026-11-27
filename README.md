# TaskFlow

A native Android personal task manager built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **Hilt**, **AlarmManager**, and **Jetpack Glance**.

## Features

- **Full Task CRUD & Lifecycle**: Create tasks with title, description, category, due date/time, priority (`Low`/`Medium`/`High`), repeat (`None`/`Daily`/`Weekly`/`Monthly`), and reminder time. Transition tasks through `Pending -> In Progress -> Completed`, reopen completed tasks, view full status-change history, and delete with confirmation + Undo snackbar or swipe-to-delete.
- **Filtering, Search & Sorting**: Filter tabs (`All`, `Pending`, `In Progress`, `Completed`, `Overdue`), live title search, and sorting by due date, priority, or created date.
- **Exact Reminders & Notifications**: `AlarmManager` exact reminders with Android 13+ notification permission and Android 12+ exact-alarm permission handling, notification actions (`Mark Done`, `Snooze 10m`, `Snooze 1h`, `Tomorrow`), and automatic rescheduling after device reboot (`BootReceiver`).
- **Privacy-First Home Screen Widgets (Jetpack Glance)**:
  - Multiple widgets supported, each bound to a specific task or category via `WidgetConfigActivity`.
  - Eye-catching category gradients, large rounded category icons, priority accent bar, and light/dark theme support.
  - **Privacy-safe**: displays only the category icon, generic `"Task"` label, and status color—never task details.
  - Tapping a widget opens `TaskPopupActivity` (bottom-sheet-style dialog) with quick actions (`Start`, `Complete`, `Reopen`, `Edit`, `Delete`, `Snooze`).
  - Optional **PIN & Biometric Lock**: when enabled in Settings, tapping a widget prompts for a 4-digit PIN (salted SHA-256 hash) or biometric authentication before revealing task details.
- **Settings & Backup**: Theme mode (`System`/`Light`/`Dark`), PIN/biometric lock, default reminder offset, and JSON export/import.

## Package Structure

- `com.taskflow.app.data` — Room entities, DAOs, database & migrations (`MIGRATION_1_2`), DataStore settings, repository implementation.
- `com.taskflow.app.domain` — Domain models, repository interface, `PinHasher`, scheduler/widget interfaces.
- `com.taskflow.app.di` — Hilt modules (`DatabaseModule`, `RepositoryModule`).
- `com.taskflow.app.notifications` — `AlarmReminderScheduler`, `NotificationHelper`, `ReminderReceiver`, `ReminderActionReceiver`, `BootReceiver`.
- `com.taskflow.app.widget` — `TaskFlowWidget`, `TaskFlowWidgetReceiver`, `WidgetConfigActivity`, `TaskPopupActivity`, `WidgetBindingStore`, `GlanceWidgetUpdater`.
- `com.taskflow.app.ui` — Material 3 theme, navigation, shared components, and screens (`TaskList`, `TaskDetail`, `TaskEdit`, `Settings`).

## Permissions Used

- `android.permission.POST_NOTIFICATIONS` — Display task reminder notifications (Android 13+).
- `android.permission.SCHEDULE_EXACT_ALARM` — Trigger on-time exact alarm reminders (Android 12+).
- `android.permission.RECEIVE_BOOT_COMPLETED` — Reschedule active reminders after device reboot.
- `android.permission.USE_BIOMETRIC` — Optional biometric unlock for widget popup.

## Setup & Build

1. Open the project in Android Studio (Ladybug or newer) or ensure JDK 17 and Android SDK (API 35) are configured in `local.properties`.
2. Build the debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
4. Run instrumented UI tests (with an emulator or device connected):
   ```bash
   ./gradlew connectedDebugAndroidTest
   ```
