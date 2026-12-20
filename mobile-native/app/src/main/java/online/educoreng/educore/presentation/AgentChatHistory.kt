package online.educoreng.educore.presentation

import org.json.JSONArray
import org.json.JSONObject

internal data class PendingChatMessage(
    val clientId: String,
    val conversation: String,
    val body: String,
    val attachmentName: String? = null,
    val bytes: ByteArray? = null,
    val state: String = "sending",
    val error: String = "",
)

/** Existing cursor is retained when polling or appending a send acknowledgement. */
internal fun mergeChatHistory(current: JSONObject, incoming: JSONObject, olderPage: Boolean = false): JSONObject {
    val items = sortedMapOf<Long, JSONObject>()
    fun add(array: JSONArray?) {
        if (array == null) return
        for (i in 0 until array.length()) {
            val row = array.optJSONObject(i) ?: continue
            val id = row.optLong("id", -1)
            if (id > 0) {
                // Keep emitted snapshots independent so Compose can observe updates.
                // Never mutate JSONObject instances shared with a rendered snapshot.
                items[id] = JSONObject(row.toString())
            }
        }
    }
    add(current.optJSONArray("items"))

    // Receipt changes arrive in the incremental response without new messages.
    fun applyStatuses(source: JSONObject?) {
        val statuses = source?.optJSONArray("statuses") ?: return
        for (i in 0 until statuses.length()) {
            val status = statuses.optJSONObject(i) ?: continue
            val id = status.optLong("id", -1)
            val item = items[id] ?: continue
            if (status.has("status")) item.put("status", status.optString("status"))
            if (status.has("recipient_count")) item.put("recipient_count", status.optInt("recipient_count"))
            if (status.has("delivered_count")) item.put("delivered_count", status.optInt("delivered_count"))
            if (status.has("read_count")) item.put("read_count", status.optInt("read_count"))
        }
    }
    // Cached summaries may predate a freshly fetched page. Apply them first,
    // then the authoritative incoming rows and incremental status changes.
    applyStatuses(current)
    add(incoming.optJSONArray("items"))
    applyStatuses(incoming)

    val result = JSONObject()
    result.put("items", JSONArray(items.values.toList()))
    val cursorSource = if (olderPage) incoming else current
    result.put("older", cursorSource.opt("older") ?: JSONObject.NULL)
    val unreadSource = if (olderPage) current else incoming
    (unreadSource.optJSONObject("unread") ?: current.optJSONObject("unread"))?.let {
        result.put("unread", JSONObject(it.toString()))
    }
    // Do not carry a stale status list into a later append or page refresh.
    incoming.optJSONArray("statuses")?.let {
        result.put("statuses", JSONArray(it.toString()))
    }
    return result
}

internal fun appendChatMessage(current: JSONObject, item: JSONObject): JSONObject =
    mergeChatHistory(current, JSONObject().put("items", JSONArray().put(item)))

internal fun latestChatId(data: JSONObject): Long =
    data.optJSONArray("items")?.let { rows ->
        (0 until rows.length()).maxOfOrNull { rows.optJSONObject(it)?.optLong("id", 0) ?: 0L }
    } ?: 0L

/**
 * Incoming messages still needing a recipient-specific receipt acknowledgement.
 * Own messages and untracked legacy messages are never included.
 */
internal fun pendingReceiptIds(data: JSONObject, state: String): List<Long> {
    val rows = data.optJSONArray("items") ?: return emptyList()
    val ids = mutableListOf<Long>()
    for (i in 0 until rows.length()) {
        val row = rows.optJSONObject(i) ?: continue
        if (row.optBoolean("mine", false)) continue
        if (!row.optBoolean("receipt_tracked", false)) continue
        val current = row.optString("receipt_state")
        val needed = if (state == "delivered") current == "pending"
        else state == "read" && (current == "pending" || current == "delivered")
        if (!needed) continue
        val id = row.optLong("id", -1)
        if (id > 0) ids += id
    }
    return ids.distinct()
}

/** Mark local incoming receipts after the server accepted an acknowledgement. */
internal fun applyLocalReceiptState(data: JSONObject, ids: Collection<Long>, state: String): Boolean {
    if (ids.isEmpty()) return false
    val wanted = ids.toSet()
    val rows = data.optJSONArray("items") ?: return false
    var changed = false
    for (i in 0 until rows.length()) {
        val row = rows.optJSONObject(i) ?: continue
        if (row.optLong("id", -1) !in wanted) continue
        val current = row.optString("receipt_state")
        if (current == "read") continue
        if (state == "delivered" && current == "delivered") continue
        row.put("receipt_state", state)
        changed = true
    }
    return changed
}
