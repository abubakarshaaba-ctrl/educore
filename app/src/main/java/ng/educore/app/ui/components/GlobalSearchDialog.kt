package ng.educore.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ng.educore.app.core.designsystem.components.StatusChipBadge
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.SoftRed
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira
import ng.educore.app.ui.portalRole

private data class GlobalSearchHit(
    val key: String,
    val category: String,
    val title: String,
    val subtitle: String,
    val badge: String?,
    val badgeColor: Color,
    val icon: ImageVector,
    val targetTab: String,
    val noticeId: Int? = null,
    val messageId: Int? = null,
)

@Composable
fun GlobalSearchDialog(
    state: AppUiState,
    onNavigateTab: (String) -> Unit,
    onOpenNotice: (Int) -> Unit = { onNavigateTab("notices") },
    onOpenMessage: (Int) -> Unit = { onNavigateTab("inbox") },
    onDismiss: () -> Unit,
) {
    val portalRole = state.user?.portalRole().orEmpty()
    val isSuperAdmin = portalRole == "super_admin"
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("all") }

    val categories = remember(isSuperAdmin) {
        buildList {
            add("all" to "All")
            if (isSuperAdmin) {
                add("schools" to "Schools")
            } else {
                add("students" to "Students")
                add("staff" to "Staff")
                add("fees" to "Invoices")
                add("admissions" to "Admissions")
                add("notices" to "Notices")
                add("messages" to "Messages")
            }
        }
    }

    val hits = remember(
        query,
        category,
        state.students,
        state.staffDirectory,
        state.fees,
        state.admissions,
        state.announcements,
        state.messages,
        state.tenants,
        isSuperAdmin,
    ) {
        val q = query.trim().lowercase()
        val list = mutableListOf<GlobalSearchHit>()

        if (isSuperAdmin && (category == "all" || category == "schools")) {
            state.tenants.forEach { t ->
                val matches = q.isEmpty() ||
                    t.name.lowercase().contains(q) ||
                    t.subdomain.lowercase().contains(q) ||
                    t.status.lowercase().contains(q)
                if (matches) {
                    list.add(
                        GlobalSearchHit(
                            key = "tenant_${t.id}",
                            category = "School",
                            title = t.name,
                            subtitle = "${t.subdomain}.educoreng.online · ${t.students_capacity} seats",
                            badge = t.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                            badgeColor = if (t.status.equals("active", true)) Emerald else ChampagneGold,
                            icon = Icons.Outlined.Business,
                            targetTab = "schools",
                        )
                    )
                }
            }
        }

        if (!isSuperAdmin && (category == "all" || category == "students")) {
            state.students.forEach { s ->
                val full = "${s.first_name} ${s.last_name}".trim()
                val matches = q.isEmpty() ||
                    full.lowercase().contains(q) ||
                    s.admission_no.lowercase().contains(q) ||
                    s.class_name.lowercase().contains(q) ||
                    s.guardian.lowercase().contains(q)
                if (matches) {
                    list.add(
                        GlobalSearchHit(
                            key = "stu_${s.id}",
                            category = "Student",
                            title = full.ifBlank { "Student #${s.id}" },
                            subtitle = listOfNotNull(
                                s.admission_no.takeIf { it.isNotBlank() },
                                s.class_name.takeIf { it.isNotBlank() },
                                s.guardian.takeIf { it.isNotBlank() }?.let { "Guardian: $it" },
                            ).joinToString(" · "),
                            badge = s.class_name.takeIf { it.isNotBlank() },
                            badgeColor = MidnightNavy,
                            icon = Icons.Outlined.Face,
                            targetTab = "classes",
                        )
                    )
                }
            }
        }

        if (!isSuperAdmin && (category == "all" || category == "staff")) {
            state.staffDirectory.forEach { st ->
                val matches = q.isEmpty() ||
                    st.name.lowercase().contains(q) ||
                    st.staffId.lowercase().contains(q) ||
                    st.role.lowercase().contains(q) ||
                    st.department.lowercase().contains(q)
                if (matches) {
                    list.add(
                        GlobalSearchHit(
                            key = "stf_${st.id}",
                            category = "Staff",
                            title = st.name,
                            subtitle = listOfNotNull(
                                st.staffId.takeIf { it.isNotBlank() },
                                st.role.takeIf { it.isNotBlank() },
                                st.department.takeIf { it.isNotBlank() },
                            ).joinToString(" · "),
                            badge = st.status.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                            badgeColor = Emerald,
                            icon = Icons.Outlined.Badge,
                            targetTab = if (portalRole == "admin") "staff" else "staff_attendance",
                        )
                    )
                }
            }
        }

        if (!isSuperAdmin && (category == "all" || category == "fees")) {
            state.fees.forEach { inv ->
                val matches = q.isEmpty() ||
                    inv.student_name.lowercase().contains(q) ||
                    inv.ref.lowercase().contains(q) ||
                    inv.class_name.lowercase().contains(q)
                if (matches) {
                    list.add(
                        GlobalSearchHit(
                            key = "inv_${inv.id}",
                            category = "Invoice",
                            title = "${inv.student_name} · ${inv.ref}",
                            subtitle = listOfNotNull(
                                inv.class_name.takeIf { it.isNotBlank() },
                                if (inv.outstanding > 0) "${formatNaira(inv.outstanding)} due" else "Paid in full",
                            ).joinToString(" · "),
                            badge = if (inv.outstanding > 0) formatNaira(inv.outstanding) else "Paid",
                            badgeColor = if (inv.outstanding > 0) SoftRed else Emerald,
                            icon = Icons.Outlined.AccountBalanceWallet,
                            targetTab = "payments",
                        )
                    )
                }
            }
        }

        if (!isSuperAdmin && (category == "all" || category == "admissions")) {
            state.admissions.forEach { adm ->
                val matches = q.isEmpty() ||
                    adm.applicant_name.lowercase().contains(q) ||
                    adm.ref.lowercase().contains(q) ||
                    adm.target_class.lowercase().contains(q) ||
                    adm.guardian_name.lowercase().contains(q)
                if (matches) {
                    list.add(
                        GlobalSearchHit(
                            key = "adm_${adm.id}",
                            category = "Admission",
                            title = adm.applicant_name,
                            subtitle = "${adm.ref} · ${adm.target_class}",
                            badge = adm.status.replaceFirstChar { it.uppercase() },
                            badgeColor = ChampagneGold,
                            icon = Icons.Outlined.TaskAlt,
                            targetTab = "schools",
                        )
                    )
                }
            }
        }

        if (!isSuperAdmin && (category == "all" || category == "notices")) {
            state.announcements.forEach { notice ->
                val matches = q.isEmpty() ||
                    notice.title.lowercase().contains(q) ||
                    notice.body.lowercase().contains(q) ||
                    notice.audience.lowercase().contains(q)
                if (matches) {
                    list.add(
                        GlobalSearchHit(
                            key = "notice_${notice.id}",
                            category = "Notice",
                            title = notice.title,
                            subtitle = "${notice.audience} · ${notice.author}",
                            badge = if (!notice.isRead) "New" else "Notice",
                            badgeColor = if (!notice.isRead) ChampagneGold else MidnightNavy,
                            icon = Icons.Outlined.Campaign,
                            targetTab = "notices",
                            noticeId = notice.id,
                        )
                    )
                }
            }
        }

        if (!isSuperAdmin && (category == "all" || category == "messages")) {
            state.messages.filterNot { m ->
                val subj = m.subject.lowercase()
                val ctx = m.context.lowercase()
                subj == "staff room" || subj.contains("staff group chat") || subj.contains("staff room") || ctx.contains("staff room")
            }.forEach { msg ->
                val matches = q.isEmpty() ||
                    msg.subject.lowercase().contains(q) ||
                    msg.body.lowercase().contains(q) ||
                    msg.senderName.lowercase().contains(q)
                if (matches) {
                    list.add(
                        GlobalSearchHit(
                            key = "msg_${msg.id}",
                            category = "Message",
                            title = msg.subject,
                            subtitle = msg.senderName,
                            badge = if (!msg.isRead) "New" else msg.status.ifBlank { "Read" },
                            badgeColor = if (!msg.isRead) ChampagneGold else Emerald,
                            icon = Icons.Outlined.MailOutline,
                            targetTab = "inbox",
                            messageId = msg.id,
                        )
                    )
                }
            }
        }

        list.take(60)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Global Search", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (isSuperAdmin) "Jump directly to any school" else "Search students, staff, invoices, or admissions",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("global_search_close_button")) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close global search")
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            if (isSuperAdmin) "Type school name or slug..." else "Search name, admission no, invoice ref...",
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text(label) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }

                if (hits.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (query.isBlank()) "No records available in this category yet."
                            else "No matches for \"$query\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(hits, key = { it.key }) { hit ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clickable {
                                        when {
                                            hit.noticeId != null -> onOpenNotice(hit.noticeId)
                                            hit.messageId != null -> onOpenMessage(hit.messageId)
                                            else -> onNavigateTab(hit.targetTab)
                                        }
                                        onDismiss()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    hit.icon,
                                    contentDescription = hit.category,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        hit.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (hit.subtitle.isNotBlank()) {
                                        Text(
                                            hit.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(4.dp))
                                hit.badge?.let { badge ->
                                    StatusChipBadge(text = badge, color = hit.badgeColor)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
    }
}
