package online.educoreng.educore

import android.app.Application
import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class EduCoreApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        subscribeToReleaseUpdates()
    }
}

internal fun subscribeToReleaseUpdates() {
    runCatching {
        FirebaseMessaging.getInstance().subscribeToTopic("educore_app_updates")
            .addOnFailureListener { Log.w("EduCorePush", "App update subscription will be retried on next launch.") }
    }.onFailure { Log.w("EduCorePush", "Firebase messaging unavailable.") }
}
