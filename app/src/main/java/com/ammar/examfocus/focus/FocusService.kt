package com.ammar.examfocus.focus

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.ammar.examfocus.FocusApp
import com.ammar.examfocus.Notifications
import com.ammar.examfocus.R
import com.ammar.examfocus.data.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that owns the focus/break countdown and, during focus,
 * watches for blocked apps and gently sends the user back.
 */
class FocusService : Service() {

    companion object {
        const val ACTION_START = "com.ammar.examfocus.START"
        const val ACTION_PAUSE = "com.ammar.examfocus.PAUSE"
        const val ACTION_RESUME = "com.ammar.examfocus.RESUME"
        const val ACTION_STOP = "com.ammar.examfocus.STOP"
        const val ACTION_SKIP_BREAK = "com.ammar.examfocus.SKIP_BREAK"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var watchJob: Job? = null

    private var endAtElapsed = 0L
    private var breakMinutes = 5
    private var blocked: Set<String> = emptySet()
    private var blockingEnabled = true
    private var lastBounce = 0L
    private var isForeground = false

    private val repo by lazy { AppRepository.get(this) }
    private val appScope get() = (application as FocusApp).appScope

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startFocus()
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            ACTION_STOP -> stopSession()
            ACTION_SKIP_BREAK -> finishBreak(showNotification = false)
            else -> if (!FocusTimer.state.value.isRunning) stopSelf()
        }
        return START_NOT_STICKY
    }

    // ---------- lifecycle of a session ----------

    private fun startFocus() {
        // Must call startForeground right away after startForegroundService().
        goForeground(buildNotification("Starting your focus session…", null))
        if (FocusTimer.state.value.phase == Phase.FOCUS) {
            updateNotification()
            return
        }
        scope.launch {
            val s = repo.settings.first()
            breakMinutes = s.breakMinutes
            blocked = s.blockedPackages
            blockingEnabled = s.blockingEnabled
            AppBlocker.resetTracking()
            beginPhase(Phase.FOCUS, s.focusMinutes * 60)
        }
    }

    private fun beginPhase(phase: Phase, seconds: Int) {
        endAtElapsed = SystemClock.elapsedRealtime() + seconds * 1000L
        FocusTimer.update { TimerState(phase = phase, totalSeconds = seconds, remainingSeconds = seconds, paused = false) }
        runTicker()
        if (phase == Phase.FOCUS) startWatcher() else stopWatcher()
        updateNotification()
    }

    private fun runTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val rem = ((endAtElapsed - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0)
                FocusTimer.update { it.copy(remainingSeconds = rem) }
                if (rem <= 0) {
                    scope.launch { onPhaseFinished() }
                    break
                }
                delay(500)
            }
        }
    }

    private fun onPhaseFinished() {
        val st = FocusTimer.state.value
        when (st.phase) {
            Phase.FOCUS -> {
                val minutes = st.totalSeconds / 60
                appScope.launch { repo.recordFocus(minutes, completedSession = true) }
                Notifications.show(
                    this, Notifications.ID_DONE,
                    Notifications.simple(
                        this, Notifications.CH_ALERTS,
                        "Session complete — nice work! 🎉",
                        "$minutes minutes done. Enjoy a $breakMinutes-minute break: stretch, water, look away from the screen.",
                        Notifications.openApp(this, "focus", requestCode = 4)
                    )
                )
                beginPhase(Phase.BREAK, breakMinutes * 60)
            }
            Phase.BREAK -> finishBreak(showNotification = true)
            Phase.IDLE -> goIdle()
        }
    }

    private fun finishBreak(showNotification: Boolean) {
        if (FocusTimer.state.value.phase != Phase.BREAK) return
        if (showNotification) {
            Notifications.show(
                this, Notifications.ID_DONE,
                Notifications.simple(
                    this, Notifications.CH_ALERTS,
                    "Break's over",
                    "Ready for another round? Tap to start when you are.",
                    Notifications.openApp(this, "focus", requestCode = 5)
                )
            )
        }
        goIdle()
    }

    private fun pause() {
        val st = FocusTimer.state.value
        if (!st.isRunning || st.paused) return
        tickJob?.cancel()
        stopWatcher()
        val rem = ((endAtElapsed - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0)
        FocusTimer.update { it.copy(paused = true, remainingSeconds = rem) }
        updateNotification()
    }

    private fun resume() {
        val st = FocusTimer.state.value
        if (!st.isRunning || !st.paused) return
        endAtElapsed = SystemClock.elapsedRealtime() + st.remainingSeconds * 1000L
        FocusTimer.update { it.copy(paused = false) }
        runTicker()
        if (st.phase == Phase.FOCUS) startWatcher()
        updateNotification()
    }

    private fun stopSession() {
        val st = FocusTimer.state.value
        if (st.phase == Phase.FOCUS) {
            // Partial focus time still counts toward today's minutes (but not the streak).
            val elapsedMin = (st.totalSeconds - st.remainingSeconds) / 60
            if (elapsedMin >= 1) appScope.launch { repo.recordFocus(elapsedMin, completedSession = false) }
        }
        goIdle()
    }

    private fun goIdle() {
        tickJob?.cancel()
        stopWatcher()
        FocusTimer.reset()
        if (isForeground) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            isForeground = false
        }
        stopSelf()
    }

    override fun onDestroy() {
        // If the system kills us mid-session, don't leave the UI showing a frozen timer.
        if (FocusTimer.state.value.isRunning) FocusTimer.reset()
        scope.cancel()
        super.onDestroy()
    }

    // ---------- blocking ----------

    private fun startWatcher() {
        watchJob?.cancel()
        if (!blockingEnabled || blocked.isEmpty() || !AppBlocker.hasUsageAccess(this)) return
        watchJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val pkg = AppBlocker.currentForegroundApp(this@FocusService)
                if (pkg != null && pkg in blocked) bounce(pkg)
                delay(1200)
            }
        }
    }

    private fun stopWatcher() {
        watchJob?.cancel()
        watchJob = null
    }

    private fun bounce(pkg: String) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastBounce < 4000) return
        lastBounce = now
        val label = AppBlocker.labelFor(this, pkg)
        if (AppBlocker.canShowOverApps(this)) {
            val i = Intent(this, BlockedActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(BlockedActivity.EXTRA_APP, label)
            try {
                startActivity(i)
            } catch (e: Exception) {
                Notifications.nudge(this, label)
            }
        } else {
            Notifications.nudge(this, label)
        }
    }

    // ---------- notification ----------

    private fun goForeground(n: Notification) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        ServiceCompat.startForeground(this, Notifications.ID_TIMER, n, type)
        isForeground = true
    }

    private fun updateNotification() {
        val st = FocusTimer.state.value
        if (!st.isRunning) return
        val title = when {
            st.paused -> "Paused · ${formatClock(st.remainingSeconds)} left"
            st.phase == Phase.FOCUS -> "Focusing — you've got this"
            else -> "Break time · breathe"
        }
        val endsAt = if (st.paused) null else System.currentTimeMillis() + st.remainingSeconds * 1000L
        Notifications.show(this, Notifications.ID_TIMER, buildNotification(title, endsAt))
    }

    private fun buildNotification(title: String, endsAtWallClock: Long?): Notification {
        val st = FocusTimer.state.value
        val b = NotificationCompat.Builder(this, Notifications.CH_TIMER)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle(title)
            .setContentText(
                when (st.phase) {
                    Phase.FOCUS -> if (blockingEnabled && blocked.isNotEmpty()) "Distracting apps are blocked" else "Stay with it"
                    Phase.BREAK -> "Stretch, sip water, rest your eyes"
                    Phase.IDLE -> ""
                }
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(Notifications.openApp(this, "focus", requestCode = 1))

        if (endsAtWallClock != null) {
            b.setWhen(endsAtWallClock).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
        }

        if (st.isRunning) {
            if (st.paused) {
                b.addAction(0, "Resume", servicePI(ACTION_RESUME, 10))
            } else {
                b.addAction(0, "Pause", servicePI(ACTION_PAUSE, 11))
            }
            if (st.phase == Phase.BREAK) b.addAction(0, "Skip break", servicePI(ACTION_SKIP_BREAK, 12))
            else b.addAction(0, "End", servicePI(ACTION_STOP, 13))
        }
        return b.build()
    }

    private fun servicePI(action: String, code: Int): PendingIntent =
        PendingIntent.getService(
            this, code, FocusTimer.intent(this, action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
}
