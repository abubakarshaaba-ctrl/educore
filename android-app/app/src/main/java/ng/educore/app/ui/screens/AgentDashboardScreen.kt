package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald

@Composable
fun AgentDashboardScreen() {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val referralUrl = "https://educore.ng/apply?ref=EDU-TB42"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Good morning, Tunde", style = MaterialTheme.typography.titleLarge)
            Text(
                "Partner Referral Agent · EDU-TB42",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HeroSummaryCard(
            periodLabel = "Partner wallet",
            badgeLabel = "14 active schools",
            leftLabel = "Available",
            leftValue = "₦148,500",
            rightLabel = "Pending",
            rightValue = "₦42,000",
            footerText = "Conversion rate: 68%",
            actionLabel = if (copied) "Copied" else "Copy link",
            onActionClick = {
                clipboard.setText(AnnotatedString(referralUrl))
                copied = true
            },
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Recent transactions")
            EduCoreCard {
                HairlineListRow("Victoria Island Model College", "TXN-901 · 10 Oct", trailingText = "₦38,500", trailingColor = Emerald)
                HairlineListRow("Greenfield Academy", "TXN-902 · 04 Oct", trailingText = "₦24,000", trailingColor = Emerald)
                HairlineListRow("Crescent Heights School", "TXN-903 · 01 Oct", trailingText = "₦18,000", trailingColor = ChampagneGold, showDivider = false)
            }
        }
    }
}
