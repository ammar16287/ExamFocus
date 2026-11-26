package com.ammar.examfocus.data

import android.util.Base64
import org.json.JSONObject
import java.time.LocalDate

/**
 * Study-buddy codes let friends swap streaks without accounts or a server.
 * A code looks like "EF1-eyJuIjoi..." and is also wrapped in an examfocus://buddy link.
 */
object BuddyCode {
    private const val PREFIX = "EF1-"
    private val CODE_REGEX = Regex("EF1-([A-Za-z0-9_=-]+)")

    fun toJson(f: Friend): JSONObject = JSONObject()
        .put("n", f.name)
        .put("s", f.streak)
        .put("t", f.todayMinutes)
        .put("w", f.weekMinutes)
        .put("d", f.sharedOn.toString())

    fun encode(name: String, stats: Stats, today: LocalDate = LocalDate.now()): String {
        val json = toJson(Friend(name, stats.streak, stats.todayMinutes, stats.weekMinutes, today)).toString()
        val b64 = Base64.encodeToString(json.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP)
        return PREFIX + b64
    }

    fun link(code: String) = "examfocus://buddy?c=$code"

    /** Finds a code anywhere in [text] (e.g. a whole pasted WhatsApp message) and decodes it. */
    fun decode(text: String): Friend? {
        val payload = CODE_REGEX.find(text.trim())?.groupValues?.get(1) ?: return null
        return try {
            val json = String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
            val o = JSONObject(json)
            val name = o.getString("n").trim().take(30)
            if (name.isEmpty()) return null
            Friend(
                name = name,
                streak = o.optInt("s").coerceIn(0, 10_000),
                todayMinutes = o.optInt("t").coerceIn(0, 24 * 60),
                weekMinutes = o.optInt("w").coerceIn(0, 7 * 24 * 60),
                sharedOn = LocalDate.parse(o.getString("d")),
            )
        } catch (e: Exception) {
            null
        }
    }

    fun shareMessage(name: String, stats: Stats): String {
        val code = encode(name, stats)
        val flame = if (stats.streak > 0) "🔥 ${stats.streak}-day study streak" else "Starting my study streak"
        return buildString {
            appendLine("$flame on Focus Mode! ${formatMinutes(stats.todayMinutes)} today, ${formatMinutes(stats.weekMinutes)} this week.")
            appendLine("Add me as a study buddy — tap the link or paste this message into the app:")
            appendLine(link(code))
            append(code)
        }
    }
}
