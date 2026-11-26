package com.ammar.examfocus.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "focus_prefs")

/** Single source of truth. Everything is stored on-device in DataStore. */
class AppRepository private constructor(context: Context) {

    companion object {
        @Volatile
        private var instance: AppRepository? = null

        fun get(context: Context): AppRepository =
            instance ?: synchronized(this) {
                instance ?: AppRepository(context.applicationContext).also { instance = it }
            }
    }

    private object Keys {
        val NAME = stringPreferencesKey("display_name")
        val THEME = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
        val DYNAMIC = booleanPreferencesKey("dynamic_color")
        val FOCUS = intPreferencesKey("focus_min")
        val BREAK = intPreferencesKey("break_min")
        val GOAL = intPreferencesKey("daily_goal")
        val CHECKIN = intPreferencesKey("checkin_hours")
        val BLOCKING = booleanPreferencesKey("blocking_enabled")
        val BLOCKED = stringSetPreferencesKey("blocked_packages")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val LOG = stringPreferencesKey("day_log")
        val EXAMS = stringPreferencesKey("exams")
        val FRIENDS = stringPreferencesKey("friends")
    }

    private val ds = context.dataStore

    // ---------- Settings ----------

    val settings: Flow<AppSettings> = ds.data.map { readSettings(it) }

    private fun readSettings(p: Preferences) = AppSettings(
        displayName = p[Keys.NAME] ?: "",
        themeMode = p[Keys.THEME]?.let { v -> ThemeMode.entries.firstOrNull { it.name == v } }
            ?: ThemeMode.SYSTEM,
        accent = p[Keys.ACCENT]?.let { v -> Accent.entries.firstOrNull { it.name == v } }
            ?: Accent.INDIGO,
        dynamicColor = p[Keys.DYNAMIC] ?: false,
        focusMinutes = p[Keys.FOCUS] ?: 25,
        breakMinutes = p[Keys.BREAK] ?: 5,
        dailyGoalMinutes = p[Keys.GOAL] ?: 120,
        checkInHours = p[Keys.CHECKIN] ?: 3,
        blockingEnabled = p[Keys.BLOCKING] ?: true,
        blockedPackages = p[Keys.BLOCKED] ?: emptySet(),
        onboarded = p[Keys.ONBOARDED] ?: false,
    )

    private fun writeSettings(p: MutablePreferences, s: AppSettings) {
        p[Keys.NAME] = s.displayName
        p[Keys.THEME] = s.themeMode.name
        p[Keys.ACCENT] = s.accent.name
        p[Keys.DYNAMIC] = s.dynamicColor
        p[Keys.FOCUS] = s.focusMinutes
        p[Keys.BREAK] = s.breakMinutes
        p[Keys.GOAL] = s.dailyGoalMinutes
        p[Keys.CHECKIN] = s.checkInHours
        p[Keys.BLOCKING] = s.blockingEnabled
        p[Keys.BLOCKED] = s.blockedPackages
        p[Keys.ONBOARDED] = s.onboarded
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        ds.edit { p -> writeSettings(p, transform(readSettings(p))) }
    }

    // ---------- Study log & streaks ----------

    val dayLogs: Flow<Map<LocalDate, DayLog>> = ds.data.map { parseLog(it[Keys.LOG]) }

    val stats: Flow<Stats> = dayLogs.map { computeStats(it, LocalDate.now()) }

    suspend fun recordFocus(minutes: Int, completedSession: Boolean) {
        if (minutes <= 0 && !completedSession) return
        ds.edit { p ->
            val map = parseLog(p[Keys.LOG]).toMutableMap()
            val today = LocalDate.now()
            val cur = map[today]
            map[today] = DayLog(
                today,
                (cur?.minutes ?: 0) + minutes.coerceAtLeast(0),
                (cur?.sessions ?: 0) + if (completedSession) 1 else 0
            )
            // keep a bit over a year of history
            val cutoff = today.minusDays(400)
            p[Keys.LOG] = logToJson(map.filterKeys { it.isAfter(cutoff) })
        }
    }

    suspend fun resetHistory() {
        ds.edit { it.remove(Keys.LOG) }
    }

