@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.habitflow.app.AppViewModel
import com.habitflow.app.data.*
import kotlinx.coroutines.delay

@Composable
fun RoutinesScreen(vm: AppViewModel, nav: NavController) {
    val routines by vm.routines.collectAsState()
    val steps by vm.steps.collectAsState()
    Box(Modifier.fillMaxSize()) {
        Page("Routines", null) {
            if (routines.isEmpty()) EmptyState("🌅", "No routines yet", "Start from a template below or create your own.")
            routines.forEach { r ->
                val rs = steps.filter { it.routineId == r.id }
                HFCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(r.name, fontWeight = FontWeight.SemiBold)
                            Muted("${rs.size} steps · ${rs.sumOf { it.minutes }} min")
                        }
                        Switch(checked = r.enabled, onCheckedChange = { vm.setRoutineEnabled(r, it) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Button(onClick = { nav.navigate("run/${r.id}") }, enabled = rs.isNotEmpty()) { Text("Start") }
                        OutlinedButton(onClick = { nav.navigate("routineEdit/${r.id}") }) { Text("Edit") }
                    }
                }
            }
            Section("Start from a template")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ROUTINE_TEMPLATES.forEach { t ->
                    AssistChip(onClick = { if (vm.canAddRoutine()) vm.addRoutineTemplate(t) else nav.navigate("premium") }, label = { Text("+ ${t.name}") })
                }
            }
            if (!vm.premium) Muted("Free plan: ${routines.size} of $FREE_ROUTINES routines used.")
            AdBanner(vm.premium) // slot: ROUTINES_BANNER
        }
        FloatingActionButton(onClick = { if (vm.canAddRoutine()) nav.navigate("routineEdit/0") else nav.navigate("premium") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp), containerColor = HFPrimary, contentColor = androidx.compose.ui.graphics.Color.White) { Text("+", fontSize = 24.sp) }
    }
}

private data class Draft(val title: String, val minutes: String)

