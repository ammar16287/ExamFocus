@file:OptIn(ExperimentalLayoutApi::class)

package com.ammar.examfocus.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammar.examfocus.data.formatMinutes
import com.ammar.examfocus.focus.AppBlocker
import com.ammar.examfocus.focus.FocusTimer
import com.ammar.examfocus.focus.Phase
import com.ammar.examfocus.focus.formatClock
import com.ammar.examfocus.ui.MainViewModel
import com.ammar.examfocus.ui.Routes
import com.ammar.examfocus.ui.theme.StreakOrange

@Composable
fun FocusScreen(vm: MainViewModel, navigate: (String) -> Unit) {
    val settingsState by vm.settings.collectAsStateWithLifecycle()
    val timer by vm.timer.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val s = settingsState ?: return
    val context = LocalContext.current
    val startFocus = rememberStartFocus()
    var confirmStop by remember { mutableStateOf(false) }

    // Re-check permissions whenever the user comes back from system settings.
    var hasUsage by remember { mutableStateOf(AppBlocker.hasUsageAccess(context)) }
    var hasOverlay by remember { mutableStateOf(AppBlocker.canShowOverApps(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasUsage = AppBlocker.hasUsageAccess(context)
        hasOverlay = AppBlocker.canShowOverApps(context)
    }

    val idleSeconds = s.focusMinutes * 60
    val remaining = if (timer.isRunning) timer.remainingSeconds else idleSeconds
    val progress by animateFloatAsState(
        targetValue = if (timer.isRunning) timer.progress else 0f,
        animationSpec = tween(600),
        label = "ring"
    )
    val ringColor = if (timer.phase == Phase.BREAK) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    ScreenScaffold(title = "Focus", isTab = true) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            // ---- Timer ring ----
            Box(Modifier.size(280.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 22.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                        topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke)
                    )
                    drawArc(
                        color = ringColor, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false,
                        topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        when {
                            !timer.isRunning -> "READY"
                            timer.paused -> "PAUSED"
                            timer.phase == Phase.FOCUS -> "FOCUS"
                            else -> "BREAK"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = ringColor,
                        letterSpacing = 3.sp
                    )
                    Text(
                        formatClock(remaining),
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        when {
                            !timer.isRunning -> "${s.focusMinutes} min focus · ${s.breakMinutes} min break"
                            timer.phase == Phase.FOCUS -> "Stay with it — one thing at a time"
                            else -> "Stretch, sip water, rest your eyes"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ---- Controls ----
            if (!timer.isRunning) {
                Button(
                    onClick = startFocus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Start focusing")
                }
                Text("Session length", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 25, 45, 60, 90).forEach { m ->
                        FilterChip(
                            selected = s.focusMinutes == m,
                            onClick = { vm.updateSettings { it.copy(focusMinutes = m) } },
                            label = { Text("$m min") }
                        )
                    }
                }
                Text("Break length", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15, 20).forEach { m ->
                        FilterChip(
                            selected = s.breakMinutes == m,
                            onClick = { vm.updateSettings { it.copy(breakMinutes = m) } },
                            label = { Text("$m min") }
                        )
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (timer.paused) {
                        Button(onClick = { FocusTimer.resume(context) }, modifier = Modifier.weight(1f).height(56.dp)) {
                            Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Resume")
                        }
                    } else {
                        FilledTonalButton(onClick = { FocusTimer.pause(context) }, modifier = Modifier.weight(1f).height(56.dp)) {
                            Icon(Icons.Rounded.Pause, null); Spacer(Modifier.width(6.dp)); Text("Pause")
                        }
                    }
                    if (timer.phase == Phase.BREAK) {
                        OutlinedButton(onClick = { FocusTimer.skipBreak(context) }, modifier = Modifier.weight(1f).height(56.dp)) {
                            Icon(Icons.Rounded.SkipNext, null); Spacer(Modifier.width(6.dp)); Text("Skip break")
                        }
                    } else {
                        OutlinedButton(onClick = { confirmStop = true }, modifier = Modifier.weight(1f).height(56.dp)) {
                            Icon(Icons.Rounded.Stop, null); Spacer(Modifier.width(6.dp)); Text("End")
                        }
                    }
                }
            }

            // ---- Today ----
            SoftCard {
                Row {
                    StatBlock(formatMinutes(stats.todayMinutes), "studied today", Modifier.weight(1f))
                    StatBlock("${stats.todaySessions}", "sessions done", Modifier.weight(1f))
                    StatBlock("🔥 ${stats.streak}", "day streak", Modifier.weight(1f), color = StreakOrange)
                }
            }

            // ---- Blocking ----
            SoftCard(onClick = { navigate(Routes.BLOCKED) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(if (s.blockingEnabled) Icons.Rounded.Shield else Icons.Rounded.Block)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                !s.blockingEnabled -> "App blocking is off"
                                s.blockedPackages.isEmpty() -> "No apps blocked yet"
                                else -> "Blocking ${s.blockedPackages.size} app${if (s.blockedPackages.size == 1) "" else "s"}"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Tap to choose which apps to keep away while you focus",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (s.blockingEnabled && (!hasUsage || !hasOverlay)) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Blocking needs two permissions so it can notice a blocked app and bring you back:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!hasUsage) {
                            FilledTonalButton(onClick = { context.startActivity(AppBlocker.usageAccessIntent()) }) {
                                Text("Usage access")
                            }
                        }
                        if (!hasOverlay) {
                            FilledTonalButton(onClick = { context.startActivity(AppBlocker.overlayIntent(context)) }) {
                                Text("Show over apps")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text("End this session?") },
            text = {
                Text(
                    "The minutes you've done still count toward today. Only finished sessions keep your streak going."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmStop = false
                    FocusTimer.stop(context)
                }) { Text("End session") }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }) { Text("Keep going") }
            }
        )
    }
}
