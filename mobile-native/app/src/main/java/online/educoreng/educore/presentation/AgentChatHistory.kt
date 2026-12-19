package online.educoreng.educore.presentation

import org.json.JSONArray
import org.json.JSONObject

/** Existing cursor is retained when polling or appending a send acknowledgement. */
internal fun mergeChatHistory(current: JSONObject, incoming: JSONObject, olderPage: Boolean = false): JSONObject {
    val items = sortedMapOf<Long, JSONObject>()
    fun add(array: JSONArray?) {
        if (array == null) return
        for (i in 0 until array.length()) {
            val row = array.optJSONObject(i) ?: continue
            val id = row.optLong("id", -1)
            if (id > 0) items[id] = row
        }
    }
    add(current.optJSONArray("items"))
    add(incoming.optJSONArray("items"))
    val result = JSONObject()
    result.put("items", JSONArray(items.values.toList()))
    val cursorSource = if (olderPage) incoming else current
    result.put("older", cursorSource.opt("older") ?: JSONObject.NULL)
    return result
}

internal fun appendChatMessage(current: JSONObject, item: JSONObject): JSONObject =
    mergeChatHistory(current, JSONObject().put("items", JSONArray().put(item)))

internal fun latestChatId(data: JSONObject): Long =
    data.optJSONArray("items")?.let { rows ->
        (0 until rows.length()).maxOfOrNull { rows.optJSONObject(it)?.optLong("id", 0) ?: 0L }
    } ?: 0L
