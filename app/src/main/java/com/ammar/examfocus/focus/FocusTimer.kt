package com.ammar.examfocus.focus

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Phase { IDLE, FOCUS, BREAK }

data class TimerState(
    val phase: Phase = Phase.IDLE,
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val paused: Boolean = false,
) {
    val progress: Float
        get() = if (totalSeconds == 0) 0f else 1f - remainingSeconds.toFloat() / totalSeconds
    val isRunning: Boolean get() = phase != Phase.IDLE
}

/** Shared timer state (owned by [FocusService]) plus helpers to control it from anywhere. */
object FocusTimer {
    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state.asStateFlow()

    internal fun update(transform: (TimerState) -> TimerState) = _state.update(transform)
    internal fun reset() { _state.value = TimerState() }

    fun start(context: Context) {
        ContextCompat.startForegroundService(context, intent(context, FocusService.ACTION_START))
    }

    fun pause(context: Context) = send(context, FocusService.ACTION_PAUSE)
    fun resume(context: Context) = send(context, FocusService.ACTION_RESUME)
    fun stop(context: Context) = send(context, FocusService.ACTION_STOP)
    fun skipBreak(context: Context) = send(context, FocusService.ACTION_SKIP_BREAK)

    private fun send(context: Context, action: String) {
        if (!state.value.isRunning) return
        context.startService(intent(context, action))
    }

    internal fun intent(context: Context, action: String) =
        Intent(context, FocusService::class.java).setAction(action)
}

fun formatClock(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}
