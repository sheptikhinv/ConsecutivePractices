package dev.gm05.consecutivepractices

import dev.gm05.consecutivepractices.domain.ReminderTime
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderTimeTest {
    @Test
    fun acceptsOnlyHoursAndMinutesInRange() {
        assertEquals(ReminderTime(0, 0), ReminderTime.parse("00:00"))
        assertEquals(ReminderTime(23, 59), ReminderTime.parse("23:59"))
        assertEquals("08:05", ReminderTime(8, 5).toString())
        listOf("", "8:05", "08:5", "24:00", "12:60", "08.05", "08:05 ").forEach {
            assertNull(ReminderTime.parse(it))
        }
    }

    @Test
    fun pastTimeStaysOnTheCurrentDate() {
        val now = Calendar.getInstance(TimeZone.getTimeZone("GMT+05:00")).apply {
            set(2026, Calendar.DECEMBER, 21, 22, 30, 45)
            set(Calendar.MILLISECOND, 0)
        }
        val expected = Calendar.getInstance(now.timeZone).apply {
            clear()
            set(2026, Calendar.DECEMBER, 21, 8, 5)
        }
        assertEquals(expected.timeInMillis, ReminderTime(8, 5).todayMillis(now))
    }
}
