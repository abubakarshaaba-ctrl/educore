package online.educoreng.educore.notification

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import online.educoreng.educore.core.model.DeepLinkTarget

object NotificationDeepLinkParser {
    private val allowedTypes = setOf("announcement", "message_thread", "calendar_event", "exam_supervision",
        "attendance", "parent_results", "parent_fees", "app_update", "agent_private", "agent_group", "agent_announcements", "agent_earnings",
        "admin_agent_private", "admin_agent_group")
    private val adminPrivate = Regex("^/super/agents/chat/private(?:/([1-9][0-9]*))?(?:\\?agent=([1-9][0-9]*))?$")

    fun parse(values: Map<String, String>): DeepLinkTarget? {
        val agentPath = values["path"]?.trim()
        if (values["type"] in setOf("agent_chat", "agent_activity")) {
            when (agentPath) {
                "/agent/portal/chat/group" -> return DeepLinkTarget("agent_group", null)
                "/agent/portal/chat/private" -> return DeepLinkTarget("agent_private", null)
                "/agent/portal/messages" -> return DeepLinkTarget("agent_announcements", null)
                "/agent/portal/earnings" -> return DeepLinkTarget("agent_earnings", null)
                "/super/agents/chat/group" -> return DeepLinkTarget("admin_agent_group", null)
            }
            val match = agentPath?.let(adminPrivate::matchEntire)
            val id = match?.groupValues?.drop(1)?.firstOrNull { it.toLongOrNull()?.let { number -> number > 0 } == true }
            return id?.let { DeepLinkTarget("admin_agent_private", it) }
        }
        val type = (values["destination_type"] ?: values["type"]?.takeIf { it == "app_update" })
            ?.trim()?.lowercase()?.takeIf(allowedTypes::contains) ?: return null
        val id = (values["destination_id"] ?: if (type == "app_update") values["version_code"] else null)
            ?.trim()?.takeIf { value -> value.toLongOrNull()?.let { it > 0 } == true }
        if (type in setOf("message_thread", "admin_agent_private", "app_update", "parent_results", "parent_fees") && id == null) return null
        return DeepLinkTarget(type, id)
    }

    fun parse(intent: Intent?): DeepLinkTarget? = intent?.let {
        parse(mapOf("destination_type" to it.getStringExtra("destination_type").orEmpty(),
            "destination_id" to it.getStringExtra("destination_id").orEmpty()))
    }
}

object NotificationDeepLinkStore {
    private val _pending = MutableStateFlow<DeepLinkTarget?>(null)
    val pending = _pending.asStateFlow()
    fun publish(target: DeepLinkTarget?) { if (target != null) _pending.value = target }
    fun consume() { _pending.value = null }
}

object NotificationTokenStore {
    private val _latest = MutableStateFlow<String?>(null)
    val latest = _latest.asStateFlow()
    fun publish(token: String) { _latest.value = token }
}

// A push is a hint to refresh authenticated data, not permission to navigate
// or to mark a conversation as read. The counter also detects a burst of pushes.
object ChatRefreshSignal {
    private val _revision = MutableStateFlow(0L)
    val revision = _revision.asStateFlow()
    fun publish() { _revision.update { it + 1L } }
}
