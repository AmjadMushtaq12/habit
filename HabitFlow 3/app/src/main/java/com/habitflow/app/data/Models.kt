package com.habitflow.app.data

import androidx.room.*

const val FREE_HABITS = 10
const val FREE_ROUTINES = 3
const val FREE_JOURNAL = 30

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val icon: String = "⭐",
    val color: Long = 0xFF6C63FF,
    val category: String = "Health",
    val measurable: Boolean = false,
    val target: Int = 1,
    val unit: String = "",
    val daysMask: Int = 127,            // bit 0 = Monday ... bit 6 = Sunday
    val startDate: String,              // ISO yyyy-MM-dd (user's local date)
    val endDate: String? = null,
    val status: String = "ACTIVE",      // ACTIVE | PAUSED | ARCHIVED
    val tiny: String = "",              // optional "tiny version" of the habit
    val reminderMinutes: Int = -1,      // minutes after midnight, -1 = none
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [ForeignKey(entity = Habit::class, parentColumns = ["id"], childColumns = ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["habitId", "date"], unique = true)]
)
data class HabitLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: String,
    val progress: Int = 0,
    val completed: Boolean = false,
    val tiny: Boolean = false,
    val completedAt: Long = 0
)

@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val daysMask: Int = 127,
    val enabled: Boolean = true
)

@Entity(
    tableName = "routine_steps",
    foreignKeys = [ForeignKey(entity = Routine::class, parentColumns = ["id"], childColumns = ["routineId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("routineId")]
)
data class RoutineStep(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val title: String,
    val minutes: Int = 1,
    val position: Int = 0
)

@Entity(
    tableName = "routine_logs",
    foreignKeys = [ForeignKey(entity = Routine::class, parentColumns = ["id"], childColumns = ["routineId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["routineId", "date"], unique = true)]
)
data class RoutineLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val date: String
)

@Entity(tableName = "journal", indices = [Index(value = ["date"], unique = true)])
data class JournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val mood: Int,                      // 1 (very bad) .. 5 (excellent)
    val notes: String = ""
)
