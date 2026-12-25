package ng.educore.app.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ng.educore.app.MainActivity
import ng.educore.app.R
import java.util.concurrent.atomic.AtomicInteger

data class NotificationChannelSpec(
    val id: String,
    val name: String,
    val description: String,
    val importance: Int,
)

object NotificationHelper {
    const val EXTRA_TARGET_TAB = "educore_target_tab"
    const val EXTRA_TARGET_THREAD_ID = "educore_target_thread_id"
    private const val PREFS_NAME = "educore_notification_prefs"
    private const val EDUCORE_NAVY_COLOR = 0xFF071E45.toInt()
    private val idCounter = AtomicInteger(1000)
    @Volatile
    private var cachedBrandBitmap: Bitmap? = null

    const val CHANNEL_NOTICES = "notices"
    const val CHANNEL_ATTENDANCE = "attendance"
    const val CHANNEL_SCORES = "scores"
    const val CHANNEL_FEES = "fees"
    const val CHANNEL_ADMISSIONS = "admissions"
    const val CHANNEL_AGENT = "agent_activity"
    const val CHANNEL_AGENT_CHAT = "agent_chat"

    val allChannels: List<NotificationChannelSpec> = listOf(
        NotificationChannelSpec(
            id = CHANNEL_NOTICES,
            name = "Announcements & Messages",
            description = "School broadcasts, notices, and direct messages",
            importance = NotificationManager.IMPORTANCE_HIGH,
        ),
        NotificationChannelSpec(
            id = CHANNEL_ATTENDANCE,
            name = "Attendance Updates",
            description = "Daily roll call confirmations and absence alerts",
            importance = NotificationManager.IMPORTANCE_DEFAULT,
        ),
        NotificationChannelSpec(
            id = CHANNEL_SCORES,
            name = "Results & Grades",
            description = "New continuous assessment and exam score updates",
            importance = NotificationManager.IMPORTANCE_DEFAULT,
        ),
        NotificationChannelSpec(
            id = CHANNEL_FEES,
            name = "Fees & Payment Receipts",
            description = "Tuition invoices, balance reminders, and payment confirmations",
            importance = NotificationManager.IMPORTANCE_HIGH,
        ),
        NotificationChannelSpec(
            id = CHANNEL_ADMISSIONS,
            name = "Admissions & Enrollments",
            description = "New student enrollments and application status changes",
            importance = NotificationManager.IMPORTANCE_DEFAULT,
        ),
        NotificationChannelSpec(
            id = CHANNEL_AGENT,
            name = "Agent Referrals & Payouts",
            description = "Referral onboarding updates and commission payout alerts",
            importance = NotificationManager.IMPORTANCE_HIGH,
        ),
        NotificationChannelSpec(
            id = CHANNEL_AGENT_CHAT,
            name = "Agent Chat Messages",
            description = "Live partner support and onboarding desk chat alerts",
            importance = NotificationManager.IMPORTANCE_HIGH,
        ),
    )

    fun channelsForRole(portalRole: String): List<NotificationChannelSpec> {
        val allowedIds = when (portalRole.lowercase()) {
            "teacher", "form_teacher", "subject_teacher", "form_subject_teacher" -> setOf(CHANNEL_NOTICES, CHANNEL_ATTENDANCE, CHANNEL_SCORES)
            "health_officer", "health", "nurse", "clinic" -> setOf(CHANNEL_NOTICES, CHANNEL_ATTENDANCE)
            "admin", "principal", "head_teacher" -> setOf(
                CHANNEL_NOTICES,
                CHANNEL_ATTENDANCE,
                CHANNEL_SCORES,
                CHANNEL_FEES,
                CHANNEL_ADMISSIONS,
            )
            "super_admin" -> setOf(
                CHANNEL_NOTICES,
                CHANNEL_FEES,
                CHANNEL_ADMISSIONS,
                CHANNEL_AGENT,
                CHANNEL_AGENT_CHAT,
            )
            "accountant", "bursar" -> setOf(CHANNEL_NOTICES, CHANNEL_FEES)
            "admission_officer", "admissions" -> setOf(CHANNEL_NOTICES, CHANNEL_ADMISSIONS)
            "parent", "student" -> setOf(CHANNEL_NOTICES, CHANNEL_ATTENDANCE, CHANNEL_SCORES, CHANNEL_FEES)
            "agent" -> setOf(CHANNEL_NOTICES, CHANNEL_AGENT, CHANNEL_AGENT_CHAT)
            else -> setOf(CHANNEL_NOTICES)
        }
        return allChannels.filter { it.id in allowedIds }
    }

