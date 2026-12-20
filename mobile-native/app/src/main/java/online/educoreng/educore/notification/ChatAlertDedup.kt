package online.educoreng.educore.notification

import android.content.Context

internal fun chatNotificationGroup(type: String?, id: String?): String =
    "educoreng.chat:" + (type ?: "unknown") + ":" + (id ?: "all")

// Persist only stable non-content message IDs. Suppress retransmissions even
// after a child notification was dismissed. Bounded retention limits disk use.
internal object ChatAlertDedup {
    private const val MAX = 1000
    private const val RETENTION = 48L * 60 * 60 * 1000
    private fun prefs(context: Context) = context.getSharedPreferences("educoreng-chat-alerts", Context.MODE_PRIVATE)
    private fun key(tag: String) = chatHash(tag)

    @Synchronized fun seen(context: Context, tag: String): Boolean {
        val whenPosted = prefs(context).getLong(key(tag), 0)
        val now = System.currentTimeMillis()
        return whenPosted > 0 && now - whenPosted in 0L..RETENTION
    }

    @Synchronized fun record(context: Context, tag: String) {
        val preferences = prefs(context)
        val now = System.currentTimeMillis()
        val current = preferences.all.entries
            .mapNotNull { (k, value) -> (value as? Long)?.let { k to it } }
            .filter { now - it.second in 0L..RETENTION }
            .sortedByDescending { it.second }.take(MAX - 1)
        // One atomic preference transaction. It contains no chat text.
        val editor = preferences.edit().clear()
        current.forEach { (k, time) -> editor.putLong(k, time) }
        editor.putLong(key(tag), now).commit()
    }

    @Synchronized fun clear(context: Context) { prefs(context).edit().clear().commit() }
}
