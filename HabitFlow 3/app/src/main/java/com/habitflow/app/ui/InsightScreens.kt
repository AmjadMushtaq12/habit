@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.habitflow.app.AppViewModel
import com.habitflow.app.data.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun InsightsScreen(vm: AppViewModel, nav: NavController) {
    val habits by vm.habits.collectAsState()
    val logs by vm.logs.collectAsState()
    var month by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val doneKeys = remember(logs) { logs.filter { it.completed }.map { it.habitId to it.date }.toSet() }
    val days = if (month) 30 else 7
    val range = (days - 1 downTo 0).map { today.minusDays(it.toLong()) }
    val stats = range.map { Logic.dayStats(habits, doneKeys, it) }
    val completed = stats.sumOf { it.first }
    val scheduled = stats.sumOf { it.second }
    val rate = if (scheduled == 0) 0 else completed * 100 / scheduled
    val active = habits.filter { it.status == "ACTIVE" }

    Page("Insights", null) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Week", !month) { month = false }
            Chip("Month${if (vm.premium) "" else " 🔒"}", month) { if (vm.premium) month = true else nav.navigate("premium") }
        }
        if (habits.isEmpty()) {
            EmptyState("📊", "Not enough data yet", "Complete some habits and your charts will appear here.", "Add a habit") { nav.navigate("edit/0") }
            return@Page
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(completed.toString() to "Completed", scheduled.toString() to "Scheduled", "$rate%" to "Completion rate").forEach { (v, l) ->
                HFCard(Modifier.weight(1f)) { Text(v, fontWeight = FontWeight.Bold, fontSize = 22.sp); Muted(l) }
            }
        }
        val last7 = range.takeLast(7).zip(stats.takeLast(7))
        HFCard {
            Text("Last 7 days", fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().height(130.dp).padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                last7.forEach { (d, s) ->
                    val p = if (s.second == 0) 0f else s.first / s.second.toFloat()
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Box(Modifier.fillMaxWidth(0.6f).height((90 * p).dp.coerceAtLeast(4.dp)).clip(RoundedCornerShape(6.dp)).background(if (s.second == 0) MaterialTheme.colorScheme.surfaceVariant else HFPrimary))
                        Muted(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2))
                    }
                }
            }
        }
        HFCard {
            Text("Activity (last 28 days)", fontWeight = FontWeight.Bold)
            val grid = (27 downTo 0).map { today.minusDays(it.toLong()) }
            grid.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEach { d ->
                        val (c, s) = Logic.dayStats(habits, doneKeys, d)
                        val p = if (s == 0) 0f else c / s.toFloat()
                        Box(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(8.dp)).background(
                            if (s == 0) MaterialTheme.colorScheme.surfaceVariant else HFGreen.copy(alpha = 0.2f + 0.8f * p)))
                    }
                }
            }
        }
        Section("Habit performance")
        if (!vm.premium) HFCard(onClick = { nav.navigate("premium") }) { Text("🔒 Detailed per-habit reports are a Premium feature", fontWeight = FontWeight.SemiBold) }
        else {
            val perf = active.map { h ->
                var s = 0; var c = 0
                range.forEach { d -> if (Logic.isScheduled(h, d)) { s++; if ((h.id to d.toString()) in doneKeys) c++ } }
                Triple(h, c, s)
            }
            perf.forEach { (h, c, s) ->
                HFCard { Row { Text("${h.icon} ${h.name}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(if (s == 0) "–" else "${c * 100 / s}%") } }
            }
            perf.filter { it.third > 0 }.let { l ->
                val best = l.maxByOrNull { it.second.toFloat() / it.third }
                val worst = l.minByOrNull { it.second.toFloat() / it.third }
                if (best != null && worst != null && best.first.id != worst.first.id) {
                    Muted("Most consistent: ${best.first.name}. Least consistent: ${worst.first.name}.")
                }
            }
        }
        HFCard(onClick = { nav.navigate("achievements") }) { Text("🏆 Achievements", fontWeight = FontWeight.SemiBold) }
        AdBanner(vm.premium) // slot: INSIGHTS_BANNER
    }
}

@Composable
fun AchievementsScreen(vm: AppViewModel, nav: NavController) {
    val habits by vm.habits.collectAsState()
    val logs by vm.logs.collectAsState()
    val streaks by vm.streaks.collectAsState()
    val today = LocalDate.now()
    val total = logs.count { it.completed }
    val best = streaks.values.maxOfOrNull { it.second } ?: 0
    val doneKeys = logs.filter { it.completed }.map { it.habitId to it.date }.toSet()
    val perfect = (0..11).any { w ->
        val monday = today.minusWeeks(w.toLong()).with(DayOfWeek.MONDAY)
        Logic.perfectWeek(habits, doneKeys, monday, today)
    }
    val items = listOf(
        Triple("First habit completed", total >= 1, "$total/1"),
        Triple("Three-day streak", best >= 3, "$best/3"),
        Triple("Seven-day streak", best >= 7, "$best/7"),
        Triple("Thirty-day streak", best >= 30, "$best/30"),
        Triple("One hundred completions", total >= 100, "$total/100"),
        Triple("Perfect week", perfect, if (perfect) "Done" else "Every habit, every day")
    )
    Page("Achievements", { nav.popBackStack() }) {
        items.forEach { (t, ok, p) ->
            HFCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(if (ok) "🏅" else "🔒", fontSize = 28.sp)
                    Column(Modifier.weight(1f)) { Text(t, fontWeight = FontWeight.SemiBold); Muted(if (ok) "Unlocked" else p) }
                }
            }
        }
    }
}

