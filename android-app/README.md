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
3. For signed Play Store releases, upload your Android keystore in Codemagic under **Team settings → Code signing identities** with reference name **`educore_keystore`**, then run **`educore-alpha37-release`** to build `app-release.apk` and `app-release.aab`.
4. To point the APK at a different backend URL, override the `EDUCORE_API_BASE_URL` environment variable in Codemagic.

## Building an APK Locally
1. Open `/android-app` in **Android Studio Ladybug** or newer.
2. Sync Gradle (JDK 17, Android SDK 35).
3. Update `API_BASE_URL` in `app/build.gradle.kts` to your deployed HTTPS backend URL (defaults to `http://10.0.2.2:3000/` for the Android Emulator).
4. Run **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Demo Accounts
| Role | Email | Password |
| :--- | :--- | :--- |
| Teacher (Staff) | `teacher@greenfieldacademy.ng` | `Teacher@2025!` |
| School Admin | `admin@greenfieldacademy.ng` | `Admin@2025!` |
| Parent | `parent@greenfieldacademy.ng` | `Parent@2025!` |
| Referral Agent | `agent@educore.ng` | `Agent@2025!` |
| Super Admin | `super@educore.ng` | `Super@2025!` |
