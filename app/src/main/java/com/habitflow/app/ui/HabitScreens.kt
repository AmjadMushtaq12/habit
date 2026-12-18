@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui

import android.app.TimePickerDialog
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
import androidx.navigation.NavController
import com.habitflow.app.AppViewModel
import com.habitflow.app.data.*
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun HabitsScreen(vm: AppViewModel, nav: NavController) {
    val habits by vm.habits.collectAsState()
    val streaks by vm.streaks.collectAsState()
    var query by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("All") }
    var status by remember { mutableStateOf("ACTIVE") }
    val shown = habits.filter {
        (if (status == "ACTIVE") it.status != "ARCHIVED" else it.status == "ARCHIVED") &&
            (cat == "All" || it.category == cat) && it.name.contains(query, ignoreCase = true)
    }
    Box(Modifier.fillMaxSize()) {
        Page("Habits", null) {
            OutlinedTextField(query, { query = it }, label = { Text("Search habits") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Active", status == "ACTIVE") { status = "ACTIVE" }
                Chip("Archived", status == "ARCHIVED") { status = "ARCHIVED" }
                Chip("All categories", cat == "All") { cat = "All" }
                CATEGORIES.filter { c -> habits.any { it.category == c } }.forEach { c -> Chip(c, cat == c) { cat = c } }
            }
            if (shown.isEmpty()) EmptyState("📋", "No habits here", "Add a habit or pick one from the templates.", "Browse templates") { nav.navigate("templates") }
            shown.forEach { h ->
                HFCard(onClick = { nav.navigate("habit/${h.id}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(h.icon, fontSize = 26.sp)
                        Column(Modifier.weight(1f)) {
                            Text(h.name, fontWeight = FontWeight.SemiBold)
                            Muted("${h.category} · ${if (h.daysMask == 127) "every day" else "selected days"}")
                        }
                        when (h.status) {
                            "PAUSED" -> Text("Paused", color = HFAmber, fontWeight = FontWeight.Bold)
                            "ARCHIVED" -> Text("Archived", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else -> Text("${streaks[h.id]?.first ?: 0}-day streak", color = HFGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
            Button(onClick = { nav.navigate("templates") }, modifier = Modifier.fillMaxWidth()) { Text("Habit templates") }
            AdBanner(vm.premium) // slot: HABITS_BANNER
        }
        FloatingActionButton(onClick = { if (vm.canAddHabit()) nav.navigate("edit/0") else nav.navigate("premium") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp), containerColor = HFPrimary, contentColor = Color.White) { Text("+", fontSize = 24.sp) }
    }
}

@Composable
fun HabitEditScreen(vm: AppViewModel, nav: NavController, id: Long) {
    val habits by vm.habits.collectAsState()
    val existing = habits.firstOrNull { it.id == id }
    if (id != 0L && existing == null) { Page("Edit habit", { nav.popBackStack() }) { Muted("Loading…") }; return }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var icon by remember { mutableStateOf(existing?.icon ?: HABIT_ICONS[0]) }
    var color by remember { mutableLongStateOf(existing?.color ?: HABIT_COLORS[0]) }
    var cat by remember { mutableStateOf(existing?.category ?: "Health") }
    var measurable by remember { mutableStateOf(existing?.measurable ?: false) }
    var target by remember { mutableStateOf((existing?.target ?: 1).toString()) }
    var unit by remember { mutableStateOf(existing?.unit ?: "") }
    var mask by remember { mutableIntStateOf(existing?.daysMask ?: 127) }
    var tiny by remember { mutableStateOf(existing?.tiny ?: "") }
    var reminder by remember { mutableIntStateOf(existing?.reminderMinutes ?: -1) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current

    Page(if (existing == null) "New habit" else "Edit habit", { nav.popBackStack() }) {
        OutlinedTextField(name, { name = it }, label = { Text("Habit name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), isError = error != null && name.isBlank())
        OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
        Section("Icon")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { HABIT_ICONS.forEach { i -> Chip(i, icon == i) { icon = i } } }
        Section("Color")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HABIT_COLORS.forEach { c ->
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color(c)).clickable { color = c }, contentAlignment = Alignment.Center) {
                    if (color == c) Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        Section("Category")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { CATEGORIES.forEach { c -> Chip(c, cat == c) { cat = c } } }
        Section("Type")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Completion", !measurable) { measurable = false }
            Chip("Measurable", measurable) { measurable = true }
        }
        if (measurable) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(target, { target = it.filter { c -> c.isDigit() }.take(6) }, label = { Text("Daily target") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Section("Repeat on")
        DaysPicker(mask) { mask = it }
        OutlinedTextField(tiny, { tiny = it }, label = { Text("Tiny version (optional)") }, supportingText = { Text("A tiny version still counts and keeps your streak.") }, modifier = Modifier.fillMaxWidth())
        Section("Reminder")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val m = if (reminder < 0) 540 else reminder
                TimePickerDialog(ctx, { _, hh, mm -> reminder = hh * 60 + mm }, m / 60, m % 60, true).show()
            }) { Text(fmtTime(reminder)) }
            if (reminder >= 0) TextButton(onClick = { reminder = -1 }) { Text("Clear") }
        }
        OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        PrimaryButton("Save habit") {
            val t = target.toIntOrNull() ?: 0
            when {
                name.isBlank() -> error = "Habit name is required."
                mask == 0 -> error = "Choose at least one day."
                measurable && t < 1 -> error = "Daily target must be at least 1."
                existing == null && !vm.canAddHabit() -> nav.navigate("premium")
                else -> {
                    val h = (existing ?: Habit(name = "", startDate = LocalDate.now().toString())).copy(
                        name = name.trim(), description = desc.trim(), icon = icon, color = color, category = cat,
                        measurable = measurable, target = if (measurable) t else 1, unit = if (measurable) unit.trim() else "",
                        daysMask = mask, tiny = tiny.trim(), reminderMinutes = reminder, notes = notes.trim())
                    vm.saveHabit(h) { nav.popBackStack() }
                }
            }
        }
    }
}

@Composable
fun HabitDetailScreen(vm: AppViewModel, nav: NavController, id: Long) {
    val habits by vm.habits.collectAsState()
    val logs by vm.logs.collectAsState()
    val streaks by vm.streaks.collectAsState()
    val h = habits.firstOrNull { it.id == id }
    var confirmDelete by remember { mutableStateOf(false) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    if (h == null) { Page("Habit", { nav.popBackStack() }) { Muted("This habit no longer exists.") }; return }
    val today = LocalDate.now()
    val mine = logs.filter { it.habitId == h.id }.associateBy { it.date }
    val doneDates = mine.filter { it.value.completed }.keys
    val (cur, best) = streaks[h.id] ?: Pair(0, 0)
    var sched = 0; var comp = 0
    val first = LocalDate.parse(h.startDate)
    val windowStart = today.minusDays(29)
    var d = if (first.isAfter(windowStart)) first else windowStart
    while (!d.isAfter(today)) { if (Logic.isScheduled(h, d)) { sched++; if (d.toString() in doneDates) comp++ }; d = d.plusDays(1) }
    val rate = if (sched == 0) 0 else comp * 100 / sched

    Page("${h.icon} ${h.name}", { nav.popBackStack() }, actions = { TextButton(onClick = { nav.navigate("edit/${h.id}") }) { Text("Edit") } }) {
        if (h.description.isNotBlank()) Muted(h.description)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(cur.toString() to "Current streak", best.toString() to "Best streak", "$rate%" to "Last 30 days").forEach { (v, l) ->
                HFCard(Modifier.weight(1f)) { Text(v, fontWeight = FontWeight.Bold, fontSize = 22.sp); Muted(l) }
            }
        }
        if (h.status != "ACTIVE") Text(if (h.status == "PAUSED") "This habit is paused." else "This habit is archived. History is kept.", color = HFAmber, fontWeight = FontWeight.SemiBold)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { month = month.minusMonths(1) }) { Text("←") }
            Text("${month.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${month.year}", fontWeight = FontWeight.Bold)
            TextButton(onClick = { month = month.plusMonths(1) }, enabled = month.isBefore(YearMonth.now())) { Text("→") }
        }
        Muted("Tap a day to correct a record.")
        val cells = List(month.atDay(1).dayOfWeek.value - 1) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) as LocalDate? }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until 7) {
                    val day = week.getOrNull(i)
                    if (day == null) { Spacer(Modifier.weight(1f).height(40.dp)); continue }
                    val isDone = day.toString() in doneDates
                    val scheduled = Logic.isScheduled(h, day)
                    val canEdit = scheduled && !day.isAfter(today)
                    val bg = if (isDone) HFGreen else if (scheduled && day.isBefore(today)) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
                    Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp)).background(bg)
                        .clickable(enabled = canEdit) { vm.toggle(h, day.toString()) }, contentAlignment = Alignment.Center) {
                        Text(day.dayOfMonth.toString(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            color = if (isDone) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        if (h.notes.isNotBlank()) HFCard { Text("Notes", fontWeight = FontWeight.Bold); Muted(h.notes) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (h.status == "ACTIVE") OutlinedButton(onClick = { vm.setStatus(h, "PAUSED") }, modifier = Modifier.weight(1f)) { Text("Pause") }
            else OutlinedButton(onClick = { vm.setStatus(h, "ACTIVE") }, modifier = Modifier.weight(1f)) { Text(if (h.status == "PAUSED") "Resume" else "Restore") }
            if (h.status != "ARCHIVED") OutlinedButton(onClick = { vm.setStatus(h, "ARCHIVED") }, modifier = Modifier.weight(1f)) { Text("Archive") }
        }
        SecondaryButton("Delete habit", HFRed) { confirmDelete = true }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this habit?") },
        text = { Text("All its history will be removed. You can archive it instead and keep your records.") },
        confirmButton = { TextButton(onClick = { vm.deleteHabit(h); confirmDelete = false; nav.popBackStack() }) { Text("Delete", color = HFRed) } },
        dismissButton = { Row { TextButton(onClick = { vm.setStatus(h, "ARCHIVED"); confirmDelete = false }) { Text("Archive instead") }; TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } } }
    )
}

@Composable
fun TemplatesScreen(vm: AppViewModel, nav: NavController) {
    var query by remember { mutableStateOf("") }
    var added by remember { mutableStateOf(setOf<String>()) }
    Page("Templates", { nav.popBackStack() }) {
        OutlinedTextField(query, { query = it }, label = { Text("Search templates") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        CATEGORIES.forEach { c ->
            val list = TEMPLATES.filter { it.category == c && it.name.contains(query, true) }
            if (list.isNotEmpty()) {
                Section(c)
                list.forEach { t ->
                    HFCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(t.icon, fontSize = 24.sp)
                            Column(Modifier.weight(1f)) {
                                Text(t.name, fontWeight = FontWeight.SemiBold)
                                Muted(if (t.measurable) "${t.target} ${t.unit} a day" else t.desc)
                            }
                            if (t.name in added) Text("Added ✓", color = HFGreen)
                            else OutlinedButton(onClick = { if (vm.canAddHabit()) { vm.addTemplate(t); added = added + t.name } else nav.navigate("premium") }) { Text("Add") }
                        }
                    }
                }
            }
        }
    }
}
