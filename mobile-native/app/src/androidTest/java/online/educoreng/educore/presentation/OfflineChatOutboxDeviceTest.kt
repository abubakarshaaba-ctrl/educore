package online.educoreng.educore.presentation

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import online.educoreng.educore.notification.ChatAlertDedup
import online.educoreng.educore.notification.chatHash
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineChatOutboxDeviceTest {
    @Test
    fun encryptedQueueRestoresSameMessageIdAndAttachmentOnlyForOwningAccount() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val account = "agent:test-" + UUID.randomUUID()
        val other = "admin:test-" + UUID.randomUUID()
        val id = UUID.randomUUID().toString()
        val bytes = byteArrayOf(1, 2, 3, 4)
        val original = PendingChatMessage(id, "/chat/private", "unique-confidential-body-$id", "photo.jpg", bytes)
        val queue = OfflineChatOutbox(context, account)
        try {
            queue.save(original)
            val restored = OfflineChatOutbox(context, account).restore().items.single()
            assertTrue(restored.auto)
            assertEquals(id, restored.entry.clientId)
            assertEquals(original.body, restored.entry.body)
            assertArrayEquals(bytes, restored.entry.bytes)
            assertTrue(OfflineChatOutbox(context, other).restore().items.isEmpty())
            val encrypted = File(context.noBackupFilesDir, "agent-outbox/${chatHash(account)}/$id.msg")
            assertTrue(encrypted.exists())
            assertFalse(String(encrypted.readBytes(), Charsets.ISO_8859_1).contains(original.body))
            queue.save(original, autoRetry = false)
            assertFalse(OfflineChatOutbox(context, account).restore().items.single().auto)
        } finally {
            queue.remove(id)
        }
        assertTrue(queue.restore().items.isEmpty())
    }

    @Test
    fun duplicateNotificationTagIsRememberedWithoutSavingMessageContent() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val tag = "test-chat-" + UUID.randomUUID()
        assertFalse(ChatAlertDedup.seen(context, tag))
        ChatAlertDedup.record(context, tag)
        assertTrue(ChatAlertDedup.seen(context, tag))
    }
}
