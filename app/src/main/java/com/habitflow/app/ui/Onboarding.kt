@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitflow.app.AppViewModel
import com.habitflow.app.data.GOALS
import com.habitflow.app.data.TEMPLATES

@Composable
fun OnboardingScreen(vm: AppViewModel) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var remind by remember { mutableIntStateOf(-1) }
    val goals = remember { mutableStateListOf<String>() }
    val picks = remember { mutableStateListOf<String>() }

    fun finish() {
        vm.setName(name.trim())
        picks.forEach { p -> TEMPLATES.firstOrNull { it.name == p }?.let { vm.addTemplate(it, remind) } }
        vm.finishOnboarding()
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Muted("Step ${step + 1} of 5")
            if (step < 4) TextButton(onClick = { step = 4 }) { Text("Skip") }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (step) {
                0 -> {
                    Spacer(Modifier.height(24.dp))
                    Text("✓", fontSize = 64.sp, color = HFPrimary, fontWeight = FontWeight.Bold)
                    Text("HabitFlow", color = HFPrimary, fontWeight = FontWeight.Bold)
                    Text("Build Better Habits, One Day at a Time.", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Muted("Track habits, organize routines and see real progress. No sign-up needed. Your data stays on your device.")
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Your name (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Text("Small Habits. Better Days.", color = HFGreen, fontWeight = FontWeight.SemiBold)
                }
                1 -> {
                    Text("Your goals", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Muted("Choose all that apply.")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GOALS.forEach { (g, _) -> Chip(g, g in goals) { if (g in goals) goals.remove(g) else goals.add(g) } }
                    }
                }
                2 -> {
                    val cats = GOALS.filter { it.first in goals }.flatMap { it.second }.toSet()
                    val list = if (cats.isEmpty()) TEMPLATES.take(8) else TEMPLATES.filter { it.category in cats }
                    Text("Pick starter habits", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    list.forEach { t ->
                        HFCard(onClick = { if (t.name in picks) picks.remove(t.name) else picks.add(t.name) }) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(t.icon, fontSize = 26.sp)
                                Column(Modifier.weight(1f)) { Text(t.name, fontWeight = FontWeight.SemiBold); Muted(t.desc) }
                                Checkbox(checked = t.name in picks, onCheckedChange = { if (it) picks.add(t.name) else picks.remove(t.name) })
                            }
                        }
                    }
                }
                3 -> {
                    Text("Reminder time", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Muted("One daily reminder for your starter habits. You can change this per habit later.")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("None" to -1, "Morning 07:30" to 450, "Afternoon 13:00" to 780, "Evening 21:00" to 1260)
                            .forEach { (l, m) -> Chip(l, remind == m) { remind = m } }
                    }
                }
                else -> {
                    Spacer(Modifier.height(24.dp))
                    Text("🎉", fontSize = 64.sp)
                    Text("You’re all set${if (name.isBlank()) "" else ", ${name.trim()}"}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Muted("${picks.size} habit(s) will be added. You can add more any time from Habits or Templates.")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (step < 4) PrimaryButton(if (step == 0) "Get Started" else "Continue") { step++ }
        else PrimaryButton("Open my dashboard") { finish() }
    }
}
