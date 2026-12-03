package online.educoreng.educore.presentation

import online.educoreng.educore.core.model.ModuleDescriptor
import online.educoreng.educore.core.model.SessionSnapshot

enum class ShellTabId(val route: String) {
    HOME("home"),
    PRIMARY("primary"),
    SECONDARY("secondary"),
    INBOX("inbox"),
    MORE("more"),
}

data class ShellTab(
    val id: ShellTabId,
    val label: String,
)

enum class ModuleGroup(val label: String) {
    ACADEMICS("Academics"),
    SCHEDULE("Schedule"),
    OPERATIONS("Operations"),
    COMMUNICATION("Communication"),
    ACCOUNT("Account"),
}

object ShellNavigationPolicy {
    fun tabs(session: SessionSnapshot): List<ShellTab> {
        val parent = session.user.portal.equals("parent", true)
        val modules = visibleModules(session)
        val teaching = modules.any { it.key in setOf("classes", "scores.entry", "scores", "parallel-curriculum") }
        return listOf(
            ShellTab(ShellTabId.HOME, "Home"),
            ShellTab(ShellTabId.PRIMARY, if (parent) "Children" else if (teaching) "Classes" else "Staff ID"),
            ShellTab(ShellTabId.SECONDARY, "Attendance"),
            ShellTab(ShellTabId.INBOX, "Inbox"),
            ShellTab(ShellTabId.MORE, "Profile"),
        )
    }

    fun modulesFor(tab: ShellTabId, session: SessionSnapshot): List<ModuleDescriptor> {
        val visible = visibleModules(session)
        val parent = session.user.portal.equals("parent", true)
        return when (tab) {
            ShellTabId.HOME -> emptyList()
            ShellTabId.PRIMARY -> visible.filter { if (parent) it.key.startsWith("parent.") && groupFor(it) == ModuleGroup.ACADEMICS else it.key in setOf("classes", "students", "parallel-curriculum", "staff-id", "staff.id") }
            ShellTabId.SECONDARY -> visible.filter { it.key in setOf("staff-attendance.self", "staff-attendance", "parent.attendance") }
            ShellTabId.INBOX -> visible.filter { groupFor(it) == ModuleGroup.COMMUNICATION }
            ShellTabId.MORE -> visible.filter { groupFor(it) == ModuleGroup.ACCOUNT }
        }
    }

    fun groupedModules(session: SessionSnapshot): Map<ModuleGroup, List<ModuleDescriptor>> =
        ModuleGroup.entries.mapNotNull { group ->
            val modules = visibleModules(session).filter { groupFor(it) == group }
            if (modules.isEmpty()) null else group to modules
        }.toMap()

    /**
     * Native-app visibility is intentionally stricter than the web permission
     * catalogue. This protects upgraded/offline sessions that may still contain
     * stale module descriptors from older bootstrap responses.
     */
    fun visibleModules(session: SessionSnapshot): List<ModuleDescriptor> =
        session.modules.filter { module ->
            val key = module.key.lowercase()
            val portal = session.user.portal.lowercase()
            val role = session.user.roleKey.lowercase()
            !isRemovedFromMobile(key) && when {
                portal == "student" || portal == "platform" -> false
                portal == "parent" -> key.startsWith("parent.") || key in setOf("profile", "settings", "help", "announcements")
                portal == "admin" || role in FINANCE_ROLES -> key in PERSONAL_KEYS
                else -> key !in FINANCE_KEYS
            }
        }

    private val PERSONAL_KEYS = setOf("staff-attendance.self", "staff-attendance", "staff-id", "staff.id", "payslips", "payslip", "profile", "settings", "help", "messages", "notifications.view", "announcements", "calendar.view")

    fun isRemovedFromMobile(moduleKey: String): Boolean {
        val key = moduleKey.lowercase()
        return key in setOf("lesson-planner", "academic-repository", "lesson-plans", "resources") ||
            key == "cbt" ||
            key == "cbt-exams" ||
            key == "examinations" ||
            key == "student.exams" ||
            key == "reports" ||
            key == "report-cards" ||
            key == "results"
    }

    fun groupFor(module: ModuleDescriptor): ModuleGroup {
        val key = module.key.lowercase()
        return when {
            COMMUNICATION_KEYS.any(key::contains) -> ModuleGroup.COMMUNICATION
            SCHEDULE_KEYS.any(key::contains) -> ModuleGroup.SCHEDULE
            ACCOUNT_KEYS.any(key::contains) -> ModuleGroup.ACCOUNT
            ACADEMIC_KEYS.any(key::contains) -> ModuleGroup.ACADEMICS
            else -> ModuleGroup.OPERATIONS
        }
    }

    private fun isTeachingRole(role: String): Boolean =
        role.contains("teacher") || role in TEACHING_ROLES

    private val FINANCE_ROLES = setOf("accountant", "finance_officer", "bursar")
    private val TEACHING_ROLES = setOf("hod", "head_of_department", "director_of_studies")
    private val FINANCE_KEYS = setOf("fees", "expenses", "payroll", "analytics", "exports")
    private val ACADEMIC_KEYS = listOf(
        "student",
        "class",
        "subject",
        "curriculum",
        "attendance",
        "score",
        "result",
        "lesson",
        "repository",
        "exam",
    )
    private val SCHEDULE_KEYS = listOf("timetable", "exam-dut", "schedule")
    private val COMMUNICATION_KEYS = listOf(
        "message",
        "notice",
        "notification",
        "announcement",
        "calendar",
        "event",
        "support",
        "broadcast",
    )
    private val ACCOUNT_KEYS = listOf("profile", "setting", "help", "payslip", "staff-id", "staff.id")
}
