package online.educoreng.educore.presentation

import java.io.IOException
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import online.educoreng.educore.BuildConfig
import org.json.JSONObject

internal class PortalSessionExpired : IOException("Your session has expired. Sign in again.")
internal class PortalRequestFailure(message: String, val retryable: Boolean) : IOException(message)

internal fun agentChatReceiptPath(conversationPath: String): String = when {
    conversationPath == "/chat/group" -> "/chat/group/receipts"
    conversationPath == "/chat/private" -> "/chat/private/receipts"
    conversationPath.startsWith("/chat/private/") ->
        "/chat/private/receipts/" + conversationPath.removePrefix("/chat/private/")
    else -> throw IllegalArgumentException("Unsupported conversation path.")
}

internal class AgentPortalClient(val admin: Boolean) {
    private val base = URL(BuildConfig.API_BASE_URL)
    private val cookies = CookieManager(null, CookiePolicy.ACCEPT_ORIGINAL_SERVER)
    private var csrf = ""
    private var token = ""
    private var deviceToken = ""
    var accountKey: String? = null
        private set
    @Volatile private var sessionGeneration = 0L
    private val attachmentCache = object : android.util.LruCache<String, ByteArray>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size
    }
    private val home = if (admin) "platform/agents" else "/agent/portal"

    fun clear() {
        sessionGeneration++
        attachmentCache.evictAll()
        deviceToken = ""
        accountKey = null
        csrf = ""
        token = ""
        cookies.cookieStore.removeAll()
    }

    suspend fun login(email: String, password: String) {
        clear()
        if (admin) {
            val reply = request("auth/login", mapOf("login_id" to email, "password" to password, "device" to "Android"))
            token = reply.getString("token")
            if (reply.getJSONObject("user").optString("portal") != "platform") {
                try { request("auth/logout", emptyMap()) } finally { clear() }
                throw IOException("Sign in with a platform superadmin account.")
            }
            accountKey = reply.getJSONObject("user").optLong("id", 0).takeIf { it > 0 }?.let { "admin:$it" }
        } else {
            csrf = request("$home/login").getString("csrf")
            val reply = request("$home/login", mapOf("email" to email, "password" to password))
            csrf = reply.getString("csrf")
            accountKey = reply.optLong("agent_id", 0).takeIf { it > 0 }?.let { "agent:$it" }
        }
    }

    suspend fun register(fields: Map<String, String>): String {
        csrf = request("$home/login").getString("csrf")
        return request("/agent/register", fields).getString("message")
    }

    suspend fun requestPasswordReset(email: String): String {
        check(!admin) { "Use staff password recovery for administrator accounts." }
        csrf = request("$home/forgot-password").getString("csrf")
        return request("$home/forgot-password", mapOf("email" to email.trim())).getString("message")
    }

    suspend fun newerMessages(path: String, after: Long): JSONObject =
        page("$path?after=$after")

    suspend fun updatePassword(fields: Map<String, String>) {
        csrf = page("/password", fields).getString("csrf")
    }

    fun isRegisteredToken(value: String): Boolean = deviceToken == value

    suspend fun notifications(value: String, nativeKey: String) {
        val generation = sessionGeneration
        // The server's native binding preserves its cursor across a token change.
        if (generation != sessionGeneration) return
        page("/chat-push/device", mapOf("token" to value, "native_key" to nativeKey))
        if (generation == sessionGeneration) deviceToken = value
    }

    suspend fun disableNotifications(nativeKey: String? = null) {
        if (deviceToken.isEmpty() && nativeKey == null) return
        page("/chat-push/device", buildMap {
            put("_method", "DELETE")
            if (deviceToken.isNotEmpty()) put("token", deviceToken)
            if (nativeKey != null) put("native_key", nativeKey)
        })
        deviceToken = ""
    }

    suspend fun logout(nativeKey: String? = null) {
        try {
            disableNotifications(nativeKey)
        } finally {
            try { request(if (admin) "auth/logout" else "$home/logout", emptyMap()) }
            finally { clear() }
        }
    }

    suspend fun page(path: String, fields: Map<String, String>? = null) =
        request(home + path, fields)

    private fun connection(path: String): HttpURLConnection {
        val url = URL(base, path)
        val http = url.openConnection() as HttpURLConnection
        http.instanceFollowRedirects = false
        http.connectTimeout = 10000
        http.readTimeout = 30000
        http.useCaches = false
        cookies.get(url.toURI(), emptyMap()).forEach { (key, values) ->
            http.setRequestProperty(key, values.joinToString("; "))
        }
        if (token.isNotEmpty()) http.setRequestProperty("Authorization", "Bearer $token")
        return http
    }

    suspend fun file(path: String, id: Long): ByteArray = withContext(Dispatchers.IO) {
        val generation = sessionGeneration
        val cacheKey = "$path:$id"
        attachmentCache.get(cacheKey)?.let { return@withContext it }
        val parts = path.removePrefix("/chat/").split("/")
        val suffix = parts.getOrNull(1)?.let { "/$it" }.orEmpty()
        val http = connection("$home/chat/" + parts.first() + "/files/$id" + suffix)
        try {
            if (http.responseCode != 200) throw IOException("Attachment unavailable. Refresh the conversation.")
            // Bound network reads: the API accepts at most 10 MB per attachment.
            val result = http.inputStream.use { input ->
                val buffer = ByteArray(16384)
                val bytes = java.io.ByteArrayOutputStream()
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    if (bytes.size() + n > 10 * 1024 * 1024) throw IOException("Attachment exceeds 10 MB.")
                    bytes.write(buffer, 0, n)
                }
                bytes.toByteArray()
            }
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            if (generation == sessionGeneration) attachmentCache.put(cacheKey, result)
            result
        } finally { http.disconnect() }
    }

    suspend fun sendFile(path: String, body: String, name: String, bytes: ByteArray,
                         clientMessageId: String? = null): JSONObject =
        request(home + path, buildMap {
            put("body", body)
            if (!clientMessageId.isNullOrBlank()) put("client_message_id", clientMessageId)
        }, name, bytes)

    suspend fun acknowledge(path: String, messageIds: List<Long>, state: String): JSONObject {
        val fields = linkedMapOf("state" to state)
        messageIds.forEachIndexed { index, id -> fields["message_ids[$index]"] = id.toString() }
        return page(agentChatReceiptPath(path), fields)
    }

    private suspend fun request(path: String, fields: Map<String, String>? = null, filename: String? = null, bytes: ByteArray? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val url = URL(base, path)
            val uri = url.toURI()
            val http = connection(path)
            try {
                http.setRequestProperty("Accept", "application/json")
                if (fields != null) {
                    http.requestMethod = "POST"
                    http.doOutput = true
                    if (csrf.isNotEmpty()) http.setRequestProperty("X-CSRF-TOKEN", csrf)
                    if (bytes != null && filename != null) {
                        val boundary = java.util.UUID.randomUUID().toString()
                        val name = filename.replace(Regex("[^A-Za-z0-9._ -]"), "_")
                        http.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                        http.setChunkedStreamingMode(8192)
                        http.outputStream.use { out ->
                            fun line(value: String) = out.write((value + "\r\n").toByteArray(Charsets.UTF_8))
                            fun field(fieldName: String, value: String) {
                                line("--$boundary")
                                line("Content-Disposition: form-data; name=\"$fieldName\"")
                                line("")
                                line(value)
                            }
                            field("body", fields["body"].orEmpty())
                            fields["client_message_id"]?.takeIf { it.isNotBlank() }?.let {
                                field("client_message_id", it)
                            }
                            line("--$boundary")
                            line("Content-Disposition: form-data; name=\"attachment\"; filename=\"$name\"")
                            line("Content-Type: application/octet-stream")
                            line("")
                            out.write(bytes)
                            line("")
                            line("--$boundary--")
                        }
                    } else {
                    http.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    val body = fields.entries.joinToString("&") {
                        URLEncoder.encode(it.key, "UTF-8") + "=" + URLEncoder.encode(it.value, "UTF-8")
                    }
                    http.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    }
                }
                val status = http.responseCode
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                cookies.put(uri, http.headerFields)
                if (status in 300..399 || status == 401 || status == 419) throw PortalSessionExpired()
                if (status == 204) return@withContext JSONObject()
                if (status == 429) throw PortalRequestFailure("Too many requests. Please wait a moment and try again.", true)
                val stream = if (status in 200..299) http.inputStream else http.errorStream
                val raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (status !in 200..299) {
                    val message = json?.optString("message")?.takeIf { it.isNotBlank() && it != "Server Error" }
                    throw PortalRequestFailure(message ?: if (status >= 500)
                        "Server temporarily unavailable ($status). Please retry." else "Request failed ($status).",
                        status == 408 || status >= 500)
                }
                json ?: throw IOException("The server needs the native agent portal update.")
            } finally { http.disconnect() }
        }
}



