package com.ammar.examfocus.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammar.examfocus.data.ExamSeason
import com.ammar.examfocus.data.Stats
import com.ammar.examfocus.data.daysPhrase
import com.ammar.examfocus.data.formatMinutes
import com.ammar.examfocus.focus.Phase
import com.ammar.examfocus.focus.formatClock
import com.ammar.examfocus.ui.MainViewModel
import com.ammar.examfocus.ui.Routes
import com.ammar.examfocus.ui.theme.StreakOrange
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val tips = listOf(
    "Put your phone face-down and out of reach before you press start.",
    "Start with the topic you're avoiding — momentum is easier after the hard bit.",
    "Use breaks to move: a short walk beats scrolling every time.",
    "Write a one-line goal before each session, like “finish past paper Q3–5”.",
    "Sleep is when memories set. Late-night cramming costs more than it gives.",
    "Explain a topic out loud as if teaching a friend. Gaps show up fast.",
    "Drink water. Even mild dehydration makes focus harder.",
)

@Composable
fun HomeScreen(vm: MainViewModel, navigate: (String) -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val exams by vm.exams.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val timer by vm.timer.collectAsStateWithLifecycle()
    val s = settings ?: return
    val startFocus = rememberStartFocus()

    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val tip = remember { tips[LocalDate.now().dayOfYear % tips.size] }
    val dateLabel = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM")) }

    ScreenScaffold(
        title = "Focus Mode",
        isTab = true,
        actions = {
            IconButton(onClick = { navigate(Routes.HELP) }) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "How to use")
            }
            IconButton(onClick = { navigate(Routes.ABOUT) }) {
                Icon(Icons.Rounded.Info, contentDescription = "About")
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Text(
                    if (s.displayName.isBlank()) "$greeting 👋" else "$greeting, ${s.displayName} 👋",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // Running session banner
            AnimatedVisibility(timer.isRunning) {
                SoftCard(color = MaterialTheme.colorScheme.secondaryContainer, onClick = { navigate(Routes.FOCUS) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Timer, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                when {
                                    timer.paused -> "Session paused"
                                    timer.phase == Phase.BREAK -> "On a break"
                                    else -> "Focus session in progress"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                "${formatClock(timer.remainingSeconds)} left · tap to open",
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            HeroCard(stats, s.dailyGoalMinutes, timer.isRunning, onStart = {
                if (!timer.isRunning) startFocus()
                navigate(Routes.FOCUS)
            })

            // Exam countdown
            val next = ExamSeason.nextExam(exams)
            val season = ExamSeason.isActive(exams)
            SoftCard(onClick = { navigate(Routes.EXAMS) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(if (next != null) Icons.Rounded.Event else Icons.Rounded.School)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        if (next != null) {
                            Text("${next.subject} ${daysPhrase(next.daysLeft())}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (season) "Exam season is on — gentle check-ins are active"
                                else "Check-ins start ${ExamSeason.WINDOW_DAYS} days before your first exam",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text("Add your exam dates", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "See countdowns and switch on exam-season check-ins",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (next != null) {
                        val d = next.daysLeft()
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (d <= 0) "!" else d.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(if (d == 1L) "day" else "days", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            WeekCard(stats)

            // Buddies preview
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.EmojiEvents, tint = StreakOrange)
                    Spacer(Modifier.width(14.dp))
                    Text("Study buddies", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { navigate(Routes.FRIENDS) }) { Text("See all") }
                }
                Spacer(Modifier.height(8.dp))
                if (friends.isEmpty()) {
                    Text(
                        "Studying is easier together. Swap streaks with a friend and keep each other going.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = { navigate(Routes.FRIENDS) }) { Text("Add a study buddy") }
                } else {
                    val board = (friends.map { Triple(it.name, it.streak, false) } +
                        Triple(s.displayName.ifBlank { "You" }, stats.streak, true))
                        .sortedByDescending { it.second }
                        .take(3)
                    board.forEachIndexed { i, (name, streak, me) ->
                        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${i + 1}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(24.dp))
                            Avatar(name, highlight = me, size = 36)
                            Spacer(Modifier.width(12.dp))
                            Text(if (me) "$name (you)" else name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Text("🔥 $streak", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            // Tip of the day
            SoftCard(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Tip of the day", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(tip, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HeroCard(stats: Stats, goal: Int, running: Boolean, onStart: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    SoftCard(color = scheme.primary) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = StreakOrange, modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (stats.streak == 1) "1-day streak" else "${stats.streak}-day streak",
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onPrimary
                )
                Text(
                    if (stats.todaySessions > 0) "Today counts ✓ · best ${stats.bestStreak} days"
                    else if (stats.streak > 0) "Finish one session today to keep it"
                    else "Finish one session to start your streak",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onPrimary.copy(alpha = 0.85f)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(formatMinutes(stats.todayMinutes), style = MaterialTheme.typography.displaySmall, color = scheme.onPrimary)
            Spacer(Modifier.width(8.dp))
            Text(
                "of ${formatMinutes(goal)} today",
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onPrimary.copy(alpha = 0.85f),
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { (stats.todayMinutes.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp)),
            color = scheme.onPrimary,
            trackColor = scheme.onPrimary.copy(alpha = 0.25f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = scheme.onPrimary, contentColor = scheme.primary)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (running) "Open timer" else "Start focus session", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WeekCard(stats: Stats) {
    val max = (stats.last7.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)
    val today = LocalDate.now()
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("This week", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                formatMinutes(stats.weekMinutes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            stats.last7.forEach { day ->
                val isToday = day.date == today
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val frac = (day.minutes.toFloat() / max).coerceIn(0.04f, 1f)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(frac)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (day.minutes == 0) MaterialTheme.colorScheme.surfaceVariant
                                    else if (isToday) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                )
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
