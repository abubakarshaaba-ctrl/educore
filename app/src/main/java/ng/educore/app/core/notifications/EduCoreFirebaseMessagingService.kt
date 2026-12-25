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
                    val rawId = runCatching {
                        Settings.Secure.getString(applicationContext.contentResolver, Settings.Secure.ANDROID_ID)
                    }.getOrNull().orEmpty()
                    val nativeKey = rawId.ifBlank { "android-${UUID.nameUUIDFromBytes(packageName.toByteArray())}" }

                    if (store.authMode == SessionStore.MODE_AGENT) {
                        api.registerAgentChatPush(token = token, nativeKey = nativeKey)
                    } else {
                        val body = JSONObject().apply {
                            put("token", token)
                            put("platform", "android")
                        }.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                        api.registerPushToken(body)
                        if (store.lastPortalRole == "super_admin") {
                            val chatBody = JSONObject().apply {
                                put("token", token)
                                put("native_key", nativeKey)
                            }.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                            api.registerPlatformAgentChatDevice(chatBody)
                        }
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
            ?: message.data["message"]
            ?: "You have a new school update."
        val typeHint = (message.data["type"] ?: message.data["event"] ?: "").lowercase()
        val channelId = message.data["channel"]?.takeIf { it.isNotBlank() } ?: inferChannel(typeHint, title, body)
        val targetTab = message.data["target_tab"]?.takeIf { it.isNotBlank() }
            ?: message.data["tab"]?.takeIf { it.isNotBlank() }
            ?: inferTargetTab(channelId, typeHint)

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

    private fun inferChannel(typeHint: String, title: String, body: String): String {
        val hay = "$typeHint $title $body".lowercase()
        return when {
            hay.contains("chat") -> NotificationHelper.CHANNEL_AGENT_CHAT
            hay.contains("agent") || hay.contains("commission") || hay.contains("referral") || hay.contains("payout") ->
                NotificationHelper.CHANNEL_AGENT
            hay.contains("fee") || hay.contains("invoice") || hay.contains("payment") || hay.contains("receipt") ->
                NotificationHelper.CHANNEL_FEES
            hay.contains("admission") || hay.contains("applicant") ->
                NotificationHelper.CHANNEL_ADMISSIONS
            hay.contains("score") || hay.contains("result") || hay.contains("grade") || hay.contains("exam") ->
                NotificationHelper.CHANNEL_SCORES
            hay.contains("attendance") || hay.contains("clock") || hay.contains("absent") ->
                NotificationHelper.CHANNEL_ATTENDANCE
            else -> NotificationHelper.CHANNEL_NOTICES
        }
    }

    private fun inferTargetTab(channelId: String, typeHint: String): String {
        return when {
            typeHint.contains("staff_chat") -> "staff_chat"
            typeHint.contains("notice") || typeHint.contains("announcement") -> "notices"
            typeHint.contains("message") -> "inbox"
            typeHint.contains("chat") || channelId == NotificationHelper.CHANNEL_AGENT_CHAT -> "chat"
            channelId == NotificationHelper.CHANNEL_AGENT -> "referrals"
            channelId == NotificationHelper.CHANNEL_FEES -> "payments"
            channelId == NotificationHelper.CHANNEL_SCORES -> "scores"
            channelId == NotificationHelper.CHANNEL_ATTENDANCE -> "attend"
            channelId == NotificationHelper.CHANNEL_ADMISSIONS -> "schools"
            else -> "notifications"
        }
    }
}
