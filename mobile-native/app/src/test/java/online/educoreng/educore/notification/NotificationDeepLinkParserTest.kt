package online.educoreng.educore.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationDeepLinkParserTest {
    @Test
    fun `accepts only allow listed destinations with valid identifiers`() {
        val message = NotificationDeepLinkParser.parse(
            mapOf("destination_type" to "message_thread", "destination_id" to "42"),
        )

        assertEquals("message_thread", message?.type)
        assertEquals("42", message?.id)
        assertNull(NotificationDeepLinkParser.parse(mapOf("destination_type" to "message_thread", "destination_id" to "invalid")))
        assertNull(NotificationDeepLinkParser.parse(mapOf("destination_type" to "https://unsafe.example", "destination_id" to "1")))
    }

    @Test
    fun `announcement is valid without an identifier`() {
        val target = NotificationDeepLinkParser.parse(mapOf("destination_type" to "announcement"))

        assertEquals("announcement", target?.type)
        assertNull(target?.id)
    }
    @Test
    fun `routes agent alerts and rejects external or malformed paths`() {
        val group = NotificationDeepLinkParser.parse(mapOf("type" to "agent_chat", "path" to "/agent/portal/chat/group"))
        assertEquals("agent_group", group?.type)
        val privateTarget = NotificationDeepLinkParser.parse(mapOf("type" to "agent_chat", "path" to "/super/agents/chat/private/15"))
        assertEquals("admin_agent_private", privateTarget?.type)
        assertEquals("15", privateTarget?.id)
        val query = NotificationDeepLinkParser.parse(mapOf("type" to "agent_chat", "path" to "/super/agents/chat/private?agent=17"))
        assertEquals("17", query?.id)
        val announcement = NotificationDeepLinkParser.parse(mapOf("type" to "agent_activity", "path" to "/agent/portal/messages"))
        assertEquals("agent_announcements", announcement?.type)
        assertNull(NotificationDeepLinkParser.parse(mapOf("type" to "agent_chat", "path" to "https://external.example/agent/portal/chat/group")))
        assertNull(NotificationDeepLinkParser.parse(mapOf("type" to "agent_chat", "path" to "/super/agents/chat/private/invalid")))
    }

    @Test
    fun `handles exam supervision and version gated update destinations`() {
        assertEquals("exam_supervision", NotificationDeepLinkParser.parse(mapOf("destination_type" to "exam_supervision", "destination_id" to "8"))?.type)
        assertEquals("50", NotificationDeepLinkParser.parse(mapOf("type" to "app_update", "version_code" to "50"))?.id)
        assertNull(NotificationDeepLinkParser.parse(mapOf("type" to "app_update", "version_code" to "bad")))
    }
}

