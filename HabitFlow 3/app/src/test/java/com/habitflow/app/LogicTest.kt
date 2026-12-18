package com.habitflow.app

import com.habitflow.app.data.Habit
import com.habitflow.app.data.Logic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    private val today = LocalDate.of(2026, 11, 18) // a Wednesday
    private fun habit(mask: Int = 127) = Habit(name = "t", startDate = "2026-11-01", daysMask = mask)

    @Test fun dailyStreakCountsConsecutiveDays() {
        val done = (14..18).map { "2026-11-$it" }.toSet()
        assertEquals(Pair(5, 5), Logic.streaks(habit(), done, today))
    }

    @Test fun todayNotDoneDoesNotBreakStreak() {
        val done = (14..17).map { "2026-11-$it" }.toSet()
        assertEquals(4, Logic.streaks(habit(), done, today).first)
    }

    @Test fun missedDayBreaksStreak() {
        val done = setOf("2026-11-14", "2026-11-15", "2026-11-17", "2026-11-18")
        assertEquals(Pair(2, 2), Logic.streaks(habit(), done, today))
    }

    @Test fun nonScheduledDaysDoNotBreakStreak() {
        val monWedFri = 1 or 4 or 16
        val done = setOf("2026-11-13", "2026-11-16", "2026-11-18") // Fri, Mon, Wed
        assertEquals(3, Logic.streaks(habit(monWedFri), done, today).first)
    }

    @Test fun scheduleRespectsStartAndWeekdays() {
        val h = habit(1) // Mondays only
        assertTrue(Logic.isScheduled(h, LocalDate.of(2026, 11, 2)))
        assertFalse(Logic.isScheduled(h, LocalDate.of(2026, 11, 3)))
        assertFalse(Logic.isScheduled(h, LocalDate.of(2026, 10, 26)))
    }
}
