package com.habitflow.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM habits ORDER BY createdAt DESC") fun habits(): Flow<List<Habit>>
    @Query("SELECT * FROM habits") suspend fun habitsOnce(): List<Habit>
    @Query("SELECT * FROM habits WHERE id = :id") suspend fun habit(id: Long): Habit?
    @Insert suspend fun insertHabit(h: Habit): Long
    @Update suspend fun updateHabit(h: Habit)
    @Query("DELETE FROM habits WHERE id = :id") suspend fun deleteHabit(id: Long)

    @Query("SELECT * FROM habit_logs") fun logs(): Flow<List<HabitLog>>
    @Query("SELECT * FROM habit_logs") suspend fun logsOnce(): List<HabitLog>
    @Query("SELECT * FROM habit_logs WHERE habitId = :h AND date = :d") suspend fun log(h: Long, d: String): HabitLog?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertLog(l: HabitLog)
    @Query("DELETE FROM habit_logs WHERE habitId = :h AND date = :d") suspend fun deleteLog(h: Long, d: String)

    @Query("SELECT * FROM routines") fun routines(): Flow<List<Routine>>
    @Query("SELECT * FROM routines") suspend fun routinesOnce(): List<Routine>
    @Insert suspend fun insertRoutine(r: Routine): Long
    @Update suspend fun updateRoutine(r: Routine)
    @Query("DELETE FROM routines WHERE id = :id") suspend fun deleteRoutine(id: Long)
    @Query("SELECT * FROM routine_steps ORDER BY routineId, position") fun steps(): Flow<List<RoutineStep>>
    @Query("SELECT * FROM routine_steps") suspend fun stepsOnce(): List<RoutineStep>
    @Insert suspend fun insertSteps(l: List<RoutineStep>)
    @Query("DELETE FROM routine_steps WHERE routineId = :id") suspend fun deleteSteps(id: Long)
    @Query("SELECT * FROM routine_logs") fun routineLogs(): Flow<List<RoutineLog>>
    @Query("SELECT * FROM routine_logs") suspend fun routineLogsOnce(): List<RoutineLog>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertRoutineLog(l: RoutineLog)

    @Query("SELECT * FROM journal ORDER BY date DESC") fun journal(): Flow<List<JournalEntry>>
    @Query("SELECT * FROM journal") suspend fun journalOnce(): List<JournalEntry>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertJournal(e: JournalEntry)
    @Query("DELETE FROM journal WHERE id = :id") suspend fun deleteJournal(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putHabits(l: List<Habit>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putLogs(l: List<HabitLog>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putRoutines(l: List<Routine>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSteps(l: List<RoutineStep>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putRoutineLogs(l: List<RoutineLog>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putJournal(l: List<JournalEntry>)
}

@Database(
    entities = [Habit::class, HabitLog::class, Routine::class, RoutineStep::class, RoutineLog::class, JournalEntry::class],
    version = 1, exportSchema = false
)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile private var instance: AppDb? = null
        fun get(c: Context): AppDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "habitflow.db").build().also { instance = it }
        }
    }
}
