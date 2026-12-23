package ng.educore.app.core.network

import android.content.Context

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("educore_session_prefs", Context.MODE_PRIVATE)

    var token: String?
        get() = prefs.getString(KEY_TOKEN, null)
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_TOKEN) else putString(KEY_TOKEN, value)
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

    fun clearAuth() {
        prefs.edit().remove(KEY_TOKEN).apply()
    }

    companion object {
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_DARK = "dark_theme"
        private const val KEY_CLOCK_IN = "clocked_in_at"
        private const val KEY_FCM_TOKEN = "fcm_token"
    }
}
