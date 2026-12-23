package online.educoreng.educore.presentation

import org.junit.Assert.*
import org.junit.Test

class AttendanceAdminUiTest {
    @Test fun greetingUsesFirstNameWithoutChangingFullName() {
        assertEquals("Good evening, Haruna", firstNameGreeting("Good evening", "Haruna Abubakar"))
        assertEquals("Good morning, Haruna", firstNameGreeting("Good morning", "  Haruna\t Abubakar "))
        assertEquals("Welcome, Amina", firstNameGreeting("Welcome", "Amina"))
        assertEquals("Welcome back", firstNameGreeting("Welcome", " ", "Welcome back"))
    }

    @Test fun attendanceValidationRequiresConsistentClockTimes() {
        assertTrue(validManualTimes("present", "08:00", "15:30"))
        assertTrue(validManualTimes("late", "08:15", ""))
        assertTrue(validManualTimes("absent", "", ""))
        assertFalse(validManualTimes("absent", "08:00", ""))
        assertFalse(validManualTimes("present", "", "15:00"))
        assertFalse(validManualTimes("present", "08:00", "07:59"))
        assertFalse(validManualTimes("early", "24:00", ""))
        assertFalse(validManualTimes("present", "08:60", ""))
    }
}
