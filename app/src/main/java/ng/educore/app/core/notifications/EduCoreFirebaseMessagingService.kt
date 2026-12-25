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
                        var resp = api.registerAgentChatPush(token = token, nativeKey = nativeKey)
                        if (!resp.isSuccessful) {
                            val dashResp = runCatching { api.agentDashboard() }.getOrNull()
                            val dashBody = runCatching { dashResp?.body()?.string() }.getOrNull().orEmpty()
                            val freshCsrf = runCatching { JSONObject(dashBody).optString("csrf") }.getOrNull().orEmpty()
                            if (freshCsrf.isNotBlank()) {
                                store.agentCsrf = freshCsrf
                            }
                            resp = api.registerAgentChatPush(token = token, nativeKey = nativeKey)
                        }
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
        val store = SessionStore(applicationContext)
        val role = store.lastPortalRole.orEmpty().ifBlank {
            if (store.authMode == SessionStore.MODE_AGENT) "agent" else ""
        }
        val title = message.notification?.title?.takeIf { it.isNotBlank() }
            ?: message.data["title"]?.takeIf { it.isNotBlank() }
            ?: "EduCoreNG"
        val body = message.notification?.body?.takeIf { it.isNotBlank() }
            ?: message.data["body"]?.takeIf { it.isNotBlank() }
            ?: message.data["message"]?.takeIf { it.isNotBlank() }
            ?: "You have a new update."
        val typeHint = (message.data["type"] ?: message.data["event"] ?: "").lowercase()
        val channelId = NotificationHelper.normalizeChannelId(
            rawChannel = message.data["channel"],
            typeHint = typeHint,
            title = title,
            body = body,
            portalRole = role,
        )
        val targetTab = NotificationHelper.inferTargetTab(
            channelId = channelId,
            typeHint = typeHint,
            explicitTab = message.data["target_tab"] ?: message.data["tab"],
            portalRole = role,
        )
        val targetThreadId = NotificationHelper.inferTargetThreadId(
            typeHint = typeHint,
            chatType = message.data["chat_type"] ?: message.data["thread_type"] ?: message.data["scope"],
            rawThreadId = message.data["thread_id"] ?: message.data["chat_thread_id"],
            rawAgentId = message.data["agent_id"],
            portalRole = role,
        )

        if (role.isNotBlank() && !NotificationHelper.isChannelAllowedForRole(role, channelId)) {
            return
        }

        NotificationHelper.showNotification(
            context = applicationContext,
            channelId = channelId,
            title = title,
            body = body,
            targetTab = targetTab,
            targetThreadId = targetThreadId,
        )
    }
}
