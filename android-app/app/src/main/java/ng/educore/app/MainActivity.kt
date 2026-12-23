package ng.educore.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import ng.educore.app.core.designsystem.theme.EduCoreTheme
import ng.educore.app.ui.navigation.EduCoreAppShell
import ng.educore.app.ui.screens.LoginScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkTheme by remember { mutableStateOf(systemDark) }
            var signedInRole by remember { mutableStateOf<String?>(null) }
            var displayName by remember { mutableStateOf("Ibrahim Danjuma") }

            EduCoreTheme(darkTheme = darkTheme) {
                val role = signedInRole
                if (role == null) {
                    LoginScreen(
                        onSignedIn = { nextRole, nextName ->
                            signedInRole = nextRole
                            displayName = nextName
                        },
                    )
                } else {
                    EduCoreAppShell(
                        role = role,
                        displayName = displayName,
                        darkTheme = darkTheme,
                        onToggleTheme = { darkTheme = !darkTheme },
                        onSignOut = { signedInRole = null },
                    )
                }
            }
        }
    }
}
