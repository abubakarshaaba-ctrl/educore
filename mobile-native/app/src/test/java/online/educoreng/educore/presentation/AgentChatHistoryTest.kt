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
}
