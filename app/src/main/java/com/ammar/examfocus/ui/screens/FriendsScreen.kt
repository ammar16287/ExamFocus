package com.ammar.examfocus.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammar.examfocus.data.BuddyCode
import com.ammar.examfocus.data.formatMinutes
import com.ammar.examfocus.ui.MainViewModel
import com.ammar.examfocus.ui.theme.StreakOrange
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private data class BoardRow(
    val name: String,
    val streak: Int,
    val todayMinutes: Int,
    val weekMinutes: Int,
    val sharedOn: LocalDate?,
    val isMe: Boolean,
)

@Composable
fun FriendsScreen(vm: MainViewModel) {
    val settingsState by vm.settings.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val s = settingsState ?: return
    val context = LocalContext.current

    var showAdd by remember { mutableStateOf(false) }
    var askName by remember { mutableStateOf(false) }
    var toRemove by remember { mutableStateOf<String?>(null) }

    fun share(name: String) {
        val msg = BuddyCode.shareMessage(name, stats)
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, msg)
        context.startActivity(Intent.createChooser(send, "Share your streak"))
    }

    val board = remember(friends, stats, s.displayName) {
        (friends.map { BoardRow(it.name, it.streak, it.todayMinutes, it.weekMinutes, it.sharedOn, false) } +
            BoardRow(s.displayName.ifBlank { "You" }, stats.streak, stats.todayMinutes, stats.weekMinutes, null, true))
            .sortedWith(compareByDescending<BoardRow> { it.streak }.thenByDescending { it.weekMinutes })
    }

    ScreenScaffold(title = "Study buddies", isTab = true) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SoftCard(color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        "Keep each other going",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Share your streak with friends on WhatsApp or any chat. When they share theirs back, " +
                            "tap their link (or paste the message here) to add them to your board. Share again any time to update.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { if (s.displayName.isBlank()) askName = true else share(s.displayName) }) {
                            Icon(Icons.Rounded.Share, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Share my streak")
                        }
                        FilledTonalButton(onClick = { showAdd = true }) {
                            Icon(Icons.Rounded.PersonAdd, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add")
                        }
                    }
                }
            }

            item { SectionTitle("Leaderboard") }

            if (friends.isEmpty()) {
                item {
                    SoftCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.Favorite, tint = StreakOrange)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                "No buddies yet. Share your streak with a classmate to get started — " +
                                    "studying is easier when someone's cheering you on.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            item {
                SoftCard {
                    board.forEachIndexed { i, row ->
                        if (i > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        LeaderRow(i + 1, row, onRemove = { toRemove = row.name })
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddBuddyDialog(
            onDismiss = { showAdd = false },
            onAdd = { text ->
                val f = BuddyCode.decode(text)
                if (f != null) {
                    vm.addFriend(f)
                    showAdd = false
                    true
                } else false
            }
        )
    }

    if (askName) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { askName = false },
            title = { Text("What should friends see?") },
            text = {
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(30) },
                    label = { Text("Your first name") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    vm.updateSettings { it.copy(displayName = name.trim()) }
                    askName = false
                    share(name.trim())
                }) { Text("Save & share") }
            },
            dismissButton = { TextButton(onClick = { askName = false }) { Text("Cancel") } }
        )
    }

    toRemove?.let { name ->
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text("Remove $name?") },
            text = { Text("They'll disappear from your leaderboard. You can add them again from a new share.") },
            confirmButton = {
                TextButton(onClick = { vm.removeFriend(name); toRemove = null }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { toRemove = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LeaderRow(rank: Int, row: BoardRow, onRemove: () -> Unit) {
    val medal = when (rank) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> "$rank" }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(medal, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(32.dp))
        Avatar(row.name, highlight = row.isMe)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (row.isMe) "${row.name} (you)" else row.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${formatMinutes(row.weekMinutes)} this week · ${updatedLabel(row)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text("🔥 ${row.streak}", style = MaterialTheme.typography.titleMedium)
        if (!row.isMe) {
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Delete, contentDescription = "Remove ${row.name}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun updatedLabel(row: BoardRow): String {
    if (row.isMe) return "${formatMinutes(row.todayMinutes)} today"
    val d = row.sharedOn ?: return ""
    return when (val days = ChronoUnit.DAYS.between(d, LocalDate.now())) {
        0L -> "${formatMinutes(row.todayMinutes)} today"
        1L -> "updated yesterday"
        else -> "updated $days days ago"
    }
}

@Composable
private fun AddBuddyDialog(onDismiss: () -> Unit, onAdd: (String) -> Boolean) {
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a study buddy") },
        text = {
            Column {
                Text(
                    "Paste the message your friend shared (it contains a code starting with EF1-).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = false },
                    label = { Text("Buddy code or message") },
                    isError = error,
                    supportingText = { if (error) Text("That doesn't look like a buddy code") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = { clipboard.getText()?.text?.let { text = it; error = false } }) {
                    Icon(Icons.Rounded.ContentPaste, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Paste from clipboard")
                }
            }
        },
        confirmButton = {
            TextButton(enabled = text.isNotBlank(), onClick = { if (!onAdd(text)) error = true }) { Text("Add buddy") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