    private fun parseLog(raw: String?): Map<LocalDate, DayLog> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val out = HashMap<LocalDate, DayLog>()
            obj.keys().forEach { key ->
                val d = LocalDate.parse(key)
                val v = obj.getJSONObject(key)
                out[d] = DayLog(d, v.optInt("m"), v.optInt("s"))
            }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun logToJson(map: Map<LocalDate, DayLog>): String {
        val obj = JSONObject()
        map.forEach { (d, log) ->
            obj.put(d.toString(), JSONObject().put("m", log.minutes).put("s", log.sessions))
        }
        return obj.toString()
    }

    private fun computeStats(map: Map<LocalDate, DayLog>, today: LocalDate): Stats {
        fun studied(d: LocalDate) = (map[d]?.sessions ?: 0) > 0

        // Streak stays "alive" until the end of today: count from today if studied, else from yesterday.
        var streak = 0
        var d = if (studied(today)) today else today.minusDays(1)
        while (studied(d)) {
            streak++
            d = d.minusDays(1)
        }

        var best = 0
        var run = 0
        var prev: LocalDate? = null
        map.values.filter { it.sessions > 0 }.map { it.date }.sorted().forEach { day ->
            run = if (prev != null && prev!!.plusDays(1) == day) run + 1 else 1
            if (run > best) best = run
            prev = day
        }

        val last7 = (6 downTo 0).map { back ->
            val day = today.minusDays(back.toLong())
            map[day] ?: DayLog(day, 0, 0)
        }

        return Stats(
            streak = streak,
            bestStreak = maxOf(best, streak),
            todayMinutes = map[today]?.minutes ?: 0,
            todaySessions = map[today]?.sessions ?: 0,
            weekMinutes = last7.sumOf { it.minutes },
            totalSessions = map.values.sumOf { it.sessions },
            last7 = last7,
        )
    }

    // ---------- Exams ----------

    val exams: Flow<List<Exam>> = ds.data.map { p -> parseExams(p[Keys.EXAMS]).sortedBy { it.date } }

    suspend fun addExam(subject: String, date: LocalDate) {
        ds.edit { p ->
            val list = parseExams(p[Keys.EXAMS]).toMutableList()
            list.add(Exam(System.currentTimeMillis(), subject.trim(), date))
            p[Keys.EXAMS] = examsToJson(list)
        }
    }

    suspend fun removeExam(id: Long) {
        ds.edit { p ->
            p[Keys.EXAMS] = examsToJson(parseExams(p[Keys.EXAMS]).filterNot { it.id == id })
        }
    }

    private fun parseExams(raw: String?): List<Exam> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Exam(o.getLong("id"), o.getString("subject"), LocalDate.parse(o.getString("date")))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun examsToJson(list: List<Exam>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("subject", it.subject).put("date", it.date.toString()))
        }
        return arr.toString()
    }

    // ---------- Study buddies ----------

    val friends: Flow<List<Friend>> = ds.data.map { parseFriends(it[Keys.FRIENDS]) }

    /** Adds a buddy, or refreshes their numbers if we already have them. */
    suspend fun upsertFriend(friend: Friend) {
        ds.edit { p ->
            val list = parseFriends(p[Keys.FRIENDS]).filterNot { it.name.equals(friend.name, ignoreCase = true) }
            p[Keys.FRIENDS] = friendsToJson(list + friend)
        }
    }

    suspend fun removeFriend(name: String) {
        ds.edit { p ->
            p[Keys.FRIENDS] = friendsToJson(
                parseFriends(p[Keys.FRIENDS]).filterNot { it.name.equals(name, ignoreCase = true) }
            )
        }
    }

    private fun parseFriends(raw: String?): List<Friend> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Friend(
                    name = o.getString("n"),
                    streak = o.optInt("s"),
                    todayMinutes = o.optInt("t"),
                    weekMinutes = o.optInt("w"),
                    sharedOn = LocalDate.parse(o.getString("d")),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun friendsToJson(list: List<Friend>): String {
        val arr = JSONArray()
        list.forEach { arr.put(BuddyCode.toJson(it)) }
        return arr.toString()
    }
}
