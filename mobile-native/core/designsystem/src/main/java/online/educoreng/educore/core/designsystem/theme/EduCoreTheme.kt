package online.educoreng.educore.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val EduCoreColorScheme = lightColorScheme(
    primary = EduCoreColors.Navy900,
    onPrimary = EduCoreColors.White,
    primaryContainer = EduCoreColors.Info100,
    onPrimaryContainer = EduCoreColors.Navy900,
    secondary = EduCoreColors.Gold600,
    onSecondary = EduCoreColors.Ink900,
    secondaryContainer = EduCoreColors.Gold100,
    onSecondaryContainer = EduCoreColors.Warning700,
    background = EduCoreColors.Page50,
    onBackground = EduCoreColors.Ink900,
    surface = EduCoreColors.White,
    onSurface = EduCoreColors.Ink900,
    surfaceVariant = EduCoreColors.Surface100,
    surfaceContainerLow = Color(0xFFF7F9FD),
    surfaceContainer = Color(0xFFF0F4FA),
    surfaceContainerHigh = Color(0xFFE9EFF8),
    onSurfaceVariant = EduCoreColors.Slate600,
    outline = EduCoreColors.Line300,
    outlineVariant = EduCoreColors.Line200,
    error = EduCoreColors.Danger600,
    onError = Color.White,
    errorContainer = EduCoreColors.Danger100,
    onErrorContainer = EduCoreColors.Danger700,
)

private val EduCoreDarkScheme = darkColorScheme(
    primary = Color(0xFFD4A017), onPrimary = Color(0xFF0B1F3A),
    primaryContainer = Color(0xFF243A54), onPrimaryContainer = Color(0xFFF1F5F9),
    secondary = Color(0xFFD4A017), onSecondary = Color(0xFF0B1F3A),
    background = Color(0xFF081525), onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF12243A), onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF20354D), onSurfaceVariant = Color(0xFFCBD5E1),
    secondaryContainer = Color(0xFF493A16), onSecondaryContainer = Color(0xFFFFE3A1),
    surfaceContainerLow = Color(0xFF101F32),
    surfaceContainer = Color(0xFF172941),
    surfaceContainerHigh = Color(0xFF20344E),
    outline = Color(0xFF64748B), outlineVariant = Color(0xFF334155),
    error = Color(0xFFFCA5A5),
)

// Shared across every portal. Keep text in sp so Android font scaling is respected.
private fun typeStyle(size: Int, height: Int, weight: FontWeight = FontWeight.Medium) = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontSize = size.sp,
    lineHeight = height.sp,
    fontWeight = weight,
)

internal val EduCoreTypography = Typography(
    displayLarge = typeStyle(24, 32),
    displayMedium = typeStyle(23, 30),
    displaySmall = typeStyle(22, 30),
    headlineLarge = typeStyle(22, 30),
    headlineMedium = typeStyle(20, 28),
    headlineSmall = typeStyle(18, 26),
    titleLarge = typeStyle(17, 24),
    titleMedium = typeStyle(16, 22),
    titleSmall = typeStyle(14, 20),
    bodyLarge = typeStyle(16, 24, FontWeight.Normal),
    bodyMedium = typeStyle(14, 20, FontWeight.Normal),
    bodySmall = typeStyle(13, 18, FontWeight.Normal),
    labelLarge = typeStyle(14, 20),
    labelMedium = typeStyle(12, 16),
    labelSmall = typeStyle(11, 16),
)

private val EduCoreShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
)

@Composable
fun EduCoreTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) EduCoreDarkScheme else EduCoreColorScheme,
        typography = EduCoreTypography,
        shapes = EduCoreShapes,
        content = content,
    )
}
