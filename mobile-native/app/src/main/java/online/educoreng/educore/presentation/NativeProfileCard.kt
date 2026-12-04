package online.educoreng.educore.presentation

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import online.educoreng.educore.core.network.EduCoreApi
import online.educoreng.educore.core.network.dto.SelfProfileDto
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import online.educoreng.educore.core.designsystem.component.EduCoreDashboardCard
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import online.educoreng.educore.core.model.SessionSnapshot

@HiltViewModel
class NativeProfileViewModel @Inject constructor(private val api: EduCoreApi) : ViewModel() {
    suspend fun load() = api.selfProfile().profile
}

@Composable
internal fun NativeProfileCard(
    session: SessionSnapshot,
    photo: ByteArray?,
    vm: NativeProfileViewModel = hiltViewModel(),
) {
    var liveProfile by remember(session.school.id, session.user.id) { mutableStateOf<SelfProfileDto?>(null) }
    var requestFailed by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(session.school.id, session.user.id, retry) {
        requestFailed = false
        try {
            liveProfile = vm.load().takeIf { it.id == session.user.id }
            requestFailed = liveProfile == null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            requestFailed = true
        }
    }
    val avatar = remember(photo) {
        photo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    val user = session.user
    val name = liveProfile?.name ?: user.name
    val initials = remember(name) {
        name.trim().split(Regex("""\s+""")).filter(String::isNotEmpty)
            .take(2).map { it.first().uppercaseChar() }.joinToString("")
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = EduCoreColors.Navy900,
            contentColor = Color.White,
        ) {
            Row(
                Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (avatar != null) {
                    Image(avatar, null, Modifier.size(54.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                } else {
                    Surface(shape = CircleShape, color = EduCoreColors.Gold400, contentColor = EduCoreColors.Navy900) {
                        Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                            Text(initials, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(name, style = MaterialTheme.typography.headlineSmall)
                    Text(liveProfile?.role ?: user.roleLabel, color = EduCoreColors.Gold100, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        EduCoreDashboardCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Account details", style = MaterialTheme.typography.titleLarge)
                listOf(
                    "School" to session.school.name,
                    "Email" to (liveProfile?.email ?: user.email),
                    "Staff ID" to (liveProfile?.staffId ?: user.staffId),
                    "Phone" to liveProfile?.phone,
                    "Address" to liveProfile?.address,
                )
                    .forEach { (label, value) ->
                        value?.takeIf(String::isNotBlank)?.let {
                            Column {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(it, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                if (requestFailed) {
                    Text(
                        "Showing the account details saved at sign-in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { retry++ }) { Text("Refresh profile") }
                }
            }
        }
    }
}
