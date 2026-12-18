package com.habitflow.app.data

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** JSON export/import of all user data (journal included, so keep exports private). */
object Backup {
    suspend fun export(dao: AppDao): String {
        val o = JSONObject().put("app", "HabitFlow").put("version", 1)
        o.put("habits", JSONArray().apply {
            dao.habitsOnce().forEach { h ->
                put(JSONObject().put("id", h.id).put("name", h.name).put("description", h.description).put("icon", h.icon)
                    .put("color", h.color).put("category", h.category).put("measurable", h.measurable).put("target", h.target)
                    .put("unit", h.unit).put("daysMask", h.daysMask).put("startDate", h.startDate)
                    .put("endDate", h.endDate ?: JSONObject.NULL).put("status", h.status).put("tiny", h.tiny)
                    .put("reminderMinutes", h.reminderMinutes).put("notes", h.notes).put("createdAt", h.createdAt))
            }
        })
        o.put("logs", JSONArray().apply {
            dao.logsOnce().forEach { l ->
                put(JSONObject().put("id", l.id).put("habitId", l.habitId).put("date", l.date).put("progress", l.progress)
                    .put("completed", l.completed).put("tiny", l.tiny).put("completedAt", l.completedAt))
            }
        })
        o.put("routines", JSONArray().apply {
            dao.routinesOnce().forEach { r ->
                put(JSONObject().put("id", r.id).put("name", r.name).put("description", r.description)
                    .put("daysMask", r.daysMask).put("enabled", r.enabled))
            }
        })
        o.put("steps", JSONArray().apply {
            dao.stepsOnce().forEach { s ->
                put(JSONObject().put("id", s.id).put("routineId", s.routineId).put("title", s.title)
                    .put("minutes", s.minutes).put("position", s.position))
            }
        })
        o.put("routineLogs", JSONArray().apply {
            dao.routineLogsOnce().forEach { l -> put(JSONObject().put("id", l.id).put("routineId", l.routineId).put("date", l.date)) }
        })
        o.put("journal", JSONArray().apply {
            dao.journalOnce().forEach { j -> put(JSONObject().put("id", j.id).put("date", j.date).put("mood", j.mood).put("notes", j.notes)) }
        })
        return o.toString(2)
    }

    /** Replaces all current data. Returns false (and changes nothing) if the file is not valid. */
    suspend fun import(db: AppDb, json: String): Boolean {
        return try {
            val o = JSONObject(json)
            if (o.optString("app") != "HabitFlow") return false
            fun <T> list(key: String, f: (JSONObject) -> T): List<T> {
                val a = o.optJSONArray(key) ?: JSONArray()
                return (0 until a.length()).map { f(a.getJSONObject(it)) }
            }
            val habits = list("habits") { j ->
                Habit(j.getLong("id"), j.getString("name"), j.optString("description"), j.optString("icon", "⭐"),
                    j.optLong("color", 0xFF6C63FF), j.optString("category", "Health"), j.optBoolean("measurable"),
                    j.optInt("target", 1), j.optString("unit"), j.optInt("daysMask", 127), j.getString("startDate"),
                    if (j.isNull("endDate")) null else j.getString("endDate"), j.optString("status", "ACTIVE"),
                    j.optString("tiny"), j.optInt("reminderMinutes", -1), j.optString("notes"), j.optLong("createdAt"))
            }
            val logs = list("logs") { j ->
                HabitLog(j.getLong("id"), j.getLong("habitId"), j.getString("date"), j.optInt("progress"),
                    j.optBoolean("completed"), j.optBoolean("tiny"), j.optLong("completedAt"))
            }
            val routines = list("routines") { j ->
                Routine(j.getLong("id"), j.getString("name"), j.optString("description"), j.optInt("daysMask", 127), j.optBoolean("enabled", true))
            }
            val steps = list("steps") { j ->
                RoutineStep(j.getLong("id"), j.getLong("routineId"), j.getString("title"), j.optInt("minutes", 1), j.optInt("position"))
            }
            val rlogs = list("routineLogs") { j -> RoutineLog(j.getLong("id"), j.getLong("routineId"), j.getString("date")) }
            val journal = list("journal") { j -> JournalEntry(j.getLong("id"), j.getString("date"), j.getInt("mood"), j.optString("notes")) }
            val dao = db.dao()
            withContext(Dispatchers.IO) { db.clearAllTables() }
            db.withTransaction {
                dao.putHabits(habits); dao.putLogs(logs); dao.putRoutines(routines)
                dao.putSteps(steps); dao.putRoutineLogs(rlogs); dao.putJournal(journal)
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}
