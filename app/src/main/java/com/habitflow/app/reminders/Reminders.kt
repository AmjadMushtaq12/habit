package com.habitflow.app.reminders

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.habitflow.app.MainActivity
import com.habitflow.app.data.*
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object Reminders {
    const val CHANNEL = "habit_reminders"
    const val ACTION_FIRE = "com.habitflow.app.FIRE"
    const val ACTION_COMPLETE = "com.habitflow.app.COMPLETE"

    fun createChannel(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "Habit reminders", NotificationManager.IMPORTANCE_DEFAULT)
            c.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun pending(c: Context, id: Long, action: String): PendingIntent {
        val code = if (action == ACTION_FIRE) id.toInt() else (id + 1_000_000L).toInt()
        val i = Intent(c, ReminderReceiver::class.java).setAction(action).putExtra("id", id)
        return PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Schedules the next daily reminder (inexact, battery friendly: no exact-alarm permission needed). */
    fun schedule(c: Context, h: Habit) {
        cancel(c, h.id)
        if (h.status != "ACTIVE" || h.reminderMinutes < 0) return
        var t = LocalDate.now().atTime(h.reminderMinutes / 60, h.reminderMinutes % 60)
        if (!t.isAfter(LocalDateTime.now())) t = t.plusDays(1)
        val ms = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        c.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pending(c, h.id, ACTION_FIRE))
    }

    fun cancel(c: Context, id: Long) {
        c.getSystemService(AlarmManager::class.java).cancel(pending(c, id, ACTION_FIRE))
    }

    fun notify(c: Context, h: Habit) {
        val nm = NotificationManagerCompat.from(c)
        if (!nm.areNotificationsEnabled()) return
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Time for: ${h.name}")
            .setContentText("Complete your habit today. Small habits, better days.")
            .setContentIntent(open).setAutoCancel(true)
            .addAction(0, "Complete", pending(c, h.id, ACTION_COMPLETE))
            .build()
        @Suppress("MissingPermission")
        nm.notify(h.id.toInt(), n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getLongExtra("id", 0L)
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = AppDb.get(c).dao()
                val h = dao.habit(id)
                if (h != null) {
                    val today = LocalDate.now()
                    val log = dao.log(h.id, today.toString())
                    if (i.action == Reminders.ACTION_COMPLETE) {
                        dao.upsertLog(HabitLog(habitId = h.id, date = today.toString(), progress = h.target,
                            completed = true, completedAt = System.currentTimeMillis()))
                        NotificationManagerCompat.from(c).cancel(h.id.toInt())
                    } else {
                        Reminders.schedule(c, h) // next day
                        val on = c.getSharedPreferences("hf", Context.MODE_PRIVATE).getBoolean("reminders", true)
                        if (on && h.status == "ACTIVE" && Logic.isScheduled(h, today) && log?.completed != true) Reminders.notify(c, h)
                    }
                }
            } finally {
                result.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (c.getSharedPreferences("hf", Context.MODE_PRIVATE).getBoolean("reminders", true))
                    AppDb.get(c).dao().habitsOnce().forEach { Reminders.schedule(c, it) }
            } finally {
                result.finish()
            }
        }
    }
}
