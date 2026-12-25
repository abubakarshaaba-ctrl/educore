package ng.educore.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EduCoreLightScheme = lightColorScheme(
    primary = MidnightNavy,
    onPrimary = PureWhite,
    primaryContainer = SoftBlue,
    onPrimaryContainer = MidnightNavy,
    secondary = ChampagneGold,
    onSecondary = MidnightNavy,
    secondaryContainer = ChampagneGold.copy(alpha = 0.16f),
    onSecondaryContainer = MidnightNavy,
    tertiary = Emerald,
    onTertiary = PureWhite,
    background = LightCanvas,
    onBackground = Charcoal,
    surface = LightSurface,
    onSurface = Charcoal,
    surfaceVariant = SoftBlue,
    onSurfaceVariant = SlateGrey,
    outline = LightOutline,
    error = SoftRed,
    onError = PureWhite,
)

private val EduCoreDarkScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = MidnightNavy,
    primaryContainer = MidnightNavyElevated,
    onPrimaryContainer = PureWhite,
    secondary = ChampagneGold,
    onSecondary = MidnightNavy,
    secondaryContainer = ChampagneGold.copy(alpha = 0.2f),
    onSecondaryContainer = PureWhite,
    tertiary = Emerald,
    onTertiary = PureWhite,
    background = NightCanvas,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = MidnightNavyElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = SoftRed,
    onError = PureWhite,
)

private val EduCoreShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun EduCoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) EduCoreDarkScheme else EduCoreLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = EduCoreTypography,
        shapes = EduCoreShapes,
        content = content,
    )
}
