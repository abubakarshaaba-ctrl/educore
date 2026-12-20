package online.educoreng.educore.presentation

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentChatHistoryTest {
    private fun message(id: Long, mine: Boolean, status: String = "sent",
                        receiptTracked: Boolean = true, receiptState: String? = null): JSONObject =
        JSONObject()
            .put("id", id)
            .put("mine", mine)
            .put("status", status)
            .put("receipt_tracked", receiptTracked)
            .put("receipt_state", receiptState ?: JSONObject.NULL)

    @Test
    fun `incremental receipt statuses update existing own messages`() {
        val current = JSONObject().put("items", org.json.JSONArray().put(message(10L, true, "sent")))
        val incoming = JSONObject()
            .put("items", org.json.JSONArray())
            .put("statuses", org.json.JSONArray().put(JSONObject()
                .put("id", 10L).put("status", "read").put("delivered_count", 2)
                .put("read_count", 2).put("recipient_count", 2)))
        val merged = mergeChatHistory(current, incoming)
        val item = merged.getJSONArray("items").getJSONObject(0)
        assertEquals("read", item.getString("status"))
        assertEquals(2, item.getInt("read_count"))
        assertEquals(10L, latestChatId(merged))
    }

    @Test
    fun `status only poll creates a new snapshot without mutating rendered messages`() {
        val original = message(10L, true, "sent")
        val current = JSONObject().put("items", org.json.JSONArray().put(original))
        val update = JSONObject().put("statuses", org.json.JSONArray().put(JSONObject()
            .put("id", 10L).put("status", "read")))
        val result = mergeChatHistory(current, update)
        val row = result.getJSONArray("items").getJSONObject(0)
        assertEquals("sent", original.getString("status"))
        assertEquals("read", row.getString("status"))
        assertTrue(row !== original)
    }

    @Test
    fun `fresh message row wins over an older cached summary and stays read on subsequent append`() {
        val current = JSONObject().put("items", org.json.JSONArray().put(message(10L, true, "sent")))
            .put("statuses", org.json.JSONArray().put(JSONObject().put("id", 10L).put("status", "sent")))
        val fresh = JSONObject().put("items", org.json.JSONArray().put(message(10L, true, "read")))
        val reopened = mergeChatHistory(current, fresh)
        assertEquals("read", reopened.getJSONArray("items").getJSONObject(0).getString("status"))
        assertEquals("read", fresh.getJSONArray("items").getJSONObject(0).getString("status"))
        val later = appendChatMessage(reopened, message(11L, true, "sent"))
        assertEquals("read", later.getJSONArray("items").getJSONObject(0).getString("status"))
    }

    @Test
    fun `incoming receipt ids exclude own legacy and already read messages`() {
        val data = JSONObject().put("items", org.json.JSONArray()
            .put(message(1L, false, receiptTracked = true, receiptState = "pending"))
            .put(message(2L, false, receiptTracked = true, receiptState = "delivered"))
            .put(message(3L, false, receiptTracked = true, receiptState = "read"))
            .put(message(4L, true, receiptTracked = true))
            .put(message(5L, false, receiptTracked = false)))
        assertEquals(listOf(1L), pendingReceiptIds(data, "delivered"))
        assertEquals(listOf(1L, 2L), pendingReceiptIds(data, "read"))
        assertTrue(applyLocalReceiptState(data, listOf(1L, 2L), "delivered"))
        assertEquals(listOf(1L, 2L), pendingReceiptIds(data, "read"))
        assertTrue(applyLocalReceiptState(data, listOf(1L), "delivered").not())
        assertEquals(listOf(1L, 2L), pendingReceiptIds(data, "read"))
        assertTrue(applyLocalReceiptState(data, listOf(1L, 2L), "read"))
        assertFalse(applyLocalReceiptState(data, listOf(1L, 2L), "delivered"))
        assertEquals("read", data.getJSONArray("items").getJSONObject(0).getString("receipt_state"))
    }

    @Test
    fun `receipt endpoints follow private and group conversation paths`() {
        assertEquals("/chat/group/receipts", agentChatReceiptPath("/chat/group"))
        assertEquals("/chat/private/receipts", agentChatReceiptPath("/chat/private"))
        assertEquals("/chat/private/receipts/42", agentChatReceiptPath("/chat/private/42"))
    }

    @Test
    fun `incoming message before an optimistic send is merged without duplication`() {
        val original = JSONObject().put("items", org.json.JSONArray().put(message(10L, true)))
        val optimistic = appendChatMessage(original, message(12L, true))
        val catchup = JSONObject().put("items", org.json.JSONArray()
            .put(message(11L, false, receiptState = "pending")).put(message(12L, true)))
        val merged = mergeChatHistory(optimistic, catchup).getJSONArray("items")
        assertEquals(listOf(10L, 11L, 12L), (0 until merged.length()).map { merged.getJSONObject(it).getLong("id") })
    }

    @Test
    fun `push refresh revision changes for each chat alert without navigation`() {
        val signal = online.educoreng.educore.notification.ChatRefreshSignal
        val before = signal.revision.value
        signal.publish()
        signal.publish()
        assertEquals(before + 2, signal.revision.value)
    }
}
