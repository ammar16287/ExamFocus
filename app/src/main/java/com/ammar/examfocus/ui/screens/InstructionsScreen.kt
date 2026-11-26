package com.ammar.examfocus.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val steps = listOf(
    "Add your exams" to "Go to Settings → My exams and add each subject with its date. Home shows a countdown, and exam-season mode switches on 3 weeks before the first one.",
    "Choose apps to block" to "Open Focus → Blocked apps and tick the apps that distract you most. Grant “Usage access” and “Display over other apps” when asked — that's how Focus Mode notices them.",
    "Start a session" to "Pick a length (25 minutes is a great start) and tap Start focusing. The timer keeps running with your screen off and shows in your notifications.",
    "Stay with it" to "If you open a blocked app, a calm screen sends you back. Pause if you're interrupted. Ending early still counts your minutes for today.",
    "Take your break" to "When the session ends, a break starts automatically. Stand up, drink water, rest your eyes. Skip it if you're in the zone.",
    "Build your streak" to "Finish at least one full session a day to grow your streak. Your daily goal and weekly chart are on Home.",
    "Study with friends" to "On Buddies, tap Share my streak and send it to a friend. When they share theirs, tap the link or paste the message to add them. Share again to update.",
    "Make it yours" to "In Settings, switch between light, dark and system theme, pick an accent colour, and choose how often check-ins arrive (or turn them off).",
)

private val faqs = listOf(
    "Why doesn't blocking work?" to "Check both permissions on the Focus screen. Some phones (Xiaomi, Oppo, Vivo, Samsung) also need battery optimisation turned off for Focus Mode so the timer isn't stopped in the background.",
    "Does this read my messages or browsing?" to "No. Usage access only tells the app which app is on screen. Focus Mode checks it during focus sessions and nothing leaves your phone.",
    "Do my friends see my data automatically?" to "No. There are no accounts or servers. Friends only see what you choose to share, at the moment you share it.",
    "Why didn't I get a check-in?" to "Check-ins only arrive when an exam is within 3 weeks, outside 10 PM – 8 AM, and not during a session. Android may also delay them a little to save battery.",
    "What counts for my streak?" to "Any day with at least one completed focus session. Ending a session early adds your minutes but doesn't count as completed.",
)

@Composable
fun InstructionsScreen(onBack: () -> Unit) {
    ScreenScaffold(title = "How to use", isTab = false, onBack = onBack) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Eight steps to a calmer exam week.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            steps.forEachIndexed { i, (title, body) ->
                SoftCard {
                    Row {
                        Box(
                            Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${i + 1}", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            SectionTitle("Questions")
            faqs.forEach { (q, a) -> FaqItem(q, a) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FaqItem(question: String, answer: String) {
    var open by remember { mutableStateOf(false) }
    SoftCard(modifier = Modifier.animateContentSize(), onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(question, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            Text(answer, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
