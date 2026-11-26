package com.ammar.examfocus.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammar.examfocus.focus.AppBlocker
import com.ammar.examfocus.focus.InstalledApp
import com.ammar.examfocus.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class AppRow(val app: InstalledApp, val icon: ImageBitmap?)

@Composable
fun BlockedAppsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val settingsState by vm.settings.collectAsStateWithLifecycle()
    val s = settingsState ?: return
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppRow>?>(null) }
    var query by remember { mutableStateOf("") }

    var hasUsage by remember { mutableStateOf(AppBlocker.hasUsageAccess(context)) }
    var hasOverlay by remember { mutableStateOf(AppBlocker.canShowOverApps(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasUsage = AppBlocker.hasUsageAccess(context)
        hasOverlay = AppBlocker.canShowOverApps(context)
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            AppBlocker.launchableApps(context).map { app ->
                val icon = try {
                    AppBlocker.iconFor(context, app.packageName)?.toBitmap(96, 96)?.asImageBitmap()
                } catch (e: Exception) {
                    null
                }
                AppRow(app, icon)
            }
        }
        apps = loaded
        // Very first visit only: pre-select well-known distraction apps that are installed.
        val prefs = context.getSharedPreferences("ui_flags", android.content.Context.MODE_PRIVATE)
        if (!prefs.getBoolean("suggested_applied", false)) {
            prefs.edit().putBoolean("suggested_applied", true).apply()
            if (s.blockedPackages.isEmpty()) {
                val suggested = loaded.map { it.app.packageName }.filter { it in AppBlocker.SUGGESTED }.toSet()
                if (suggested.isNotEmpty()) vm.setBlocked(suggested)
            }
        }
    }

    val list = apps
    val filtered = remember(list, query, s.blockedPackages) {
        list.orEmpty()
            .filter { query.isBlank() || it.app.label.contains(query, ignoreCase = true) }
            .sortedWith(compareByDescending<AppRow> { it.app.packageName in s.blockedPackages }.thenBy { it.app.label.lowercase() })
    }

    ScreenScaffold(title = "Blocked apps", isTab = false, onBack = onBack) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Block during focus", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Opening a ticked app mid-session sends you back to your timer.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = s.blockingEnabled,
                            onCheckedChange = { v -> vm.updateSettings { it.copy(blockingEnabled = v) } }
                        )
                    }
                    if (s.blockingEnabled && (!hasUsage || !hasOverlay)) {
                        Spacer(Modifier.height(14.dp))
                        PermissionLine(
                            done = hasUsage,
                            title = "Usage access",
                            body = "Lets Focus Mode see which app is open. Find “Focus Mode” in the list and switch it on."
                        ) { context.startActivity(AppBlocker.usageAccessIntent()) }
                        Spacer(Modifier.height(10.dp))
                        PermissionLine(
                            done = hasOverlay,
                            title = "Display over other apps",
                            body = "Lets the “back to focus” screen appear on top of a blocked app."
                        ) { context.startActivity(AppBlocker.overlayIntent(context)) }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    placeholder = { Text("Search apps") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (list == null) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                item {
                    Text(
                        "${s.blockedPackages.size} selected",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                items(filtered, key = { it.app.packageName }) { row ->
                    val checked = row.app.packageName in s.blockedPackages
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { vm.toggleBlocked(row.app.packageName) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (row.icon != null) {
                            Image(row.icon, contentDescription = null, modifier = Modifier.size(40.dp))
                        } else {
                            Avatar(row.app.label, size = 40)
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(row.app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Checkbox(checked = checked, onCheckedChange = { vm.toggleBlocked(row.app.packageName) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionLine(done: Boolean, title: String, body: String, onGrant: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text((if (done) "✓ " else "") + title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!done) {
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(onClick = onGrant) { Text("Allow") }
        }
    }
}
