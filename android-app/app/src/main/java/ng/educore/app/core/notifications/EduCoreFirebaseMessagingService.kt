package ng.educore.app.core.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ng.educore.app.core.model.DeviceTokenRequest
import ng.educore.app.core.network.EduCoreApiClient
import ng.educore.app.core.network.SessionStore

class EduCoreFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val store = SessionStore(applicationContext)
        store.fcmToken = token
        if (!store.token.isNullOrBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    EduCoreApiClient.create(store).registerPushToken(
                        DeviceTokenRequest(token = token, platform = "android")
                    )
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "EduCoreNG"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "You have a new school update."
        val channelId = message.data["channel"] ?: NotificationHelper.CHANNEL_NOTICES
        val targetTab = message.data["target_tab"] ?: "notifications"

        NotificationHelper.showNotification(
            context = applicationContext,
            channelId = channelId,
            title = title,
            body = body,
            targetTab = targetTab,
        )
    }
}