    fun normalizeChannelId(
        rawChannel: String?,
        typeHint: String = "",
        title: String = "",
        body: String = "",
        portalRole: String = "",
    ): String {
        val explicit = rawChannel?.trim()?.lowercase().orEmpty()
        val role = portalRole.trim().lowercase()
        val hay = "$explicit $typeHint $title $body".lowercase()
        val isPartnerRole = role == "agent" || role == "super_admin"

        return when {
            explicit == CHANNEL_AGENT_CHAT ||
                explicit in listOf("partner_chat", "agent_private_chat", "agent_group_chat", "chat_push") -> CHANNEL_AGENT_CHAT
            explicit == "chat" -> if (isPartnerRole || hay.contains("agent") || hay.contains("partner") || hay.contains("superadmin")) CHANNEL_AGENT_CHAT else CHANNEL_NOTICES
            explicit == CHANNEL_AGENT || explicit in listOf("agent", "referral", "referrals", "commission", "payout") -> CHANNEL_AGENT
            explicit == CHANNEL_FEES || explicit in listOf("fee", "fees", "invoice", "payment", "receipt") -> CHANNEL_FEES
            explicit == CHANNEL_ADMISSIONS || explicit in listOf("admission", "admissions", "applicant", "enroll") -> CHANNEL_ADMISSIONS
            explicit == CHANNEL_SCORES || explicit in listOf("score", "scores", "result", "results", "grade", "exam") -> CHANNEL_SCORES
            explicit == CHANNEL_ATTENDANCE || explicit in listOf("attendance", "absent", "clock") -> CHANNEL_ATTENDANCE
            explicit in listOf(CHANNEL_NOTICES, "notice", "notices", "announcement", "announcements", "message", "messages", "inbox", "broadcast", "staff_chat") -> CHANNEL_NOTICES
            hay.contains("agent_chat") || hay.contains("partner_chat") || hay.contains("agent_group") || hay.contains("agent_private") -> CHANNEL_AGENT_CHAT
            hay.contains("chat") && (isPartnerRole || hay.contains("agent") || hay.contains("partner") || hay.contains("superadmin")) -> CHANNEL_AGENT_CHAT
            hay.contains("agent") || hay.contains("commission") || hay.contains("referral") || hay.contains("payout") -> CHANNEL_AGENT
            hay.contains("fee") || hay.contains("invoice") || hay.contains("payment") || hay.contains("receipt") -> CHANNEL_FEES
            hay.contains("admission") || hay.contains("applicant") -> CHANNEL_ADMISSIONS
            hay.contains("score") || hay.contains("result") || hay.contains("grade") || hay.contains("exam") -> CHANNEL_SCORES
            hay.contains("attendance") || hay.contains("clock") || hay.contains("absent") -> CHANNEL_ATTENDANCE
            else -> CHANNEL_NOTICES
        }
    }

    fun isChannelAllowedForRole(portalRole: String, channelId: String): Boolean {
        if (portalRole.isBlank()) return true
        val normalized = if (allChannels.any { it.id == channelId }) channelId else normalizeChannelId(channelId, portalRole = portalRole)
        return channelsForRole(portalRole).any { it.id == normalized }
    }

    fun inferTargetTab(
        channelId: String,
        typeHint: String = "",
        explicitTab: String? = null,
        portalRole: String = "",
    ): String {
        val cleanExplicit = explicitTab?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        if (cleanExplicit != null) return cleanExplicit
        val typeLow = typeHint.trim().lowercase()
        val roleLow = portalRole.trim().lowercase()
        return when {
            typeLow.contains("staff_chat") || typeLow.contains("staff_room") -> "staff_chat"
            typeLow.contains("agent_chat") || typeLow.contains("partner_chat") || typeLow.contains("agent_group") || typeLow.contains("agent_private") -> "chat"
            typeLow.contains("broadcast") && roleLow == "super_admin" -> "broadcasts"
            typeLow.contains("notice") || typeLow.contains("announcement") || typeLow.contains("broadcast") -> "notices"
            typeLow.contains("message") || typeLow.contains("inbox") || typeLow.contains("support") -> "inbox"
            typeLow.contains("chat") -> if (roleLow == "agent" || roleLow == "super_admin" || channelId == CHANNEL_AGENT_CHAT) "chat" else "staff_chat"
            channelId == CHANNEL_AGENT_CHAT -> "chat"
            channelId == CHANNEL_AGENT -> "referrals"
            channelId == CHANNEL_FEES -> "payments"
            channelId == CHANNEL_SCORES -> "scores"
            channelId == CHANNEL_ATTENDANCE -> if (roleLow in listOf("parent", "student")) "home" else "attend"
            channelId == CHANNEL_ADMISSIONS -> "schools"
            else -> "notifications"
        }
    }

