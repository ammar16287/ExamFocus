package com.ammar.examfocus.focus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammar.examfocus.MainActivity
import com.ammar.examfocus.Notifications
import com.ammar.examfocus.data.AppRepository
import com.ammar.examfocus.data.AppSettings
import com.ammar.examfocus.ui.theme.ExamFocusTheme

/** The gentle "not now" screen shown when a blocked app is opened during focus. */
class BlockedActivity : ComponentActivity() {

    companion object {
        const val EXTRA_APP = "app_label"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = AppRepository.get(this)
        setContent {
            val settings by repo.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val timer by FocusTimer.state.collectAsStateWithLifecycle()
            val appName = intent.getStringExtra(EXTRA_APP) ?: "That app"

            LaunchedEffect(timer.phase) {
                if (timer.phase != Phase.FOCUS) finish()
            }
            BackHandler { backToFocus() }

            ExamFocusTheme(settings) {
                BlockedContent(
                    appName = appName,
                    remaining = timer.remainingSeconds,
                    onBack = { backToFocus() },
                    onEnd = {
                        FocusTimer.stop(this)
                        finish()
                    }
                )
            }
        }
    }

    private fun backToFocus() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra(Notifications.EXTRA_ROUTE, "focus")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }
}

@Composable
private fun BlockedContent(appName: String, remaining: Int, onBack: () -> Unit, onEnd: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Rounded.Spa, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp)
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "$appName can wait",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "You're ${formatClock(remaining)} away from finishing this session. " +
                    "Future you will be glad you stayed.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(32.dp))
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Back to studying")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onEnd) { Text("End session early") }
        }
    }
}
