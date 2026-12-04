package online.educoreng.educore.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import online.educoreng.educore.core.designsystem.layout.eduCoreScaledLayoutWidth
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import online.educoreng.educore.core.designsystem.theme.EduCoreSizes
import online.educoreng.educore.core.designsystem.theme.EduCoreSpacing

@Composable
fun EduCorePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: (@Composable RowScope.() -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.defaultMinSize(minHeight = EduCoreSizes.TouchTarget),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = EduCoreColors.Gold400,
            contentColor = EduCoreColors.Navy900,
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                strokeWidth = 2.dp,
                modifier = Modifier.defaultMinSize(minWidth = 18.dp, minHeight = 18.dp),
            )
        } else {
            leadingIcon?.invoke(this)
            Text(text)
        }
    }
}

@Composable
fun EduCoreSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable RowScope.() -> Unit)? = null,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = EduCoreSizes.TouchTarget),
        shape = MaterialTheme.shapes.small,
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(EduCoreSpacing.Sm))
        }
        Text(text)
    }
}

@Composable
fun EduCoreDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = EduCoreSizes.TouchTarget),
        colors = ButtonDefaults.buttonColors(
            containerColor = EduCoreColors.Danger600,
            contentColor = Color.White,
        ),
    ) {
        Text(text)
    }
}

@Composable
fun EduCoreTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = EduCoreSizes.TouchTarget),
    ) {
        Text(text)
    }
}

fun Modifier.eduCoreFullWidth(): Modifier = fillMaxWidth()

@Composable
fun EduCoreResponsiveButtonPair(
    primaryText: String,
    onPrimary: () -> Unit,
    secondaryText: String,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    secondaryEnabled: Boolean = true,
    primaryLoading: Boolean = false,
) {
    val sideBySideWidth = eduCoreScaledLayoutWidth(380.dp, LocalDensity.current.fontScale)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth < sideBySideWidth) {
            Column(verticalArrangement = Arrangement.spacedBy(EduCoreSpacing.Sm)) {
                EduCorePrimaryButton(primaryText, onPrimary, Modifier.fillMaxWidth(), primaryEnabled, primaryLoading)
                EduCoreSecondaryButton(secondaryText, onSecondary, Modifier.fillMaxWidth(), secondaryEnabled)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(EduCoreSpacing.Md)) {
                EduCoreSecondaryButton(secondaryText, onSecondary, Modifier.weight(1f), secondaryEnabled)
                EduCorePrimaryButton(primaryText, onPrimary, Modifier.weight(1f), primaryEnabled, primaryLoading)
            }
        }
    }
}
