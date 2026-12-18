@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.habitflow.app.AppViewModel
import com.habitflow.app.data.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HabitRow(h: Habit, log: HabitLog?, streak: Int, today: String, vm: AppViewModel, onOpen: () -> Unit) {
    val done = log?.completed == true
    HFCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color(h.color).copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Text(h.icon, fontSize = 22.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(h.name, fontWeight = FontWeight.SemiBold)
                val sub = buildList {
                    if (h.reminderMinutes >= 0) add(fmtTime(h.reminderMinutes))
                    if (h.measurable) add("${log?.progress ?: 0}/${h.target} ${h.unit}")
                    if (streak > 0) add("$streak-day streak")
                }.joinToString(" · ")
                if (sub.isNotEmpty()) Muted(sub)
                if (!done && h.tiny.isNotBlank()) {
                    Text("Short on time? Tiny: ${h.tiny}", color = HFPrimary, fontSize = 12.sp,
                        modifier = Modifier.clickable { vm.tinyDone(h, today) }.padding(vertical = 4.dp))
                }
            }
            if (h.measurable && !done) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { vm.setProgress(h, today, (log?.progress ?: 0) - 1) }) { Text("−", fontSize = 20.sp) }
                    TextButton(onClick = { vm.setProgress(h, today, (log?.progress ?: 0) + 1) }) { Text("+", fontSize = 20.sp) }
                }
            } else {
                Box(Modifier.size(44.dp).clickable { vm.toggle(h, today) }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(if (done) HFGreen else Color.Transparent)
                        .then(if (done) Modifier else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)),
                        contentAlignment = Alignment.Center) { if (done) Text("✓", color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun HomeScreen(vm: AppViewModel, nav: NavController) {
    val habits by vm.habits.collectAsState()
    val logs by vm.logs.collectAsState()
    val streaks by vm.streaks.collectAsState()
    val routines by vm.routines.collectAsState()
    val steps by vm.steps.collectAsState()
    val rlogs by vm.routineLogs.collectAsState()
    val ctx = LocalContext.current
    val today = LocalDate.now()
    val ts = today.toString()

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(habits.size) {
        if (Build.VERSION.SDK_INT >= 33 && habits.any { it.reminderMinutes >= 0 } &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val active = habits.filter { it.status == "ACTIVE" && Logic.isScheduled(it, today) }
    val todayLogs = logs.filter { it.date == ts }.associateBy { it.habitId }
    val done = active.count { todayLogs[it.id]?.completed == true }
    val pct = if (active.isEmpty()) 0f else done / active.size.toFloat()
    val hour = LocalTime.now().hour
    val greet = if (hour < 12) "Good morning" else if (hour < 18) "Good afternoon" else "Good evening"
    val name = vm.userName.ifBlank { "there" }

    Page("$greet, $name", null) {
        Muted(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")))
        HFCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Ring(pct, 92.dp, MaterialTheme.colorScheme.surfaceVariant, HFPrimary)
                    Text("${(pct * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
                Column {
                    Text("Today’s progress", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Muted("$done of ${active.size} habits completed")
                    if (active.isNotEmpty() && done == active.size) Text("All done. Great work!", color = HFGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Section("Today’s habits")
        if (active.isEmpty()) {
            if (habits.none { it.status == "ACTIVE" })
                EmptyState("🌱", "Your day starts here", "Add your first habit or start from a template.", "Add my first habit") { nav.navigate("edit/0") }
            else Muted("Nothing scheduled today. Enjoy your rest day.")
        }
        active.forEach { h -> HabitRow(h, todayLogs[h.id], streaks[h.id]?.first ?: 0, ts, vm) { nav.navigate("habit/${h.id}") } }

        val dueRoutines = routines.filter { it.enabled && (it.daysMask and (1 shl (today.dayOfWeek.value - 1))) != 0 && steps.any { s -> s.routineId == it.id } }
        if (dueRoutines.isNotEmpty()) Section("Today’s routines")
        dueRoutines.forEach { r ->
            val finished = rlogs.any { it.routineId == r.id && it.date == ts }
            HFCard(onClick = { nav.navigate("run/${r.id}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name, fontWeight = FontWeight.SemiBold)
                        Muted("${steps.count { it.routineId == r.id }} steps · ${steps.filter { it.routineId == r.id }.sumOf { it.minutes }} min")
                    }
                    Text(if (finished) "Done ✓" else "Start", color = if (finished) HFGreen else HFPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        Section("Streaks")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                (streaks.values.maxOfOrNull { it.first } ?: 0).toString() to "Current streak",
                (streaks.values.maxOfOrNull { it.second } ?: 0).toString() to "Best streak",
                logs.count { it.completed }.toString() to "Total completed"
            ).forEach { (v, l) ->
                HFCard(Modifier.weight(1f)) { Text(v, fontWeight = FontWeight.Bold, fontSize = 22.sp); Muted(l) }
            }
        }
        Section("Quick actions")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = { if (vm.canAddHabit()) nav.navigate("edit/0") else nav.navigate("premium") }, label = { Text("+ Habit") })
            AssistChip(onClick = { nav.navigate("routineEdit/0") }, label = { Text("+ Routine") })
            AssistChip(onClick = { nav.navigate("journal") }, label = { Text("Journal") })
            AssistChip(onClick = { nav.navigate("insights") }, label = { Text("Statistics") })
        }
        HFCard { Text(QUOTES[today.dayOfYear % QUOTES.size], color = HFPrimary, fontWeight = FontWeight.Medium) }
        AdBanner(vm.premium) // slot: HOME_BANNER
    }
}
