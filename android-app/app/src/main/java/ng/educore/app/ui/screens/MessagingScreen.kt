package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow

private data class MessageNote(val title: String, val body: String, val meta: String)

@Composable
fun MessagingScreen() {
    var draft by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(
            MessageNote("1st Term Mid-Term Break", "Classes pause Thu 23 Oct and resume Mon 27 Oct.", "School Admin · 12 Oct"),
            MessageNote("CA 1 Score Entry Deadline", "Please finalize continuous assessment scores by Friday 5:00 PM.", "VP Academics · 09 Oct"),
            MessageNote("CBT Mock Rehearsal", "SSS 3 arms complete ICT lab rehearsals next week.", "ICT Coordinator · 05 Oct"),
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Inbox & notices", style = MaterialTheme.typography.titleLarge)

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                EduCoreCard {
                    messages.forEachIndexed { idx, msg ->
                        HairlineListRow(
                            title = msg.title,
                            subtitle = "${msg.body}\n${msg.meta}",
                            showDivider = idx != messages.lastIndex,
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Send a notice or reply…") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) {
                        messages.add(0, MessageNote("New message", text, "You · Just now"))
                        draft = ""
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(54.dp),
            ) {
                Text("Send")
            }
        }
    }
}
