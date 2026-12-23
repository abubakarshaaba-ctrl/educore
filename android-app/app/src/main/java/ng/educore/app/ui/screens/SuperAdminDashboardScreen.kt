package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald

@Composable
fun SuperAdminDashboardScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Platform Overview", style = MaterialTheme.typography.titleLarge)
            Text(
                "EduCoreNG Multi-Tenant Operations",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HeroSummaryCard(
            periodLabel = "Revenue & subscriptions",
            badgeLabel = "3 schools",
            leftLabel = "Collected",
            leftValue = "₦940,000",
            rightLabel = "Collection rate",
            rightValue = "70.1%",
            footerText = "Website conversion: +18% QoQ",
        )

        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Conversion funnel", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Website visitors", style = MaterialTheme.typography.bodySmall)
                        Text("1,240", style = MaterialTheme.typography.labelMedium)
                    }
                    LinearProgressIndicator(progress = { 1f }, color = Emerald, modifier = Modifier.fillMaxWidth().height(7.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Demos booked", style = MaterialTheme.typography.bodySmall)
                        Text("186", style = MaterialTheme.typography.labelMedium)
                    }
                    LinearProgressIndicator(progress = { 0.62f }, color = ChampagneGold, modifier = Modifier.fillMaxWidth().height(7.dp))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Registered schools")
            EduCoreCard {
                HairlineListRow("Greenfield Academy", "greenfield.educore.ng · Cap 500", trailingText = "Active", trailingColor = Emerald)
                HairlineListRow("VI Model College", "vimodel.educore.ng · Cap 850", trailingText = "Active", trailingColor = Emerald)
                HairlineListRow("Crescent Heights", "crescentheights.educore.ng · Cap 50", trailingText = "Active", trailingColor = Emerald, showDivider = false)
            }
        }
    }
}
