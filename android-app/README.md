# EduCoreNG Native Android App (Alpha37 · Jetpack Compose)

A clean, from-scratch native Android project built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Navigation Compose**, and **Retrofit** — designed to match the EduCoreNG Alpha37 web app and live `/api/*` contract.

> **Note:** This cloud preview environment runs Node.js only and does not include the Android SDK, JDK, or Gradle, so the APK cannot be compiled here. Open this folder directly in Android Studio (or build in GitHub Actions / Codemagic) to compile the APK.

## Included Architecture
- **Design System (`core/designsystem/theme/`)**:
  - `Color.kt`: Midnight Navy (`#102A4C`), Champagne Gold (`#D6A32E`), Cloud White (`#F6F8FC`), Pure White (`#FFFFFF`), Emerald (`#16A37A`), Soft Blue (`#EAF1FF`), Slate Grey (`#64748B`), Charcoal (`#1E293B`), Soft Red (`#DC5252`) + paired Dark Mode.
  - `Type.kt`: Alpha37 scale (`18sp` page title, `16sp` section heading, `14sp` card/body/button, `13sp` supporting, `12sp` label/nav, `20sp` financial figures — Regular 400 / Medium 500 only).
  - `Theme.kt`: Complete `EduCoreTheme` supporting light & dark schemes.
- **Shared Components (`core/designsystem/components/EduCoreComponents.kt`)**:
  - `HeroSummaryCard`, `QuickActionTile`, `HairlineListRow`, `SectionHeader`, `StatusLabel`.
- **Network & Models (`core/network/EduCoreApi.kt`, `core/model/Models.kt`)**:
  - Retrofit endpoints aligned with the EduCoreNG server (`/api/auth/login`, `/api/dashboard`, `/api/students`, `/api/attendance`, `/api/scores`, `/api/fees`, `/api/announcements`, `/api/agent/summary`).
- **Role-Based Shell (`ui/navigation/EduCoreAppShell.kt`)**:
  - `ModalNavigationDrawer` + 5-destination `NavigationBar` adapting automatically to Staff, Parent, Agent, and Super Admin.
- **Screens (`ui/screens/`)**:
  - `LoginScreen.kt`, `StaffDashboardScreen.kt`, `ParentDashboardScreen.kt`, `AgentDashboardScreen.kt`, `SuperAdminDashboardScreen.kt`, `MessagingScreen.kt`, `ProfileSettingsScreen.kt`.

## Building an APK with Codemagic
A ready-to-use `codemagic.yaml` is included at the repository root:
1. Push this project to GitHub (`main`, `master`, `mobile-build`, or `release/android-v3-codemagic`).
2. In Codemagic, select the repository and run **`educore-alpha37-debug`** (no signing setup needed — produces an installable `app-debug.apk`).
3. For signed release builds, **`educore-alpha37-release`** is already wired to your existing Codemagic keystore reference **`educore-fresh`** to build `app-release.apk` and `app-release.aab`.
4. To point the APK at a different backend URL, override the `EDUCORE_API_BASE_URL` environment variable in Codemagic.

## Building an APK Locally
1. Open `/android-app` in **Android Studio Ladybug** or newer.
2. Sync Gradle (JDK 17, Android SDK 35).
3. Update `API_BASE_URL` in `app/build.gradle.kts` to your deployed HTTPS backend URL (defaults to `http://10.0.2.2:3000/` for the Android Emulator).
4. Run **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Live API Integration
All Android screens connect directly to the EduCoreNG web REST API using `Authorization: Bearer <token>` authentication stored securely in app preferences:
- Auth: `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/logout`
- Operations: `GET /api/dashboard`, `GET /api/meta`, `GET /api/pricing`
- Academics: `GET/POST /api/students`, `GET/POST /api/attendance`, `GET/POST /api/scores`, `GET /api/timetable`
- Finance & Admissions: `GET /api/fees`, `POST /api/fees/:id/pay`, `GET /api/admissions`, `POST /api/admissions/:id/status`
- Communications & Partners: `GET/POST /api/announcements`, `GET /api/agent/summary`
- Notifications & Partner Chat: `GET /api/notifications`, `POST /api/notifications/:id/read`, `POST /api/notifications/read-all`, `POST/DELETE /api/notifications/token`, `GET/POST /api/chat/threads`, `GET/POST /api/chat/threads/:id/messages`, `GET /api/chat/stream`

## Push Notifications (Local + FCM)
The Android app includes 7 notification channels (`notices`, `attendance`, `scores`, `fees`, `admissions`, `agent_activity`, `agent_chat`), an unread badge on the top-bar bell, a dedicated Notifications Center with deep-linking, real-time Partner Support Chat over Server-Sent Events (`api/chat/stream`), per-channel toggles in **Profile & settings**, and Android 13+ runtime permission prompting.
- **Works out of the box:** Local alerts fire on school updates and incoming partner chat messages, and Codemagic builds cleanly without any Firebase config file.
- **Enable background FCM pushes:** `google-services.json` (`educore-35d95` / `online.educoreng.educore.v3`) is included in `android-app/app/`. Gradle automatically activates `com.google.gms.google-services`, `EduCoreFirebaseMessagingService`, and FCM token registration to `/api/notifications/token`.

