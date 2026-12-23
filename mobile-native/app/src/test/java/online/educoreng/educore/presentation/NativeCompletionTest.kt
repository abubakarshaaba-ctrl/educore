package online.educoreng.educore.presentation

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class NativeCompletionTest {
    @Test fun skillPayloadIsSparseAndSupportsExplicitClear() {
        val payload = skillMutation(2, 3, mapOf((11L to 21L) to 5, (11L to 22L) to null, (12L to 21L) to 3))
        assertEquals(2L, payload.getLong("class_arm_id"))
        assertEquals(3L, payload.getLong("term_id"))
        val students = payload.getJSONArray("ratings")
        assertEquals(2, students.length())
        val first = students.getJSONObject(0).getJSONArray("skills")
        assertEquals(2, first.length())
        assertEquals(5, first.getJSONObject(0).getInt("rating"))
        assertTrue(first.getJSONObject(1).has("rating"))
        assertTrue(first.getJSONObject(1).isNull("rating"))
        assertEquals(1, students.getJSONObject(1).getJSONArray("skills").length())
    }

    @Test(expected = IllegalArgumentException::class)
    fun outOfRangeSkillRejected() { skillMutation(2, 3, mapOf((1L to 2L) to 6)) }

    @Test fun leaveDatesAreStrictAndOrdered() {
        assertTrue(validLeaveDates("2026-12-23", "2026-12-23"))
        assertTrue(validLeaveDates("2028-02-29", "2028-03-01"))
        assertFalse(validLeaveDates("2026-02-29", "2026-03-01"))
        assertFalse(validLeaveDates("2026-12-24", "2026-12-23"))
        assertFalse(validLeaveDates("2026-2-01", "2026-03-01"))
    }

    @Test fun missingTaskCountIsNotZero() {
        assertEquals("—", JSONObject().put("pending_registers", JSONObject.NULL).nativeText("pending_registers"))
        assertEquals("0", JSONObject().put("pending_registers", 0).nativeText("pending_registers"))
    }
}
