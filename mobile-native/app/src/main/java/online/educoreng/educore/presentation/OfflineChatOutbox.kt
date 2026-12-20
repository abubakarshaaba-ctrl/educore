package online.educoreng.educore.presentation

import android.content.Context
import android.util.Base64
import java.io.File
import java.io.IOException
import online.educoreng.educore.notification.ChatPrivateStorage
import online.educoreng.educore.notification.chatHash
import org.json.JSONObject

internal fun offlineRetryDelay(attempt: Int): Long = minOf(60_000L, 2000L shl attempt.coerceIn(0, 5))

internal fun retryableChatSend(error: Exception): Boolean =
    error is IOException && error !is PortalSessionExpired && (error !is PortalRequestFailure || error.retryable)

// Queue is scoped to the server-issued immutable account ID + portal role.
// It contains content, never login credentials, and cannot send without the
// authenticated AgentPortalClient. A stable UUID survives uncertain responses.
internal class OfflineChatOutbox(context: Context, account: String) {
    private val scope = chatHash(account)
    private val directory = File(context.noBackupFilesDir, "agent-outbox/$scope")
    private val idPattern = Regex("[0-9a-fA-F-]{36}")
    private fun file(id: String): File {
        require(id.matches(idPattern))
        return File(directory, "$id.msg")
    }
    private fun aad(id: String) = "agent-outbox-v1:$scope:$id"

    @Synchronized fun save(entry: PendingChatMessage, autoRetry: Boolean = true) {
        val location = file(entry.clientId)
        if ((entry.bytes?.size ?: 0) > 10 * 1024 * 1024) throw IOException("Attachment exceeds 10 MB.")
        val siblings = directory.listFiles { f -> f.name.endsWith(".msg") && f != location }.orEmpty()
        if (siblings.size >= 50 || siblings.sumOf { it.length() } + ((entry.bytes?.size ?: 0) * 2L) > 32L * 1024 * 1024) {
            throw IOException("Offline chat queue is full. Send queued messages first.")
        }
        val json = JSONObject().put("id", entry.clientId).put("conversation", entry.conversation)
            .put("body", entry.body).put("name", entry.attachmentName ?: JSONObject.NULL)
            .put("bytes", entry.bytes?.let { Base64.encodeToString(it, Base64.NO_WRAP) } ?: JSONObject.NULL)
            .put("auto", autoRetry).put("created", location.lastModified().takeIf { it > 0 } ?: System.currentTimeMillis())
        ChatPrivateStorage.write(location, aad(entry.clientId), json.toString().toByteArray(Charsets.UTF_8))
    }

    @Synchronized fun remove(id: String) = ChatPrivateStorage.delete(file(id))

    data class Stored(val entry: PendingChatMessage, val auto: Boolean)
    data class Restored(val items: List<Stored>, val unreadable: Int)

    @Synchronized fun restore(): Restored {
        var unreadable = 0
        val items = directory.listFiles { f -> f.name.endsWith(".msg") }.orEmpty()
            .sortedBy { it.lastModified() }.mapNotNull { location ->
                try {
                    val id = location.name.removeSuffix(".msg")
                    if (!id.matches(idPattern)) return@mapNotNull null
                    val raw = ChatPrivateStorage.read(location, aad(id)) ?: return@mapNotNull null
                    val json = JSONObject(String(raw, Charsets.UTF_8))
                    if (json.getString("id") != id) throw IOException("Invalid queue entry.")
                    val path = json.getString("conversation")
                    if (!path.matches(Regex("/chat/(group|private(/[1-9][0-9]*)?)"))) throw IOException("Invalid conversation.")
                    val auto = json.optBoolean("auto", true)
                    Stored(PendingChatMessage(id, path, json.getString("body"),
                        if (json.isNull("name")) null else json.getString("name"),
                        if (json.isNull("bytes")) null else Base64.decode(json.getString("bytes"), Base64.NO_WRAP),
                        "failed", error = if (auto) "Queued. Will retry when connected." else "Not sent. Tap retry."), auto)
                } catch (_: Exception) { unreadable++; null }
            }
        return Restored(items, unreadable)
    }
}
