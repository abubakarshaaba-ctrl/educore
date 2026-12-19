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
    internal val payslipKeys = setOf("payslip", "payslips")
    internal val staffAttendanceKeys = setOf("staff-attendance.self", "staff-attendance")
    fun tabs(session: SessionSnapshot): List<ShellTab> {
        return buildList {
            add(ShellTab(ShellTabId.HOME, "Home"))
            val primary = modulesFor(ShellTabId.PRIMARY, session)
            if (primary.isNotEmpty()) {
                val label = when {
                    primary.any { it.key in setOf("classes", "students", "parallel-curriculum") } -> "Classes"
                    else -> "Staff ID"
                }
                add(ShellTab(ShellTabId.PRIMARY, label))
            }
            if (modulesFor(ShellTabId.SECONDARY, session).isNotEmpty()) {
                add(ShellTab(ShellTabId.SECONDARY, "Attendance"))
            }
            if (communicationTabs(session).isNotEmpty()) add(ShellTab(ShellTabId.INBOX, "Inbox"))
            if (modulesFor(ShellTabId.MORE, session).any { it.key !in payslipKeys }) add(ShellTab(ShellTabId.MORE, "Profile"))
        }
    }

    fun communicationTabs(session: SessionSnapshot): List<CommunicationTab> {
        val keys = visibleModules(session).map { it.key }.toSet()
        return buildList {
            if (keys.any { it in NativeRoute.NOTIFICATION_MODULES }) add(CommunicationTab.NOTICES)
            if (keys.any { it in NativeRoute.MESSAGE_MODULES }) add(CommunicationTab.MESSAGES)
            if (keys.any { it in NativeRoute.CALENDAR_MODULES }) add(CommunicationTab.EVENTS)
        }
    }

    fun modulesFor(tab: ShellTabId, session: SessionSnapshot): List<ModuleDescriptor> {
        val visible = visibleModules(session)
        return when (tab) {
            ShellTabId.HOME -> emptyList()
            ShellTabId.PRIMARY -> visible.filter { it.key in setOf("classes", "students", "parallel-curriculum", "staff-id", "staff.id") }
            ShellTabId.SECONDARY -> visible.filter { it.key in staffAttendanceKeys }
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
    fun visibleModules(session: SessionSnapshot): List<ModuleDescriptor> {
        if (!allowsNativeSchoolSession(session)) return emptyList()
        val modules = session.modules.filter { module ->
            val key = module.key.lowercase()
            val portal = session.user.portal.lowercase()
            val role = session.user.roleKey.lowercase()
            !isRemovedFromMobile(key) && when {
                portal == "admin" || role in FINANCE_ROLES -> key in PERSONAL_KEYS
                isStaffPortal(session) -> key in PERSONAL_KEYS || key in TEACHING_KEYS
                else -> false
            }
        }

        // Older bootstrap responses omit the built-in staff self-service entitlement.
        val staffSelfService = session.access.allowed && session.school.id != null &&
            isStaffPortal(session)
        return if (staffSelfService && modules.none { it.key in payslipKeys }) {
            modules + ModuleDescriptor("payslips", "My Payslips", "/payslips", "payslips")
        } else modules
    }

    private val PERSONAL_KEYS = setOf("staff-attendance.self", "staff-attendance", "staff-id", "staff.id", "payslips", "payslip", "profile", "settings", "help", "messages", "notifications.view", "announcements", "calendar.view")

    // Reject parent/student/platform sessions before constructing the school shell,
    // including upgraded sessions restored from disk. Admin/finance staff retain
    // their existing personal attendance and self-service policy.
    fun allowsNativeSchoolSession(session: SessionSnapshot): Boolean =
        isStaffPortal(session) && !session.user.roleKey.equals("parent", true) &&
            !session.user.roleKey.equals("student", true)

    fun isStaffPortal(session: SessionSnapshot): Boolean =
        session.user.portal.equals("staff", true) || session.user.portal.equals("admin", true)

    private val TEACHING_KEYS = setOf(
        "classes", "subjects", "curriculum", "attendance", "skills", "scores", "scores.entry",
        "timetable", "parallel-curriculum", "parallel-timetable",
    )

    fun isRemovedFromMobile(moduleKey: String): Boolean {
        val key = moduleKey.lowercase()
        return key.startsWith("parent.") || key in setOf("lesson-planner", "academic-repository", "lesson-plans", "resources") ||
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

    private val FINANCE_ROLES = setOf("accountant", "finance_officer", "bursar")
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

