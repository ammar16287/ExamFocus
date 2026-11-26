package com.ammar.examfocus

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammar.examfocus.data.BuddyCode
import com.ammar.examfocus.focus.FocusTimer
import com.ammar.examfocus.ui.AppNav
import com.ammar.examfocus.ui.MainViewModel
import com.ammar.examfocus.ui.Routes
import com.ammar.examfocus.ui.screens.OnboardingScreen
import com.ammar.examfocus.ui.theme.ExamFocusTheme
import com.ammar.examfocus.ui.theme.isDarkTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val pendingRoute = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val s = settings
            if (s == null) {
                Box(Modifier.fillMaxSize())
            } else ExamFocusTheme(s) {
                val dark = s.isDarkTheme()
                DisposableEffect(dark) {
                    val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                    onDispose { }
                }
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    if (!s.onboarded) {
                        OnboardingScreen(onFinish = { name -> viewModel.finishOnboarding(name) })
                    } else {
                        AppNav(
                            vm = viewModel,
                            pendingRoute = pendingRoute.value,
                            onRouteConsumed = { pendingRoute.value = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return

        // Study-buddy link: examfocus://buddy?c=EF1-...
        val data = intent.data
        if (data != null && data.scheme == "examfocus") {
            val code = data.getQueryParameter("c")
            val friend = code?.let { BuddyCode.decode(it) }
            if (friend != null) {
                viewModel.addFriend(friend)
                Toast.makeText(this, "${friend.name} added to your study buddies", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "That buddy link didn't work. Ask them to share again.", Toast.LENGTH_LONG).show()
            }
            pendingRoute.value = Routes.FRIENDS
            intent.data = null
            return
        }

        intent.getStringExtra(Notifications.EXTRA_ROUTE)?.let { pendingRoute.value = it }
        if (intent.getBooleanExtra(Notifications.EXTRA_START_FOCUS, false)) {
            if (!FocusTimer.state.value.isRunning) FocusTimer.start(this)
            pendingRoute.value = Routes.FOCUS
        }
        intent.removeExtra(Notifications.EXTRA_ROUTE)
        intent.removeExtra(Notifications.EXTRA_START_FOCUS)
    }
}
