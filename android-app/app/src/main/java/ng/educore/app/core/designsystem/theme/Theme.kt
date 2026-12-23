package ng.educore.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = MidnightNavy,
    onPrimary = PureWhite,
    primaryContainer = SoftBlue,
    onPrimaryContainer = MidnightNavy,
    secondary = ChampagneGold,
    onSecondary = MidnightNavy,
    secondaryContainer = SoftBlue,
    onSecondaryContainer = MidnightNavy,
    tertiary = Emerald,
    onTertiary = PureWhite,
    background = CloudWhite,
    onBackground = Charcoal,
    surface = PureWhite,
    onSurface = Charcoal,
    surfaceVariant = SoftBlue,
    onSurfaceVariant = SlateDark,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = CloudWhite,
    surfaceContainer = PureWhite,
    surfaceContainerHigh = SoftBlue,
    surfaceContainerHighest = HairlineLight,
    outline = HairlineLight,
    error = SoftRed,
    onError = PureWhite,
)

private val DarkColors = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = MidnightNavy,
    primaryContainer = NightSurfaceAlt,
    onPrimaryContainer = NightText,
    secondary = ChampagneGold,
    onSecondary = MidnightNavy,
    secondaryContainer = NightSurfaceAlt,
    onSecondaryContainer = ChampagneGold,
    tertiary = EmeraldDark,
    onTertiary = MidnightNavy,
    background = NightCanvas,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = NightSurfaceAlt,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainerLowest = NightCanvas,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightSurfaceAlt,
    surfaceContainerHighest = NightBorder,
    outline = NightBorder,
    error = SoftRedDark,
    onError = NightCanvas,
)

val EduCoreShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun EduCoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = EduCoreTypography,
        shapes = EduCoreShapes,
        content = content,
    )
}
