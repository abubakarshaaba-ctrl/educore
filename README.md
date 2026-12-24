# EduCoreNG Android

Native Android application for **EduCoreNG** built with **Kotlin** and **Jetpack Compose (Material 3)**.

## Key Features
- **Multi-Role School & Platform Portal**: Tailored dashboards and workflows for School Administrators, Staff & Form/Subject Teachers, Parents, Partner Agents, and Platform Superadmins.
- **Academic & School Operations**: Student attendance marking, scorebook & term assessment entry, weekly/daily timetable & calendar events, classes & student rosters, and school admissions.
- **Fees & Subscription Billing**: Invoice tracking, parent fee payment checkout (Paystack, Monnify, Flutterwave), and school subscription plan management.
- **Staff Clock-In & Security**: QR code scanner (CameraX + ML Kit), biometric session lock (`BiometricPrompt`), and dark/light theme support.
- **Messaging & Notifications**: Direct messaging, school announcements, agent-superadmin real-time chat with attachment support, and push notification channels.
- **Public Utilities**: Live school fee pricing estimator, prospective student admissions form, school search directory, and support contact page.

## Configuration
- **Live API**: Connects directly to `https://educoreng.online/` (`EduCoreApi`).
- **Push Notifications (FCM)**: To enable Firebase Cloud Messaging alerts on-device, add a Firebase `google-services.json` matching your `applicationId` and configure the Google Services Gradle plugin.