    fun inferTargetThreadId(
        typeHint: String = "",
        chatType: String? = null,
        rawThreadId: String? = null,
        rawAgentId: String? = null,
        portalRole: String = "",
    ): Int? {
        rawThreadId?.toIntOrNull()?.let { return it }
        val role = portalRole.trim().lowercase()
        val hint = "$typeHint ${chatType.orEmpty()}".lowercase()
        if (role == "super_admin") {
            if (hint.contains("group")) return -2
            rawAgentId?.toIntOrNull()?.takeIf { it > 0 }?.let { return it }
        }
        if (role == "agent" || hint.contains("agent_chat") || hint.contains("partner_chat")) {
            return when {
                hint.contains("group") -> -2
                hint.contains("private") || hint.contains("chat") -> -1
                else -> null
            }
        }
        return null
    }

    fun extractNotificationTarget(intent: Intent?, portalRole: String = ""): Pair<String?, Int?> {
        if (intent == null) return null to null
        val explicitTab = intent.getStringExtra(EXTRA_TARGET_TAB)?.takeIf { it.isNotBlank() }
        val explicitThreadId = intent.getIntExtra(EXTRA_TARGET_THREAD_ID, Int.MIN_VALUE)
            .takeIf { it != Int.MIN_VALUE }
        if (explicitTab != null) {
            return explicitTab to explicitThreadId
        }

        val extras = intent.extras ?: return null to null
        val typeHint = extras.getString("type") ?: extras.getString("event") ?: ""
        val chatType = extras.getString("chat_type") ?: extras.getString("thread_type") ?: extras.getString("scope")
        val rawTab = extras.getString("target_tab") ?: extras.getString("tab")
        val rawChannel = extras.getString("channel")
        val rawThreadId = extras.getString("thread_id") ?: extras.getString("chat_thread_id")
        val rawAgentId = extras.getString("agent_id")
        val hasFcmKeys = listOf(typeHint, chatType, rawTab, rawChannel, rawThreadId, rawAgentId)
            .any { !it.isNullOrBlank() }
        if (!hasFcmKeys) return null to null

        val normalizedChannel = normalizeChannelId(
            rawChannel = rawChannel,
            typeHint = typeHint,
            portalRole = portalRole,
        )
        val targetTab = inferTargetTab(
            channelId = normalizedChannel,
            typeHint = typeHint,
            explicitTab = rawTab,
            portalRole = portalRole,
        )
        val threadId = explicitThreadId ?: inferTargetThreadId(
            typeHint = typeHint,
            chatType = chatType,
            rawThreadId = rawThreadId,
            rawAgentId = rawAgentId,
            portalRole = portalRole,
        )
        return targetTab to threadId
    }

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            allChannels.forEach { spec ->
                val channel = NotificationChannel(spec.id, spec.name, spec.importance).apply {
                    description = spec.description
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun isChannelEnabled(context: Context, channelId: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean("channel_$channelId", true)
    }

    fun setChannelEnabled(context: Context, channelId: String, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("channel_$channelId", enabled).apply()
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        targetTab: String = "notifications",
        targetThreadId: Int? = null,
    ) {
        if (!hasNotificationPermission(context)) return
        val resolvedChannel = allChannels.find { it.id == channelId }?.id ?: CHANNEL_NOTICES
        if (!isChannelEnabled(context, resolvedChannel)) return

        createChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_TAB, targetTab)
            if (targetThreadId != null) {
                putExtra(EXTRA_TARGET_THREAD_ID, targetThreadId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            idCounter.incrementAndGet(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val brandIcon = getNavyBrandBitmap(context)
        val builder = NotificationCompat.Builder(context, resolvedChannel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(EDUCORE_NAVY_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)

        if (brandIcon != null) {
            builder.setLargeIcon(brandIcon)
        }

        NotificationManagerCompat.from(context).notify(idCounter.incrementAndGet(), builder.build())
    }

    private fun getNavyBrandBitmap(context: Context): Bitmap? {
        cachedBrandBitmap?.let { if (!it.isRecycled) return it }
        return runCatching {
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_educore_brand_navy) ?: return null
            val sizePx = (context.resources.displayMetrics.density * 56f).toInt().coerceIn(96, 256)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            cachedBrandBitmap = bitmap
            bitmap
        }.getOrNull()
    }
}
