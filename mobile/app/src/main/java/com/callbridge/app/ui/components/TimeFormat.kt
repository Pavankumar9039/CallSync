package com.callbridge.app.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

object TimeFormat {

    private val clock = DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale.getDefault())

    fun clock(millis: Long): String =
        clock.format(Instant.ofEpochMilli(millis))

    fun relative(millis: Long, now: Long = System.currentTimeMillis()): String {
        val diff = (now - millis).coerceAtLeast(0)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        return when {
            diff < TimeUnit.MINUTES.toMillis(1) -> "just now"
            minutes < 60 -> "$minutes min ago"
            minutes < 60 * 24 -> "${TimeUnit.MILLISECONDS.toHours(diff)} h ago"
            else -> "${TimeUnit.MILLISECONDS.toDays(diff)} d ago"
        }
    }

    fun duration(seconds: Int?): String {
        if (seconds == null) return "—"
        val minutes = seconds / 60
        val rest = seconds % 60
        return "%d:%02d".format(Locale.US, minutes, rest)
    }
}
