package com.habitflow.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.habitflow.app.data.*
import com.habitflow.app.reminders.Reminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx = app.applicationContext
    val db = AppDb.get(ctx)
    val dao = db.dao()
    private val prefs = ctx.getSharedPreferences("hf", Context.MODE_PRIVATE)

    private fun <T> Flow<T>.hot(init: T): StateFlow<T> = stateIn(viewModelScope, SharingStarted.Eagerly, init)

    val habits = dao.habits().hot(emptyList())
    val logs = dao.logs().hot(emptyList())
    val routines = dao.routines().hot(emptyList())
    val steps = dao.steps().hot(emptyList())
    val routineLogs = dao.routineLogs().hot(emptyList())
    val journal = dao.journal().hot(emptyList())

    /** habitId -> (current streak, best streak). Computed from stored logs only. */
    val streaks = combine(habits, logs) { hs, ls ->
        val byHabit = ls.filter { it.completed }.groupBy { it.habitId }
        val t = LocalDate.now()
        hs.associate { h -> h.id to Logic.streaks(h, byHabit[h.id].orEmpty().map { it.date }.toSet(), t) }
    }.hot(emptyMap())

    // ---- settings (SharedPreferences) ----
    var onboarded by mutableStateOf(prefs.getBoolean("onboarded", false))
        private set
    var userName by mutableStateOf(prefs.getString("name", "") ?: "")
        private set
    var theme by mutableIntStateOf(prefs.getInt("theme", 0))
        private set          // 0 system, 1 light, 2 dark
    var remindersOn by mutableStateOf(prefs.getBoolean("reminders", true))
        private set
    var premium by mutableStateOf(prefs.getBoolean("premium", false))
        private set
    private var runs = prefs.getInt("runs", 0)

    fun finishOnboarding() { onboarded = true; prefs.edit().putBoolean("onboarded", true).apply() }
    fun setName(n: String) { userName = n; prefs.edit().putString("name", n).apply() }
    fun setTheme(t: Int) { theme = t; prefs.edit().putInt("theme", t).apply() }
    fun setReminders(on: Boolean) {
        remindersOn = on; prefs.edit().putBoolean("reminders", on).apply()
        viewModelScope.launch { dao.habitsOnce().forEach { reschedule(it) } }
    }
    /** Premium is only unlocked by a verified purchase (see BillingManager TODO). Debug builds can toggle it for testing. */
    fun debugSetPremium(on: Boolean) { if (BuildConfig.DEBUG) { premium = on; prefs.edit().putBoolean("premium", on).apply() } }
    fun nextRunShowsAd(): Boolean { runs++; prefs.edit().putInt("runs", runs).apply(); return !premium && runs % 3 == 0 }

    fun canAddHabit() = premium || habits.value.count { it.status == "ACTIVE" } < FREE_HABITS
    fun canAddRoutine() = premium || routines.value.size < FREE_ROUTINES
    fun canAddJournal(date: String) = premium || journal.value.size < FREE_JOURNAL || journal.value.any { it.date == date }

    private fun reschedule(h: Habit) { if (remindersOn) Reminders.schedule(ctx, h) else Reminders.cancel(ctx, h.id) }

    // ---- habits ----
    fun saveHabit(h: Habit, done: (Long) -> Unit = {}) = viewModelScope.launch {
        val id = if (h.id == 0L) dao.insertHabit(h) else { dao.updateHabit(h); h.id }
        reschedule(h.copy(id = id)); done(id)
    }
    fun addTemplate(t: Tpl, reminder: Int = -1) = saveHabit(
        Habit(name = t.name, description = t.desc, icon = t.icon, category = t.category, measurable = t.measurable,
            target = t.target, unit = t.unit, startDate = LocalDate.now().toString(), reminderMinutes = reminder)
    )
    fun setStatus(h: Habit, status: String) = viewModelScope.launch {
        val n = h.copy(status = status); dao.updateHabit(n); reschedule(n)
    }
    fun deleteHabit(h: Habit) = viewModelScope.launch { Reminders.cancel(ctx, h.id); dao.deleteHabit(h.id) }

    fun toggle(h: Habit, date: String) = viewModelScope.launch {
        if (dao.log(h.id, date)?.completed == true) dao.deleteLog(h.id, date)
        else dao.upsertLog(HabitLog(habitId = h.id, date = date, progress = h.target, completed = true, completedAt = System.currentTimeMillis()))
    }
    fun setProgress(h: Habit, date: String, value: Int) = viewModelScope.launch {
        val v = value.coerceAtLeast(0)
        if (v == 0) dao.deleteLog(h.id, date)
        else dao.upsertLog(HabitLog(habitId = h.id, date = date, progress = v, completed = v >= h.target, completedAt = System.currentTimeMillis()))
    }
    fun tinyDone(h: Habit, date: String) = viewModelScope.launch {
        dao.upsertLog(HabitLog(habitId = h.id, date = date, progress = h.target, completed = true, tiny = true, completedAt = System.currentTimeMillis()))
    }

    // ---- routines ----
    fun saveRoutine(r: Routine, items: List<Pair<String, Int>>, done: () -> Unit = {}) = viewModelScope.launch {
        db.withTransaction {
            val id = if (r.id == 0L) dao.insertRoutine(r) else { dao.updateRoutine(r); r.id }
            dao.deleteSteps(id)
            dao.insertSteps(items.mapIndexed { i, s -> RoutineStep(routineId = id, title = s.first, minutes = s.second, position = i) })
        }
        done()
    }
    fun addRoutineTemplate(t: RoutineTpl) = saveRoutine(Routine(name = t.name), t.steps)
    fun deleteRoutine(id: Long) = viewModelScope.launch { dao.deleteRoutine(id) }
    fun setRoutineEnabled(r: Routine, on: Boolean) = viewModelScope.launch { dao.updateRoutine(r.copy(enabled = on)) }
    fun completeRoutine(id: Long) = viewModelScope.launch { dao.insertRoutineLog(RoutineLog(routineId = id, date = LocalDate.now().toString())) }

    // ---- journal ----
    fun saveJournal(date: String, mood: Int, notes: String) = viewModelScope.launch {
        val old = journal.value.firstOrNull { it.date == date }
        dao.upsertJournal(JournalEntry(id = old?.id ?: 0, date = date, mood = mood, notes = notes))
    }
    fun deleteJournal(id: Long) = viewModelScope.launch { dao.deleteJournal(id) }

    // ---- data management ----
    suspend fun exportJson(): String = Backup.export(dao)
    fun importJson(json: String, done: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = Backup.import(db, json)
        if (ok) dao.habitsOnce().forEach { reschedule(it) }
        done(ok)
    }
    fun deleteAll(done: () -> Unit) = viewModelScope.launch {
        withContext(Dispatchers.IO) {
            dao.habitsOnce().forEach { Reminders.cancel(ctx, it.id) }
            db.clearAllTables()
        }
        prefs.edit().clear().apply()
        onboarded = false; userName = ""; theme = 0; remindersOn = true; premium = false; runs = 0
        done()
    }
}
