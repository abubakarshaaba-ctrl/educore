package online.educoreng.educore.notification

import org.junit.Assert.*
import org.junit.Test

class SchoolPushTest {
    @Test fun parent_destinations_require_positive_child_ids() {
        for (type in listOf("parent_results", "parent_fees")) {
            fun parse(id: String) = NotificationDeepLinkParser.parse(mapOf("destination_type" to type, "destination_id" to id))
            assertEquals("17", parse("17")?.id)
            assertNull(parse("0"))
            assertNull(parse("-1"))
            assertNull(parse(""))
        }
    }

    @Test fun delayed_delivery_cannot_cross_school_or_login() {
        assertTrue(SchoolPush.matches("21:35", "21:35"))
        assertFalse(SchoolPush.matches("21:35", "22:35"))
        assertFalse(SchoolPush.matches("21:35", "21:36"))
        assertFalse(SchoolPush.matches(null, "21:35"))
        assertFalse(SchoolPush.matches(null, null))
        assertFalse(SchoolPush.matches("0:1", "0:1"))
        assertNotEquals(SchoolPush.tag("21:35", "123"), SchoolPush.tag("21:36", "123"))
    }

    @Test fun attendance_keeps_the_child_identifier() {
        val target = NotificationDeepLinkParser.parse(mapOf("destination_type" to "attendance", "destination_id" to "56"))
        assertEquals("attendance", target?.type)
        assertEquals("56", target?.id)
    }
}
