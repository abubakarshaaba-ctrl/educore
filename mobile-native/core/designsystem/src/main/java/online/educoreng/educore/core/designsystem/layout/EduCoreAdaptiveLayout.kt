package online.educoreng.educore.core.designsystem.layout

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class EduCoreWindowWidth {
    Compact,
    Medium,
    Expanded,
}

@Composable
fun EduCoreAdaptiveLayout(
    modifier: Modifier = Modifier,
    content: @Composable (EduCoreWindowWidth) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val widthClass = when {
            maxWidth < 600.dp -> EduCoreWindowWidth.Compact
            maxWidth < 840.dp -> EduCoreWindowWidth.Medium
            else -> EduCoreWindowWidth.Expanded
        }
        content(widthClass)
    }
}

fun eduCoreHorizontalPadding(widthDp: Int): Dp = when {
    widthDp < 360 -> 8.dp
    widthDp < 600 -> 12.dp
    widthDp < 840 -> 16.dp
    else -> 20.dp
}

@Composable
fun eduCoreScreenPadding(): Dp = eduCoreHorizontalPadding(LocalConfiguration.current.screenWidthDp)

// Reserve more room for side-by-side content when the system text size grows.
fun eduCoreScaledLayoutWidth(base: Dp, fontScale: Float): Dp =
    base * fontScale.coerceAtLeast(1f)

// Keep the surrounding screen visible; provide more room for enlarged text.
fun eduCoreDrawerWidth(widthDp: Int, fontScale: Float): Dp =
    if (fontScale >= 1.3f) (widthDp * .82f).coerceAtMost(320f).dp
    else (widthDp * .75f).coerceAtMost(288f).dp