@Composable
fun RoutineEditScreen(vm: AppViewModel, nav: NavController, id: Long) {
    val routines by vm.routines.collectAsState()
    val allSteps by vm.steps.collectAsState()
    val existing = routines.firstOrNull { it.id == id }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var mask by remember { mutableIntStateOf(existing?.daysMask ?: 127) }
    val drafts = remember { mutableStateListOf<Draft>() }
    var loaded by remember { mutableStateOf(id == 0L) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(existing, allSteps) {
        if (!loaded && existing != null) {
            name = existing.name; desc = existing.description; mask = existing.daysMask
            drafts.clear(); drafts.addAll(allSteps.filter { it.routineId == id }.map { Draft(it.title, it.minutes.toString()) }); loaded = true
        }
    }
    Page(if (id == 0L) "New routine" else "Edit routine", { nav.popBackStack() }) {
        OutlinedTextField(name, { name = it }, label = { Text("Routine name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
        Section("Steps")
        drafts.forEachIndexed { i, d ->
            HFCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(d.title, { drafts[i] = d.copy(title = it) }, label = { Text("${i + 1}. Step") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(d.minutes, { drafts[i] = d.copy(minutes = it.filter { c -> c.isDigit() }.take(3)) }, label = { Text("Min") }, singleLine = true, modifier = Modifier.width(72.dp))
                }
                Row {
                    TextButton(onClick = { if (i > 0) { val x = drafts.removeAt(i); drafts.add(i - 1, x) } }) { Text("↑") }
                    TextButton(onClick = { if (i < drafts.size - 1) { val x = drafts.removeAt(i); drafts.add(i + 1, x) } }) { Text("↓") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { drafts.removeAt(i) }) { Text("Remove", color = HFRed) }
                }
            }
        }
        OutlinedButton(onClick = { drafts.add(Draft("", "5")) }) { Text("+ Add step") }
        Section("Repeat on")
        DaysPicker(mask) { mask = it }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        PrimaryButton("Save routine") {
            val items = drafts.filter { it.title.isNotBlank() }.map { it.title.trim() to (it.minutes.toIntOrNull() ?: 1).coerceAtLeast(1) }
            when {
                name.isBlank() -> error = "Routine name is required."
                items.isEmpty() -> error = "Add at least one step."
                id == 0L && !vm.canAddRoutine() -> nav.navigate("premium")
                else -> vm.saveRoutine((existing ?: Routine(name = "")).copy(name = name.trim(), description = desc.trim(), daysMask = mask), items) { nav.popBackStack() }
            }
        }
        if (existing != null) SecondaryButton("Delete routine", HFRed) { confirmDelete = true }
    }
    if (confirmDelete && existing != null) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this routine?") }, text = { Text("Its steps and history will be removed.") },
        confirmButton = { TextButton(onClick = { vm.deleteRoutine(existing.id); confirmDelete = false; nav.popBackStack() }) { Text("Delete", color = HFRed) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
    )
}

@Composable
fun RoutineRunScreen(vm: AppViewModel, nav: NavController, id: Long) {
    val routines by vm.routines.collectAsState()
    val allSteps by vm.steps.collectAsState()
    val r = routines.firstOrNull { it.id == id }
    val steps = allSteps.filter { it.routineId == id }
    val ctx = LocalContext.current
    var idx by remember { mutableIntStateOf(0) }
    val results = remember { mutableStateListOf<Boolean>() }   // true = completed, false = skipped
    var saved by remember { mutableStateOf(false) }
    if (r == null || steps.isEmpty()) { Page("Routine", { nav.popBackStack() }) { Muted("Nothing to run.") }; return }

    if (idx >= steps.size) {
        LaunchedEffect(Unit) {
            if (!saved) {
                saved = true
                vm.completeRoutine(id)
                if (vm.nextRunShowsAd()) ctx.findActivity()?.let { Ads.showInterstitial(it) } // slot: INTERSTITIAL_ROUTINE_DONE
            }
        }
        Page("${r.name} complete", { nav.popBackStack() }) {
            Text("🎉", fontSize = 56.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(results.count { it }.toString() to "Completed", results.count { !it }.toString() to "Skipped",
                    "${steps.sumOf { it.minutes }} min" to "Planned").forEach { (v, l) ->
                    HFCard(Modifier.weight(1f)) { Text(v, fontWeight = FontWeight.Bold, fontSize = 20.sp); Muted(l) }
                }
            }
            AdBanner(vm.premium) // slot: NATIVE_ROUTINE_DONE (banner stand-in; swap for a native ad)
            PrimaryButton("Done") { nav.popBackStack() }
        }
        return
    }

    val step = steps[idx]
    var remaining by remember(idx) { mutableIntStateOf(step.minutes * 60) }
    LaunchedEffect(idx) { while (remaining > 0) { delay(1000); remaining-- } }
    Page(r.name, { nav.popBackStack() }) {
        Muted("Step ${idx + 1} of ${steps.size}")
        LinearProgressIndicator(progress = { idx / steps.size.toFloat() }, modifier = Modifier.fillMaxWidth(), color = HFGreen)
        HFCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(step.title, fontWeight = FontWeight.Bold, fontSize = 26.sp)
                Spacer(Modifier.height(16.dp))
                Text("%02d:%02d".format(remaining / 60, remaining % 60), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = HFPrimary)
                Muted("remaining")
            }
        }
        PrimaryButton("Complete step") { results.add(true); idx++ }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { if (idx > 0) { idx--; if (results.isNotEmpty()) results.removeAt(results.size - 1) } }, modifier = Modifier.weight(1f)) { Text("Back") }
            OutlinedButton(onClick = { results.add(false); idx++ }, modifier = Modifier.weight(1f)) { Text("Skip") }
        }
        if (idx + 1 < steps.size) Muted("Up next: ${steps[idx + 1].title}")
    }
}
