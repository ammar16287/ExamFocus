@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.ammar.examfocus.ui.screens

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammar.examfocus.data.Accent
import com.ammar.examfocus.data.ThemeMode
import com.ammar.examfocus.data.formatMinutes
import com.ammar.examfocus.ui.MainViewModel
import com.ammar.examfocus.ui.Routes
import com.ammar.examfocus.ui.theme.accentSwatch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: MainViewModel, navigate: (String) -> Unit) {
    val settingsState by vm.settings.collectAsStateWithLifecycle()
    val s = settingsState ?: return
    val context = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }

    ScreenScaffold(title = "Settings", isTab = true) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- Profile ----------
            SectionTitle("Profile")
            SoftCard {
                var name by remember { mutableStateOf(s.displayName) }
                LaunchedEffect(name) {
                    if (name.trim() != s.displayName) {
                        kotlinx.coroutines.delay(400)
                        vm.updateSettings { it.copy(displayName = name.trim()) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Person, size = 40)
                    Spacer(Modifier.width(14.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(30) },
                        label = { Text("Your name") },
                        supportingText = { Text("Shown on your shared streak") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // ---------- Appearance ----------
            SectionTitle("Appearance")
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Palette, size = 40)
                    Spacer(Modifier.width(14.dp))
                    Text("Theme", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(14.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { i, mode ->
                        SegmentedButton(
                            selected = s.themeMode == mode,
                            onClick = { vm.updateSettings { it.copy(themeMode = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size)
                        ) { Text(mode.label) }
                    }
                }

                val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                val accentsEnabled = !(s.dynamicColor && dynamicAvailable)
                Spacer(Modifier.height(20.dp))
                Text(
                    "Accent colour",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (accentsEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Accent.entries.forEach { accent ->
                        val selected = s.accent == accent
                        Box(
                            Modifier
                                .size(44.dp)
                                .background(accentSwatch(accent).copy(alpha = if (accentsEnabled) 1f else 0.35f), CircleShape)
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable(enabled = accentsEnabled) { vm.updateSettings { it.copy(accent = accent) } }
                                .semantics { contentDescription = "${accent.label} accent" },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White)
                        }
                    }
                }
                if (dynamicAvailable) {
                    Spacer(Modifier.height(16.dp))
                    SwitchRow(
                        title = "Match my wallpaper",
                        subtitle = "Use Android's dynamic colours instead of an accent",
                        checked = s.dynamicColor,
                        onChange = { v -> vm.updateSettings { it.copy(dynamicColor = v) } }
                    )
                }
            }

            // ---------- Focus ----------
            SectionTitle("Focus sessions")
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Timer, size = 40)
                    Spacer(Modifier.width(14.dp))
                    Text("Timer & goal", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                StepSlider("Focus length", s.focusMinutes, 10..90, 5, { "$it min" }) { v ->
                    vm.updateSettings { it.copy(focusMinutes = v) }
                }
                StepSlider("Break length", s.breakMinutes, 3..30, 1, { "$it min" }) { v ->
                    vm.updateSettings { it.copy(breakMinutes = v) }
                }
                StepSlider("Daily study goal", s.dailyGoalMinutes, 30..480, 30, { formatMinutes(it) }) { v ->
                    vm.updateSettings { it.copy(dailyGoalMinutes = v) }
                }
            }
            NavRow(
                Icons.Rounded.Shield, "Blocked apps",
                if (!s.blockingEnabled) "Off" else "${s.blockedPackages.size} selected"
            ) { navigate(Routes.BLOCKED) }

            // ---------- Exam season ----------
            SectionTitle("Exam season")
            NavRow(Icons.Rounded.Event, "My exams", "Add dates to switch on exam-season mode") { navigate(Routes.EXAMS) }
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Notifications, size = 40)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Gentle check-ins", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Only in the 3 weeks before an exam, never 10 PM – 8 AM, and never mid-session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Off", 2 to "Every 2h", 3 to "Every 3h", 4 to "Every 4h", 6 to "Every 6h").forEach { (h, label) ->
                        FilterChip(
                            selected = s.checkInHours == h,
                            onClick = { vm.setCheckInHours(h) },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    vm.sendTestCheckIn()
                    Toast.makeText(context, "Sending a sample check-in…", Toast.LENGTH_SHORT).show()
                }) { Text("Send me a sample") }
            }

            // ---------- Help ----------
            SectionTitle("Help & info")
            NavRow(Icons.AutoMirrored.Rounded.HelpOutline, "How to use", "Step-by-step guide and FAQ") { navigate(Routes.HELP) }
            NavRow(Icons.Rounded.Info, "About Focus Mode", "Version, privacy and credits") { navigate(Routes.ABOUT) }

            SectionTitle("Data")
            NavRow(Icons.Rounded.RestartAlt, "Reset study history", "Clears minutes and streaks. Buddies and exams stay.") {
                confirmReset = true
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset study history?") },
            text = { Text("This permanently clears your study minutes and streaks on this phone.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.resetHistory()
                    confirmReset = false
                }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Slider that snaps to [step] and only saves when the user lets go. */
@Composable
private fun StepSlider(
    label: String,
    value: Int,
    range: IntRange,
    step: Int,
    format: (Int) -> String,
    onCommit: (Int) -> Unit,
) {
    var current by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val steps = ((range.last - range.first) / step) - 1
    Column(Modifier.padding(top = 8.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                format(current.roundToInt()),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = current,
            onValueChange = { current = it },
            onValueChangeFinished = { onCommit(current.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = steps.coerceAtLeast(0)
        )
    }
}