@Composable
fun JournalScreen(vm: AppViewModel, nav: NavController) {
    val entries by vm.journal.collectAsState()
    val today = LocalDate.now().toString()
    val current = entries.firstOrNull { it.date == today }
    var mood by remember(current) { mutableIntStateOf(current?.mood ?: 4) }
    var notes by remember(current) { mutableStateOf(current?.notes ?: "") }
    var editDate by remember { mutableStateOf(today) }
    var msg by remember { mutableStateOf<String?>(null) }
    Page("Journal", { nav.popBackStack() }) {
        Text("How are you today?", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MOODS.forEachIndexed { i, e ->
                FilterChip(selected = mood == i + 1, onClick = { mood = i + 1 }, label = { Text(e, fontSize = 22.sp) })
            }
        }
        Muted(MOOD_NAMES[mood - 1])
        OutlinedTextField(notes, { notes = it }, label = { Text("Journal entry for $editDate") }, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp))
        msg?.let { Text(it, color = HFGreen) }
        PrimaryButton("Save entry") {
            if (vm.canAddJournal(editDate)) { vm.saveJournal(editDate, mood, notes.trim()); msg = "Saved." }
            else nav.navigate("premium")
        }
        Muted("Entries are private. They stay on your device and are never used in analytics or shared.")
        if (entries.size >= 2) {
            HFCard {
                Text("Mood history", fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().height(90.dp).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                    entries.take(14).reversed().forEach { e ->
                        Box(Modifier.weight(1f).height((16 * e.mood).dp).clip(RoundedCornerShape(4.dp)).background(HFPrimary))
                    }
                }
            }
        }
        Section("Previous entries")
        if (entries.isEmpty()) Muted("No entries yet.")
        entries.forEach { e ->
            HFCard(onClick = { editDate = e.date; mood = e.mood; notes = e.notes; msg = null }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(MOODS[e.mood - 1], fontSize = 26.sp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(e.date, fontWeight = FontWeight.SemiBold)
                        if (e.notes.isNotBlank()) Muted(e.notes.take(80))
                    }
                    TextButton(onClick = { vm.deleteJournal(e.id) }) { Text("Delete", color = HFRed) }
                }
            }
        }
    }
}
