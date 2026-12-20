package online.educoreng.educore.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import online.educoreng.educore.MainActivity
import online.educoreng.educore.BuildConfig
import online.educoreng.educore.subscribeToReleaseUpdates
import online.educoreng.educore.R
import online.educoreng.educore.core.data.repository.CommunicationRepository

@AndroidEntryPoint
class EduCoreMessagingService : FirebaseMessagingService() {
    @Inject lateinit var communicationRepository: CommunicationRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        subscribeToReleaseUpdates()
        NotificationTokenStore.publish(token)
        serviceScope.launch { communicationRepository.registerPushToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val target = NotificationDeepLinkParser.parse(message.data)
        // Delivery is not navigation: only a user tap may open the destination.
        if (message.data["type"] == "app_update" &&
            (message.data["version_code"]?.toLongOrNull() ?: 0L) <= BuildConfig.VERSION_CODE.toLong()) return
        // Show the user-visible notification synchronously, even with no
        // Activity. Avoid waiting for HTTP or navigation in this callback.
        val chat = message.data["type"] == "agent_chat"
        if (chat) ChatRefreshSignal.publish()
        showNotification(
            title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name),
            body = message.notification?.body ?: message.data["body"] ?: "You have a new EduCore update.",
            target = target,
            chat = chat,
            notificationKey = message.data["tag"] ?: message.messageId,
        )
    }

    override fun onDeletedMessages() {
        // FCM may discard undelivered backlog. Refresh from the server rather
        // than guessing which messages were lost.
        ChatRefreshSignal.publish()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun showNotification(title: String, body: String, target: online.educoreng.educore.core.model.DeepLinkTarget?, chat: Boolean, notificationKey: String?) {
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
        }
        val requestCode = notificationKey?.hashCode() ?: (System.currentTimeMillis() and 0x7fffffff).toInt()
        val pendingIntent = PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            requestCode,
            NotificationCompat.Builder(this, channel)
                .setSmallIcon(R.drawable.ic_educore_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .apply {
                    if (chat) {
                        setCategory(NotificationCompat.CATEGORY_MESSAGE)
                        setOnlyAlertOnce(true)
                    }
                }
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build(),
        )
    }

    private companion object {
        const val CHANNEL_ID = "educore_updates"
        const val CHAT_CHANNEL_ID = "educoreng_agent_chats"
    }
}


