package ng.educore.app.core.network

import android.content.Context
import org.json.JSONArray

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("educore_session_prefs", Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_TOKEN) else putString(KEY_TOKEN, value)
            }.apply()
        }

    var authMode: String
        get() = prefs.getString(KEY_AUTH_MODE, MODE_API_V1) ?: MODE_API_V1
        set(value) {
            prefs.edit().putString(KEY_AUTH_MODE, value).apply()
        }

    var agentCsrf: String?
        get() = prefs.getString(KEY_AGENT_CSRF, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_AGENT_CSRF) else putString(KEY_AGENT_CSRF, value)
            }.apply()
        }

    var agentEmail: String?
        get() = prefs.getString(KEY_AGENT_EMAIL, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_AGENT_EMAIL) else putString(KEY_AGENT_EMAIL, value)
            }.apply()
        }

    var darkTheme: Boolean?
        get() = if (prefs.contains(KEY_DARK)) prefs.getBoolean(KEY_DARK, false) else null
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_DARK) else putBoolean(KEY_DARK, value)
            }.apply()
        }

    var clockedInAt: String?
        get() = prefs.getString(KEY_CLOCK_IN, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_CLOCK_IN) else putString(KEY_CLOCK_IN, value)
            }.apply()
        }

    var fcmToken: String?
        get() = prefs.getString(KEY_FCM_TOKEN, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_FCM_TOKEN) else putString(KEY_FCM_TOKEN, value)
            }.apply()
        }

    var lastPortalRole: String?
        get() = prefs.getString(KEY_LAST_PORTAL_ROLE, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_LAST_PORTAL_ROLE) else putString(KEY_LAST_PORTAL_ROLE, value)
            }.apply()
        }

    var pendingFeeReference: String?
        get() = prefs.getString(KEY_PENDING_FEE_REF, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_PENDING_FEE_REF) else putString(KEY_PENDING_FEE_REF, value)
            }.apply()
        }

    var pendingFeeInvoiceId: Int
        get() = prefs.getInt(KEY_PENDING_FEE_INV_ID, 0)
        set(value) {
            prefs.edit().apply {
                if (value <= 0) remove(KEY_PENDING_FEE_INV_ID) else putInt(KEY_PENDING_FEE_INV_ID, value)
            }.apply()
        }

    var pendingSubReference: String?
        get() = prefs.getString(KEY_PENDING_SUB_REF, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_PENDING_SUB_REF) else putString(KEY_PENDING_SUB_REF, value)
            }.apply()
        }

    var pendingSubInvoiceId: Int
        get() = prefs.getInt(KEY_PENDING_SUB_INV_ID, 0)
        set(value) {
            prefs.edit().apply {
                if (value <= 0) remove(KEY_PENDING_SUB_INV_ID) else putInt(KEY_PENDING_SUB_INV_ID, value)
            }.apply()
        }

    fun saveCookies(host: String, serializedJson: String) {
        prefs.edit().putString("$KEY_COOKIES_PREFIX$host", serializedJson).apply()
    }

    fun loadCookies(host: String): JSONArray {
        val raw = prefs.getString("$KEY_COOKIES_PREFIX$host", null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
    }

    fun getReadNoticeIds(userKey: String): Set<Int> {
        return prefs.getStringSet("$KEY_READ_NOTICES_PREFIX$userKey", emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    fun markNoticeIdsRead(userKey: String, ids: Collection<Int>) {
        if (ids.isEmpty()) return
        val existing = getReadNoticeIds(userKey).toMutableSet()
        existing.addAll(ids)
        prefs.edit().putStringSet(
            "$KEY_READ_NOTICES_PREFIX$userKey",
            existing.map { it.toString() }.toSet(),
        ).apply()
    }

    fun getReadMessageIds(userKey: String): Set<Int> {
        return prefs.getStringSet("$KEY_READ_MESSAGES_PREFIX$userKey", emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet()
            ?: emptySet()
    }

    fun markMessageIdsRead(userKey: String, ids: Collection<Int>) {
        if (ids.isEmpty()) return
        val existing = getReadMessageIds(userKey).toMutableSet()
        existing.addAll(ids)
        prefs.edit().putStringSet(
            "$KEY_READ_MESSAGES_PREFIX$userKey",
            existing.map { it.toString() }.toSet(),
        ).apply()
    }

    fun getStaffChatPin(userKey: String): Int = prefs.getInt("$KEY_STAFF_CHAT_PIN_PREFIX$userKey", -1)

    fun setStaffChatPin(userKey: String, messageId: Int) {
        prefs.edit().apply {
            if (messageId <= 0) remove("$KEY_STAFF_CHAT_PIN_PREFIX$userKey")
            else putInt("$KEY_STAFF_CHAT_PIN_PREFIX$userKey", messageId)
        }.apply()
    }

    fun getStaffChatReactions(userKey: String): String {
        return prefs.getString("$KEY_STAFF_CHAT_REACT_PREFIX$userKey", "").orEmpty()
    }

    fun saveStaffChatReactions(userKey: String, serialized: String) {
        prefs.edit().putString("$KEY_STAFF_CHAT_REACT_PREFIX$userKey", serialized).apply()
    }

    var dismissedUpdateVersionCode: Int
        get() = prefs.getInt(KEY_DISMISSED_UPDATE_CODE, 0)
        set(value) {
            prefs.edit().putInt(KEY_DISMISSED_UPDATE_CODE, value).apply()
        }

    fun loadOfflineDraftsJson(): JSONArray {
        val raw = prefs.getString(KEY_OFFLINE_DRAFTS, null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
    }

    fun saveOfflineDraftsJson(serialized: String) {
        prefs.edit().putString(KEY_OFFLINE_DRAFTS, serialized).apply()
    }

    fun hasSeededAlerts(userKey: String): Boolean {
        return prefs.getBoolean("$KEY_ALERTS_SEEDED_PREFIX$userKey", false)
    }

    fun setSeededAlerts(userKey: String) {
        prefs.edit().putBoolean("$KEY_ALERTS_SEEDED_PREFIX$userKey", true).apply()
    }

    fun getAlertSeenKeys(userKey: String): Set<String> {
        return prefs.getStringSet("$KEY_ALERTS_SEEN_PREFIX$userKey", emptySet())?.toSet() ?: emptySet()
    }

    fun markAlertSeenKeys(userKey: String, keys: Collection<String>) {
        if (keys.isEmpty()) return
        val existing = getAlertSeenKeys(userKey).toMutableSet()
        existing.addAll(keys)
        // Bound stored keys to avoid unbounded SharedPreferences growth
        val trimmed = if (existing.size > 400) existing.toList().takeLast(400).toSet() else existing
        prefs.edit().putStringSet("$KEY_ALERTS_SEEN_PREFIX$userKey", trimmed).apply()
    }

    var timetableRemindersEnabled: Boolean
        get() = prefs.getBoolean(KEY_TIMETABLE_REMINDERS, false)
        set(value) {
            prefs.edit().putBoolean(KEY_TIMETABLE_REMINDERS, value).apply()
        }

    fun saveOfflineSnapshot(json: String) {
        prefs.edit().putString(KEY_OFFLINE_SNAPSHOT, json).apply()
    }

    fun loadOfflineSnapshot(): String? = prefs.getString(KEY_OFFLINE_SNAPSHOT, null)

    fun clearOfflineSnapshot() {
        prefs.edit().remove(KEY_OFFLINE_SNAPSHOT).apply()
    }

    fun loadHealthVisitsJson(userKey: String): String {
        return prefs.getString("$KEY_HEALTH_VISITS_PREFIX$userKey", "[]") ?: "[]"
    }

    fun saveHealthVisitsJson(userKey: String, serialized: String) {
        prefs.edit().putString("$KEY_HEALTH_VISITS_PREFIX$userKey", serialized).apply()
    }

    fun clearAuth() {
        val editor = prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_AUTH_MODE)
            .remove(KEY_AGENT_CSRF)
            .remove(KEY_AGENT_EMAIL)
            .remove(KEY_LAST_PORTAL_ROLE)
            .remove(KEY_PENDING_FEE_REF)
            .remove(KEY_PENDING_FEE_INV_ID)
            .remove(KEY_PENDING_SUB_REF)
            .remove(KEY_PENDING_SUB_INV_ID)
            .remove(KEY_OFFLINE_SNAPSHOT)
        prefs.all.keys
            .filter {
                it.startsWith(KEY_COOKIES_PREFIX) ||
                    it.startsWith(KEY_READ_NOTICES_PREFIX) ||
                    it.startsWith(KEY_READ_MESSAGES_PREFIX)
            }
            .forEach { editor.remove(it) }
        editor.apply()
    }

    companion object {
        const val MODE_API_V1 = "api_v1"
        const val MODE_AGENT = "agent"

        private const val KEY_TOKEN = "auth_token"
        private const val KEY_AUTH_MODE = "auth_mode"
        private const val KEY_AGENT_CSRF = "agent_csrf"
        private const val KEY_AGENT_EMAIL = "agent_email"
        private const val KEY_LAST_PORTAL_ROLE = "last_portal_role"
        private const val KEY_DARK = "dark_theme"
        private const val KEY_CLOCK_IN = "clocked_in_at"
        private const val KEY_FCM_TOKEN = "fcm_token"
        private const val KEY_PENDING_FEE_REF = "pending_fee_ref"
        private const val KEY_PENDING_FEE_INV_ID = "pending_fee_inv_id"
        private const val KEY_PENDING_SUB_REF = "pending_sub_ref"
        private const val KEY_PENDING_SUB_INV_ID = "pending_sub_inv_id"
        private const val KEY_COOKIES_PREFIX = "cookies_"
        private const val KEY_READ_NOTICES_PREFIX = "read_notices_"
        private const val KEY_READ_MESSAGES_PREFIX = "read_messages_"
        private const val KEY_STAFF_CHAT_PIN_PREFIX = "staff_chat_pin_"
        private const val KEY_STAFF_CHAT_REACT_PREFIX = "staff_chat_react_"
        private const val KEY_DISMISSED_UPDATE_CODE = "dismissed_update_code"
        private const val KEY_OFFLINE_DRAFTS = "offline_drafts_json"
        private const val KEY_ALERTS_SEEDED_PREFIX = "alerts_seeded_"
        private const val KEY_ALERTS_SEEN_PREFIX = "alerts_seen_"
        private const val KEY_TIMETABLE_REMINDERS = "timetable_reminders_enabled"
        private const val KEY_OFFLINE_SNAPSHOT = "offline_workspace_snapshot"
        private const val KEY_HEALTH_VISITS_PREFIX = "health_office_visits_"
    }
}
