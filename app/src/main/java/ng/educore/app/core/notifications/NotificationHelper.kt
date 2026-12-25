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

    fun isChannelAllowedForRole(portalRole: String, channelId: String): Boolean {
        if (portalRole.isBlank()) return true
        return channelsForRole(portalRole).any { it.id == channelId }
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
    ) {
        if (!hasNotificationPermission(context)) return
        if (!isChannelEnabled(context, channelId)) return

        createChannels(context)

        val resolvedChannel = allChannels.find { it.id == channelId }?.id ?: CHANNEL_NOTICES
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_TAB, targetTab)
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
