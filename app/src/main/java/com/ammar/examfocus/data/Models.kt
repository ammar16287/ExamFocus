package com.ammar.examfocus.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

enum class Accent(val label: String) {
    INDIGO("Indigo"), TEAL("Teal"), ROSE("Rose"), AMBER("Amber"), FOREST("Forest")
}

data class AppSettings(
    val displayName: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: Accent = Accent.INDIGO,
    val dynamicColor: Boolean = false,
    val focusMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val dailyGoalMinutes: Int = 120,
    val checkInHours: Int = 3,
    val blockingEnabled: Boolean = true,
    val blockedPackages: Set<String> = emptySet(),
    val onboarded: Boolean = false,
)

data class DayLog(val date: LocalDate, val minutes: Int, val sessions: Int)

data class Exam(val id: Long, val subject: String, val date: LocalDate) {
    fun daysLeft(today: LocalDate = LocalDate.now()): Long = ChronoUnit.DAYS.between(today, date)
}

data class Friend(
    val name: String,
    val streak: Int,
    val todayMinutes: Int,
    val weekMinutes: Int,
    val sharedOn: LocalDate,
)

data class Stats(
    val streak: Int,
    val bestStreak: Int,
    val todayMinutes: Int,
    val todaySessions: Int,
    val weekMinutes: Int,
    val totalSessions: Int,
    val last7: List<DayLog>,
) {
    companion object {
        val EMPTY = Stats(0, 0, 0, 0, 0, 0, emptyList())
    }
}

object ExamSeason {
    /** Exams within this many days switch on "exam season" (gentle check-ins). */
    const val WINDOW_DAYS = 21

    fun upcoming(exams: List<Exam>, today: LocalDate = LocalDate.now()) =
        exams.filter { !it.date.isBefore(today) }.sortedBy { it.date }

    fun nextExam(exams: List<Exam>, today: LocalDate = LocalDate.now()): Exam? =
        upcoming(exams, today).firstOrNull()

    fun isActive(exams: List<Exam>, today: LocalDate = LocalDate.now()): Boolean =
        upcoming(exams, today).any { it.daysLeft(today) <= WINDOW_DAYS }
}

fun formatMinutes(total: Int): String {
    if (total < 60) return "${total}m"
    val h = total / 60
    val m = total % 60
    return if (m == 0) "${h}h" else "${h}h ${m}m"
}

fun daysPhrase(days: Long): String = when {
    days <= 0L -> "today"
    days == 1L -> "tomorrow"
    else -> "in $days days"
}
