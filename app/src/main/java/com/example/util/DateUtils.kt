package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private const val ISO_PATTERN = "yyyy-MM-dd"

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US)
        return sdf.format(Date(nowMillis))
    }

    fun dateKeyDaysAgo(daysAgo: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US)
        return sdf.format(cal.time)
    }

    fun lastNDaysKeys(count: Int, nowMillis: Long = System.currentTimeMillis()): List<String> {
        return (count - 1 downTo 0).map { daysAgo ->
            dateKeyDaysAgo(daysAgo, nowMillis)
        }
    }

    fun shortWeekdayLabel(dateKey: String): String {
        return try {
            val parser = SimpleDateFormat(ISO_PATTERN, Locale.US)
            val date = parser.parse(dateKey) ?: return ""
            SimpleDateFormat("EEEEE", Locale.getDefault()).format(date)
        } catch (_: Exception) {
            ""
        }
    }

    fun formatDisplayDate(dateKey: String, nowMillis: Long = System.currentTimeMillis()): String {
        val today = todayDateKey(nowMillis)
        val yesterday = dateKeyDaysAgo(1, nowMillis)
        return when (dateKey) {
            today -> "Today"
            yesterday -> "Yesterday"
            else -> try {
                val parser = SimpleDateFormat(ISO_PATTERN, Locale.US)
                val date = parser.parse(dateKey) ?: return dateKey
                SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(date)
            } catch (_: Exception) {
                dateKey
            }
        }
    }

    fun formatTimeOfDay(millis: Long): String {
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))
    }

    fun formatTime12h(hour: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }

    fun calculateCurrentStreak(
        completedDateKeys: Set<String>,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int {
        if (completedDateKeys.isEmpty()) return 0
        val today = todayDateKey(nowMillis)
        val startOffset = if (completedDateKeys.contains(today)) 0 else 1
        if (!completedDateKeys.contains(dateKeyDaysAgo(startOffset, nowMillis))) return 0

        var streak = 0
        var offset = startOffset
        while (completedDateKeys.contains(dateKeyDaysAgo(offset, nowMillis))) {
            streak++
            offset++
        }
        return streak
    }

    fun calculateBestStreak(completedDateKeys: Set<String>): Int {
        if (completedDateKeys.isEmpty()) return 0
        val parser = SimpleDateFormat(ISO_PATTERN, Locale.US)
        val sortedDays = completedDateKeys
            .mapNotNull { key -> parser.parse(key)?.time }
            .sorted()
            .distinct()
        if (sortedDays.isEmpty()) return 0

        var best = 1
        var current = 1
        val oneDayMs = 24L * 60L * 60L * 1000L
        for (i in 1 until sortedDays.size) {
            val diffDays = kotlin.math.round((sortedDays[i] - sortedDays[i - 1]).toDouble() / oneDayMs).toInt()
            if (diffDays == 1) {
                current++
                if (current > best) best = current
            } else if (diffDays > 1) {
                current = 1
            }
        }
        return best
    }
}
