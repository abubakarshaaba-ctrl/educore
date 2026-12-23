package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.Emerald

private data class ChildSummary(
    val name: String,
    val className: String,
    val attendance: Int,
    val outstanding: String,
)

@Composable
fun ParentDashboardScreen(
    onOpenInbox: () -> Unit,
) {
    val children = remember {
        listOf(
            ChildSummary("Aisha Danjuma", "JSS 1 A", 96, "₦0"),
            ChildSummary("Yusuf Danjuma", "JSS 2 A", 91, "₦55,000"),
        )
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    val active = children[selectedIdx]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Good morning, Zainab", style = MaterialTheme.typography.titleLarge)
            Text(
                "Greenfield Academy · Parent Portal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            children.forEachIndexed { idx, child ->
                val isSelected = idx == selectedIdx
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f).clickable { selectedIdx = idx },
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(child.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            child.className,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        HeroSummaryCard(
            periodLabel = "Fee summary · ${active.name}",
            badgeLabel = if (active.outstanding == "₦0") "Cleared" else "Balance due",
            leftLabel = "Outstanding",
            leftValue = active.outstanding,
            rightLabel = "Attendance",
            rightValue = "${active.attendance}%",
            footerText = "First Term 2026/2027",
            actionLabel = if (active.outstanding == "₦0") "History" else "Pay now",
            onActionClick = {},
        )

        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Attendance progress", style = MaterialTheme.typography.titleSmall)
                    Text("${active.attendance}%", style = MaterialTheme.typography.titleSmall, color = Emerald)
                }
                LinearProgressIndicator(
                    progress = { active.attendance / 100f },
                    color = Emerald,
                    modifier = Modifier.fillMaxWidth().height(7.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Latest performance", actionLabel = "Messages", onActionClick = onOpenInbox)
            EduCoreCard {
                HairlineListRow("Mathematics", "CA 32 · Exam 54", trailingText = "86 · A1", trailingColor = Emerald)
                HairlineListRow("English Language", "CA 29 · Exam 49", trailingText = "78 · A1", trailingColor = Emerald)
                HairlineListRow("Basic Science", "CA 32 · Exam 52", trailingText = "84 · A1", trailingColor = Emerald, showDivider = false)
            }
        }
    }
}
