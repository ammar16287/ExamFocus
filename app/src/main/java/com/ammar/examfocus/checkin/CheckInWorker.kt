package com.ammar.examfocus.checkin

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.ammar.examfocus.Notifications
import com.ammar.examfocus.data.AppRepository
import com.ammar.examfocus.data.AppSettings
import com.ammar.examfocus.data.Exam
import com.ammar.examfocus.data.ExamSeason
import com.ammar.examfocus.data.Stats
import com.ammar.examfocus.data.daysPhrase
import com.ammar.examfocus.data.formatMinutes
import com.ammar.examfocus.focus.FocusTimer
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** Sends a gentle, context-aware check-in — only in exam season and outside quiet hours. */
class CheckInWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_FORCE = "force"
        const val QUIET_START_HOUR = 22
        const val QUIET_END_HOUR = 8
    }

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val force = inputData.getBoolean(KEY_FORCE, false)
        val repo = AppRepository.get(ctx)
        val settings = repo.settings.first()
        val exams = repo.exams.first()
        val stats = repo.stats.first()
        val today = LocalDate.now()

        if (!force) {
            if (settings.checkInHours == 0 || !settings.onboarded) return Result.success()
            if (!ExamSeason.isActive(exams, today)) return Result.success()
            val hour = LocalTime.now().hour
            if (hour >= QUIET_START_HOUR || hour < QUIET_END_HOUR) return Result.success()
            if (FocusTimer.state.value.isRunning) return Result.success()
        }

        val (title, text) = CheckInMessages.pick(settings, stats, ExamSeason.nextExam(exams, today), LocalTime.now().hour)
        val notification = Notifications.simple(
            ctx, Notifications.CH_CHECKIN, title, text,
            Notifications.openApp(ctx, "home", requestCode = 20),
            NotificationCompat.Action(0, "Start a session", Notifications.openApp(ctx, "focus", startFocus = true, requestCode = 21))
        )
        Notifications.show(ctx, Notifications.ID_CHECKIN, notification)
        return Result.success()
    }
}

object CheckInMessages {
    fun pick(s: AppSettings, stats: Stats, next: Exam?, hour: Int): Pair<String, String> {
        val name = s.displayName.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""
        val examLine = next?.let { "${it.subject} is ${daysPhrase(it.daysLeft())}. " } ?: ""
        return when {
            stats.todayMinutes >= s.dailyGoalMinutes ->
                "Goal reached — ${formatMinutes(stats.todayMinutes)} today 🌿" to
                    "That's real progress$name. Rest, water and a good night's sleep are part of revision too."
            hour >= 18 && stats.todaySessions == 0 && stats.streak > 0 ->
                "Your ${stats.streak}-day streak is still open" to
                    "One ${s.focusMinutes}-minute session keeps it going. No pressure — a short review counts."
            stats.todayMinutes == 0 ->
                "Ready when you are$name" to
                    "${examLine}Fancy a gentle ${s.focusMinutes}-minute start? The first session is the hardest."
            else -> listOf(
                "How's revision going$name?" to
                    "${formatMinutes(stats.todayMinutes)} done today. If you're tired, take a proper break. If you're up for it, one more round?",
                "Quick check-in 💙" to
                    "${examLine}You've studied ${formatMinutes(stats.todayMinutes)} today. Stretch, sip some water, then decide what's next.",
                "You're doing better than you think" to
                    "${formatMinutes(stats.weekMinutes)} this week. Another focus session whenever you feel ready."
            ).random()
        }
    }
}

object CheckInScheduler {
    private const val UNIQUE = "gentle_checkins"

    fun schedule(context: Context, hours: Int, replace: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (hours <= 0) {
            wm.cancelUniqueWork(UNIQUE)
            return
        }
        val req = PeriodicWorkRequestBuilder<CheckInWorker>(hours.toLong(), TimeUnit.HOURS)
            .setInitialDelay(hours.toLong(), TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(
            UNIQUE,
            if (replace) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
            req
        )
    }

    fun sendTest(context: Context) {
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<CheckInWorker>()
                .setInputData(workDataOf(CheckInWorker.KEY_FORCE to true))
                .build()
        )
    }
}
