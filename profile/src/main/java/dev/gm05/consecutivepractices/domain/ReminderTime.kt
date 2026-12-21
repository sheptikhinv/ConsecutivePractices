package dev.gm05.consecutivepractices.domain

import java.util.Calendar
import java.util.Locale

internal data class ReminderTime(val hour: Int, val minute: Int) {
    fun todayMillis(now: Calendar = Calendar.getInstance()): Long {
        val today = now.clone() as Calendar
        today.set(Calendar.HOUR_OF_DAY, hour)
        today.set(Calendar.MINUTE, minute)
        today.set(Calendar.SECOND, 0)
        today.set(Calendar.MILLISECOND, 0)
        return today.timeInMillis
    }

    override fun toString(): String = String.format(Locale.ROOT, "%02d:%02d", hour, minute)

    companion object {
        private val format = Regex("([01][0-9]|2[0-3]):([0-5][0-9])")

        fun parse(text: String): ReminderTime? {
            val match = format.matchEntire(text) ?: return null
            val (hour, minute) = match.destructured
            return ReminderTime(hour.toInt(), minute.toInt())
        }
    }
}
