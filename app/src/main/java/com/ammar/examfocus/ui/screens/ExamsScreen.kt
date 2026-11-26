@file:OptIn(ExperimentalMaterial3Api::class)

package com.ammar.examfocus.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammar.examfocus.data.ExamSeason
import com.ammar.examfocus.data.daysPhrase
import com.ammar.examfocus.ui.MainViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun ExamsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val exams by vm.exams.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val upcoming = exams.filter { !it.date.isBefore(today) }
    val past = exams.filter { it.date.isBefore(today) }
    val fmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM yyyy") }

    ScreenScaffold(
        title = "My exams",
        isTab = false,
        onBack = onBack,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Add exam") }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SoftCard(color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        if (ExamSeason.isActive(exams)) "Exam season is on" else "Exam season mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "From ${ExamSeason.WINDOW_DAYS} days before your next exam, Focus Mode sends occasional gentle check-ins. " +
                            "Change how often in Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            if (exams.isEmpty()) {
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IconBadge(Icons.Rounded.School, size = 64)
                        Spacer(Modifier.height(16.dp))
                        Text("No exams yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap “Add exam” to start your countdown.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (upcoming.isNotEmpty()) item { SectionTitle("Coming up") }
            items(upcoming, key = { it.id }) { exam ->
                val d = exam.daysLeft(today)
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Event)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(exam.subject, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${exam.date.format(fmt)} · ${daysPhrase(d)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (d <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { vm.removeExam(exam.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete ${exam.subject}")
                        }
                    }
                }
            }
            if (past.isNotEmpty()) item { SectionTitle("Done ✓") }
            items(past.sortedByDescending { it.date }, key = { it.id }) { exam ->
                SoftCard(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(exam.subject, style = MaterialTheme.typography.titleMedium)
                            Text(exam.date.format(fmt), style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { vm.removeExam(exam.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete ${exam.subject}")
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddExamDialog(
            onDismiss = { showAdd = false },
            onSave = { subject, date ->
                vm.addExam(subject, date)
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddExamDialog(onDismiss: () -> Unit, onSave: (String, LocalDate) -> Unit) {
    var subject by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var pickDate by remember { mutableStateOf(false) }
    val fmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM yyyy") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add an exam") },
        text = {
            Column {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(40) },
                    label = { Text("Subject") },
                    placeholder = { Text("e.g. Physics Paper 2") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Event, null)
                    Spacer(Modifier.width(8.dp))
                    Text(date?.format(fmt) ?: "Pick the date")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = subject.isNotBlank() && date != null,
                onClick = { date?.let { onSave(subject, it) } }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    if (pickDate) {
        val todayUtc = remember {
            LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= todayUtc
            }
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = state)
        }
    }
}
