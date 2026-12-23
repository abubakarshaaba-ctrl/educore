# EduCoreNG Alpha37 — Jetpack Compose Implementation Pack (`mobile-build` branch)

This workspace only contains the migrated Node.js web application (`master` branch). The native Android Kotlin/Jetpack Compose source (`core/designsystem`) lives on the separate `mobile-build` branch referenced in `docs/UI_UX_AUDIT_2026-09-15.md`.

Use the drop-in Material 3 tokens below to apply the approved **Alpha37** redesign across every Android account portal without altering existing APIs, permissions, auth, or notification infrastructure.

## 1. `core/designsystem/theme/Color.kt`

```kotlin
package ng.educore.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// Primary brand
val MidnightNavy = Color(0xFF102A4C)
val MidnightNavyDark = Color(0xFF132C4E)
val ChampagneGold = Color(0xFFD6A32E)
val ChampagneGoldSoft = Color(0xFFFBF4E3)

// Neutrals (Light)
val CloudWhite = Color(0xFFF6F8FC)
val PureWhite = Color(0xFFFFFFFF)
val BorderLight = Color(0xFFE2E8F0)
val Charcoal = Color(0xFF1E293B)
val SlateGrey = Color(0xFF64748B)
val SoftBlue = Color(0xFFEAF1FF)

// Neutrals (Dark)
val DarkCanvas = Color(0xFF0A1526)
val DarkSurface = Color(0xFF112036)
val DarkBorder = Color(0xFF1F3554)
val DarkTextPrimary = Color(0xFFF1F5F9)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkSoftBlue = Color(0xFF183052)

// Semantic
val Emerald = Color(0xFF16A37A)
val EmeraldDark = Color(0xFF22C394)
val SoftRed = Color(0xFFDC5252)
val SoftRedDark = Color(0xFFF06D6D)
```

## 2. `core/designsystem/theme/Type.kt`

```kotlin
package ng.educore.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Bundle Inter Regular (400) & Medium (500) under res/font/
val InterFontFamily = FontFamily.Default // Replace with FontFamily(Font(R.font.inter_regular, W400), Font(R.font.inter_medium, W500))

val EduCoreAlpha37Typography = Typography(
    headlineSmall = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp), // Page title
    titleMedium   = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp), // Section heading
    titleSmall    = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp), // Card heading
    bodyMedium    = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp), // Body text
    bodySmall     = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp), // Supporting text
    labelMedium   = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp), // Labels & bottom nav
    labelLarge    = TextStyle(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp), // Buttons
)

// Use fontFeatureSettings = "tnum" on all financial figures (20.sp, FontWeight.Medium)
val FinancialFigureStyle = TextStyle(
    fontFamily = InterFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 20.sp,
    lineHeight = 26.sp,
    fontFeatureSettings = "tnum",
)
```

## 3. `core/designsystem/theme/Theme.kt` & Dimensions

- Page horizontal margin: `16.dp`
- Card corner radius: `16.dp` (`12.dp` for controls/buttons)
- Border stroke: `1.dp` (`BorderLight` / `DarkBorder`)
- Spacing scale: `8.dp` base (`8.dp`, `12.dp`, `16.dp`, `24.dp`)
- Minimum touch target: `48.dp`

## 4. Bottom Navigation Bar (max 5 destinations)

| Role | Destinations |
| --- | --- |
| Staff | Home · Classes · Attend · Inbox · Me |
| Parent | Home · Children · Payments · Inbox · Profile |
| Agent | Home · Referrals · Earnings · Messages · Profile |
| Super Admin | Overview · Schools · Analytics · Messages · More |

## 5. Screen Rollout Checklist (`mobile-build`)

1. Apply `EduCoreAlpha37Theme` (Light + Dark `colorScheme`) in `MainActivity`.
2. Update `LoginScreen` to Cloud White canvas, 48.dp outlined inputs, and Midnight Navy primary CTA.
3. Update `StaffDashboard` with the Termly Navy summary card, Clock-in/Clock-out card, Soft Blue 4-up quick actions, schedule rows, and Digital ID bottom sheet.
4. Update `ParentDashboard` with the child photograph carousel, `FinancialFigureStyle` fee summary, radial attendance ring, and academic rows.
5. Update `AgentDashboard` with fintech earnings card, referral chart, copy/share link box, and transaction list (preserving existing agent notification logic).
6. Update `SuperAdminDashboard` with 2×2 KPI strip, revenue chart, website conversion funnel, and schools list.
7. Update `MessagingScreen`, `ProfileSettingsScreen`, and `ModalNavigationDrawer` to share the hairline list rows and Soft Blue active indicators.
