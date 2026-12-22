package online.educoreng.educore

import android.content.Intent
import android.os.Bundle
import online.educoreng.educore.notification.SchoolPush
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import online.educoreng.educore.presentation.EduCoreFoundationApp
import online.educoreng.educore.notification.NotificationDeepLinkParser
import online.educoreng.educore.notification.NotificationDeepLinkStore

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleNotification(intent)
        enableEdgeToEdge()
        setContent { EduCoreFoundationApp() }
    }

    private fun handleNotification(intent: Intent?) {
        intent?.getStringExtra(SchoolPush.RECIPIENT)?.let { recipient ->
            if (!SchoolPush.matches(SchoolPush.active(this), recipient)) return
        }
        val target = NotificationDeepLinkParser.parse(intent) ?: return
        if (target.type == "app_update") {
            if ((target.id?.toLongOrNull() ?: 0L) > BuildConfig.VERSION_CODE.toLong()) {
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://educoreng.online/download/app"))) }
                    .onFailure { Toast.makeText(this, "Open educoreng.online to download the update.", Toast.LENGTH_LONG).show() }
            }
            return
        }
        NotificationDeepLinkStore.publish(target)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotification(intent)
    }
}

