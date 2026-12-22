package online.educoreng.educore.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import online.educoreng.educore.MainActivity
import online.educoreng.educore.BuildConfig
import online.educoreng.educore.subscribeToReleaseUpdates
import online.educoreng.educore.R

@AndroidEntryPoint
class EduCoreMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        subscribeToReleaseUpdates()
        NotificationTokenStore.publish(token)
        runCatching { NativeChatWork.renew(applicationContext) }
        SchoolPush.register(applicationContext)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val recipient = message.data[SchoolPush.RECIPIENT]
        if (recipient != null) {
            if (!SchoolPush.matches(SchoolPush.active(this), recipient) || !SchoolPush.enabled(this, recipient)) return
            SchoolPush.updates.tryEmit(message.data["destination_type"].orEmpty())
            if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        }
        val target = NotificationDeepLinkParser.parse(message.data)
        // Delivery is not navigation: only a user tap may open the destination.
        if (message.data["type"] == "app_update" &&
            (message.data["version_code"]?.toLongOrNull() ?: 0L) <= BuildConfig.VERSION_CODE.toLong()) return
        // Show the user-visible notification synchronously, even with no
        // Activity. Avoid waiting for HTTP or navigation in this callback.
        val chat = message.data["type"] == "agent_chat"
        if (chat) {
            val binding = message.data["native_binding"]
            // Ignore delayed pushes for a signed-out or replaced native account.
            if (binding != null && !NativePushBinding.matches(applicationContext, binding)) return
            ChatRefreshSignal.publish()
            message.data["receipt_ticket"]?.let { ticket ->
                runCatching { NativeChatWork.acknowledge(applicationContext, ticket) }
            }
            // A delivery receipt means the data reached the device, not that
            // the user granted notifications or read the message.
            if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        }
        val key = message.data["tag"] ?: message.messageId
        if (chat && key != null && ChatAlertDedup.seen(this, key)) return
        showNotification(
            title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name),
            body = message.notification?.body ?: message.data["body"] ?: "You have a new EduCore update.",
            target = target,
            chat = chat,
            notificationKey = key,
            recipient = recipient,
        )
        if (chat && key != null) ChatAlertDedup.record(this, key)
    }

    override fun onDeletedMessages() {
        // FCM may discard undelivered backlog. Refresh from the server rather
        // than guessing which messages were lost.
        ChatRefreshSignal.publish()
    }

    private fun showNotification(title: String, body: String, target: online.educoreng.educore.core.model.DeepLinkTarget?, chat: Boolean, notificationKey: String?, recipient: String?) {
        val channel = if (chat) CHAT_CHANNEL_ID else CHANNEL_ID
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channel, if (chat) "Agent chats" else "EduCore updates", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = if (chat) "Private and group conversation alerts" else "School notices, messages and important academic updates"
                },
            )
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("destination_type", target?.type)
            putExtra("destination_id", target?.id)
            if (recipient != null) {
                putExtra(SchoolPush.RECIPIENT, recipient)
                action = SchoolPush.tag(recipient, notificationKey ?: System.nanoTime().toString())
            }
            if (chat && notificationKey != null) action = "educoreng.chat.open:$notificationKey"
        }
        val requestCode = notificationKey?.hashCode() ?: (System.currentTimeMillis() and 0x7fffffff).toInt()
        val pendingIntent = PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val group = if (chat && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) chatNotificationGroup(target?.type, target?.id) else null
        // Respect Android's sensitive-content lock-screen preference. The
        // unlocked shade gets the sender and bounded preview from the server.
        val redacted = if (chat) NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_educore_notification)
            .setContentTitle("EduCoreNG")
            .setContentText("You have a new chat message.")
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .build() else null
        val builder = NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_educore_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
        if (redacted != null) builder.setPublicVersion(redacted)
        if (group != null) {
            builder.setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setOnlyAlertOnce(true)
                .setGroup(group)
                .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            // Distinct string notification tags eliminate hash collisions.
            manager.notify("chat-child:${notificationKey ?: requestCode}", 1, builder.build())
            val summaryIntent = PendingIntent.getActivity(
                this, group.hashCode(), intent.apply { action = group },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            manager.notify("chat-summary:$group", 2,
                NotificationCompat.Builder(this, channel)
                    .setSmallIcon(R.drawable.ic_educore_notification)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .apply { if (redacted != null) setPublicVersion(redacted) }
                    .setGroup(group)
                    .setGroupSummary(true)
                    .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
                    .setOnlyAlertOnce(true)
                    .setSilent(true)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setAutoCancel(true)
                    .setContentIntent(summaryIntent).build())
        } else {
            if (chat) builder.setCategory(NotificationCompat.CATEGORY_MESSAGE).setOnlyAlertOnce(true)
            if (recipient != null) {
                val tag = SchoolPush.tag(recipient, notificationKey ?: requestCode.toString())
                builder.setOnlyAlertOnce(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                synchronized(SchoolPush) {
                    if (SchoolPush.matches(SchoolPush.active(this), recipient)) manager.notify(tag, 1, builder.build())
                }
            } else manager.notify(requestCode, builder.build())
        }
    }

    private companion object {
        const val CHANNEL_ID = "educore_updates"
        const val CHAT_CHANNEL_ID = "educoreng_agent_chats"
    }
}


