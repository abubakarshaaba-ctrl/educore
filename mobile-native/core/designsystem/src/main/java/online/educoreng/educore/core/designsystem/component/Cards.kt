package online.educoreng.educore.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import online.educoreng.educore.core.designsystem.theme.EduCoreElevation
import online.educoreng.educore.core.designsystem.theme.EduCoreSizes
import online.educoreng.educore.core.designsystem.theme.EduCoreSpacing

enum class EduCoreTone {
    Neutral,
    Brand,
    Accent,
    Success,
    Warning,
    Danger,
    Info,
    Purple,
}

internal fun EduCoreTone.foreground(): Color = when (this) {
    EduCoreTone.Neutral -> EduCoreColors.Slate700
    EduCoreTone.Brand -> EduCoreColors.Navy900
    EduCoreTone.Accent -> EduCoreColors.Warning700
    EduCoreTone.Success -> EduCoreColors.Success700
    EduCoreTone.Warning -> EduCoreColors.Warning700
    EduCoreTone.Danger -> EduCoreColors.Danger700
    EduCoreTone.Info -> EduCoreColors.Info700
    EduCoreTone.Purple -> EduCoreColors.Purple700
}

internal fun EduCoreTone.container(): Color = when (this) {
    EduCoreTone.Neutral -> EduCoreColors.Surface100
    EduCoreTone.Brand -> EduCoreColors.Info100
    EduCoreTone.Accent -> EduCoreColors.Gold100
    EduCoreTone.Success -> EduCoreColors.Success100
    EduCoreTone.Warning -> EduCoreColors.Warning100
    EduCoreTone.Danger -> EduCoreColors.Danger100
    EduCoreTone.Info -> EduCoreColors.Info100
    EduCoreTone.Purple -> EduCoreColors.Purple100
}

@Composable
fun EduCoreDashboardCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(EduCoreElevation.Resting, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(EduCoreSpacing.Lg)) { content() }
    }
}

@Composable
fun EduCoreMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    supportingText: String? = null,
    tone: EduCoreTone = EduCoreTone.Brand,
) {
    EduCoreDashboardCard(modifier.heightIn(min = EduCoreSizes.MetricCardHeight)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = tone.container(),
                    contentColor = tone.foreground(),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.padding(EduCoreSpacing.Xs).size(EduCoreSizes.Icon),
                    )
                }
                Spacer(Modifier.size(EduCoreSpacing.Md))
            }
            Column {
                Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                supportingText?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun EduCoreStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    tone: EduCoreTone = EduCoreTone.Neutral,
) {
    EduCoreDashboardCard(modifier) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelLarge)
        supportingText?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EduCoreModuleCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    badge: String? = null,
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = EduCoreSizes.ModuleCardHeight),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(EduCoreElevation.Resting, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = EduCoreElevation.Resting),
    ) {
        Column(
            modifier = Modifier.padding(EduCoreSpacing.Md),
            verticalArrangement = Arrangement.spacedBy(EduCoreSpacing.Sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = EduCoreColors.Info100,
                    contentColor = EduCoreColors.Navy900,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.padding(EduCoreSpacing.Xs).size(EduCoreSizes.Icon),
                    )
                }
                badge?.let { EduCoreStatusBadge(it, EduCoreTone.Accent) }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun EduCoreQuickAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = EduCoreColors.Gold50),
        border = BorderStroke(EduCoreElevation.Resting, EduCoreColors.Gold200),
    ) {
        Row(
            modifier = Modifier.heightIn(min = EduCoreSizes.TouchTarget).padding(EduCoreSpacing.Md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EduCoreSpacing.Sm),
        ) {
            Icon(icon, contentDescription = null, tint = EduCoreColors.Navy900)
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun EduCoreCardActions(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EduCoreSpacing.Sm, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
