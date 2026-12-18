package com.habitflow.app.data

import java.time.LocalDate

/** Pure functions: no Android dependencies, easy to unit test. */
object Logic {
    /** Is the habit scheduled on this local date? Respects start/end date and weekdays. */
    fun isScheduled(h: Habit, d: LocalDate): Boolean {
        if (d.isBefore(LocalDate.parse(h.startDate))) return false
        val end = h.endDate
        if (end != null && d.isAfter(LocalDate.parse(end))) return false
        return (h.daysMask and (1 shl (d.dayOfWeek.value - 1))) != 0
    }

    /**
     * Returns (currentStreak, bestStreak). Non-scheduled days never break a streak.
     * Today does not break the streak until the day is over.
     */
    fun streaks(h: Habit, done: Set<String>, today: LocalDate): Pair<Int, Int> {
        var d = LocalDate.parse(h.startDate)
        val min = today.minusDays(3650)
        if (d.isBefore(min)) d = min
        var run = 0
        var best = 0
        while (!d.isAfter(today)) {
            if (isScheduled(h, d)) {
                if (d.toString() in done) {
                    run++
                    if (run > best) best = run
                } else if (d != today) {
                    run = 0
                }
            }
            d = d.plusDays(1)
        }
        return Pair(run, best)
    }

    /** (completed, scheduled) over ACTIVE habits on a date. */
    fun dayStats(habits: List<Habit>, doneKeys: Set<Pair<Long, String>>, d: LocalDate): Pair<Int, Int> {
        var scheduled = 0
        var completed = 0
        for (h in habits) {
            if (h.status == "ACTIVE" && isScheduled(h, d)) {
                scheduled++
                if ((h.id to d.toString()) in doneKeys) completed++
            }
        }
        return Pair(completed, scheduled)
    }

    /** True if every scheduled habit was completed on every day of the Monday-based week up to today. */
    fun perfectWeek(habits: List<Habit>, doneKeys: Set<Pair<Long, String>>, monday: LocalDate, today: LocalDate): Boolean {
        var total = 0
        for (i in 0..6) {
            val d = monday.plusDays(i.toLong())
            if (d.isAfter(today)) return false
            val (c, s) = dayStats(habits, doneKeys, d)
            if (c < s) return false
            total += s
        }
        return total > 0
    }
}
