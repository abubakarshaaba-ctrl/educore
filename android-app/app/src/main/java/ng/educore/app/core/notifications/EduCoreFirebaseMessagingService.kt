package ng.educore.app.core.notifications

import android.provider.Settings
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ng.educore.app.core.network.EduCoreApiClient
import ng.educore.app.core.network.SessionStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID

class EduCoreFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val store = SessionStore(applicationContext)
        store.fcmToken = token
        if (!store.token.isNullOrBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val api = EduCoreApiClient.create(store)
                    if (store.authMode == SessionStore.MODE_AGENT) {
                        val rawId = runCatching {
                            Settings.Secure.getString(applicationContext.contentResolver, Settings.Secure.ANDROID_ID)
                        }.getOrNull().orEmpty()
                        val nativeKey = rawId.ifBlank { "android-${UUID.nameUUIDFromBytes(packageName.toByteArray())}" }
                        api.registerAgentChatPush(token = token, nativeKey = nativeKey)
                    } else {
                        val body = JSONObject().apply {
                            put("token", token)
                            put("platform", "android")
                        }.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                        api.registerPushToken(body)
                    }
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
        val role = SessionStore(applicationContext).lastPortalRole.orEmpty()
        if (role.isNotBlank() && !NotificationHelper.isChannelAllowedForRole(role, channelId)) {
            return
        }

        NotificationHelper.showNotification(
            context = applicationContext,
            channelId = channelId,
            title = title,
            body = body,
            targetTab = targetTab,
        )
    }
}
