package online.educoreng.educore.presentation

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import online.educoreng.educore.core.designsystem.component.EduCorePrimaryButton
import online.educoreng.educore.core.designsystem.component.EduCoreSecondaryButton
import online.educoreng.educore.core.designsystem.component.EduCoreTextButton

internal enum class PortalPage(val label: String, val path: String) {
    Dashboard("Agent dashboard", "/agent/portal/dashboard"),
    Schools("My schools", "/agent/portal/schools"),
    Earnings("Earnings and payouts", "/agent/portal/earnings"),
    Announcements("Announcements", "/agent/portal/messages"),
    PrivateChat("Private chat", "/agent/portal/chat/private"),
    GroupChat("Group chat", "/agent/portal/chat/group"),
    Profile("Profile and bank details", "/agent/portal/profile"),
    Register("Register as an agent", "/agent/register"),
    Manage("Superadmin agent management", "/super/agents"),
    Parent("Parent sign-in", "/parent/dashboard"),
}

internal fun openPortal(context: Context, page: PortalPage) {
    val uri = Uri.parse("https://educoreng.online" + page.path)
    try {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .setShareState(CustomTabsIntent.SHARE_STATE_OFF)
            .build()
            .launchUrl(context, uri)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Install or enable a browser to open the portal.", Toast.LENGTH_LONG).show()
    }
}

@Composable
internal fun AgentWorkspaceLinks() {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    Text("Agent portal", style = MaterialTheme.typography.headlineMedium)
    EduCorePrimaryButton("Open agent dashboard", { openPortal(context, PortalPage.Dashboard) }, Modifier.fillMaxWidth())
    androidx.compose.foundation.layout.Box {
        EduCoreSecondaryButton("Open a workspace", { expanded = true }, Modifier.fillMaxWidth())
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(PortalPage.Schools, PortalPage.Earnings, PortalPage.Announcements,
                PortalPage.PrivateChat, PortalPage.GroupChat, PortalPage.Profile).forEach { page ->
                DropdownMenuItem(text = { Text(page.label) }, onClick = {
                    expanded = false
                    openPortal(context, page)
                })
            }
        }
    }
    EduCoreTextButton(PortalPage.Register.label, { openPortal(context, PortalPage.Register) })
    EduCoreTextButton(PortalPage.Manage.label, { openPortal(context, PortalPage.Manage) })
}
