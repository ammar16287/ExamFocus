package com.ammar.examfocus.ui.screens

import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        } catch (e: PackageManager.NameNotFoundException) {
            "1.0"
        }
    }

    ScreenScaffold(title = "About", isTab = false, onBack = onBack) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier
                    .size(96.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Spa, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(52.dp))
            }
            Text("Exam-Week Focus Mode", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text("Version $version", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "A calm study companion for the most stressful weeks of the year. Focus Mode helps you study in " +
                    "short, deep sessions, keeps distracting apps out of reach, and lets friends cheer each other on — " +
                    "without guilt-tripping you.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )

            SectionTitle("What it does", Modifier.fillMaxWidth())
            SoftCard {
                Feature(Icons.Rounded.Timer, "Focus timer", "Pomodoro-style sessions with automatic breaks that keep running when your screen is off.")
                Feature(Icons.Rounded.Shield, "App blocking", "Pick the apps that pull you away. Open one mid-session and you're gently sent back.")
                Feature(Icons.Rounded.Group, "Streaks with friends", "Build a daily streak and swap it with classmates on a shared leaderboard.")
                Feature(Icons.Rounded.Notifications, "Gentle check-ins", "Kind, occasional nudges in the three weeks before your exams — never at night.")
                Feature(Icons.Rounded.Palette, "Your look", "Light, dark or system theme with five accent colours or your wallpaper colours.")
            }

            SectionTitle("Privacy", Modifier.fillMaxWidth())
            SoftCard {
                Row {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Everything stays on your phone. No account, no ads, no tracking, no servers. " +
                            "Usage access is used only during a focus session, only to check whether the app " +
                            "on screen is one you chose to block. Buddy streaks are shared only when you tap Share.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "Made with care for students everywhere. Good luck in your exams 💙",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, body: String) {
    Row(Modifier.padding(vertical = 8.dp)) {
        IconBadge(icon, size = 40)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
