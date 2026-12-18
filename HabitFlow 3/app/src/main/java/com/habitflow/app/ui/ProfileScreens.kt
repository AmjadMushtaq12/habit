@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.habitflow.app.BuildConfig
import com.habitflow.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(vm: AppViewModel, nav: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(vm.userName) }
    var msg by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val text = vm.exportJson()
            withContext(Dispatchers.IO) { ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } }
            msg = "Backup saved. It contains your journal, so keep it private."
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) { ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }
            if (text == null) msg = "Could not read that file." else vm.importJson(text) { ok -> msg = if (ok) "Backup restored." else "That file is not a valid HabitFlow backup." }
        }
    }

    Page("Profile", null) {
        HFCard {
            OutlinedTextField(name, { name = it; vm.setName(it.trim()) }, label = { Text("Your name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Muted(if (vm.premium) "Plan: Premium" else "Plan: Free")
        }
        Section("Appearance")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("System" to 0, "Light" to 1, "Dark" to 2).forEach { (l, v) -> Chip(l, vm.theme == v) { vm.setTheme(v) } }
        }
        Section("Notifications")
        HFCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Habit reminders", fontWeight = FontWeight.SemiBold); Muted("Daily reminders at the times you set on each habit.") }
                Switch(checked = vm.remindersOn, onCheckedChange = { vm.setReminders(it) })
            }
        }
        Section("More")
        listOf("🏆 Achievements" to "achievements", "📝 Journal and mood" to "journal", "📚 Habit templates" to "templates",
            "⭐ Premium" to "premium", "🔒 Privacy policy" to "privacy", "📄 Terms of service" to "terms").forEach { (l, r) ->
            HFCard(onClick = { nav.navigate(r) }) { Text(l, fontWeight = FontWeight.SemiBold) }
        }
        Section("Your data")
        msg?.let { Text(it, color = HFGreen) }
        SecondaryButton("Export my data (JSON)") { exporter.launch("habitflow-backup.json") }
        SecondaryButton("Restore from backup") { importer.launch(arrayOf("application/json", "text/plain", "*/*")) }
        SecondaryButton("Delete all my data", HFRed) { confirmDelete = true }
        if (BuildConfig.DEBUG) {
            Section("Debug only")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Unlock Premium (debug builds only)", Modifier.weight(1f))
                Switch(checked = vm.premium, onCheckedChange = { vm.debugSetPremium(it) })
            }
        }
        Muted("HabitFlow ${BuildConfig.VERSION_NAME}")
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete all data?") },
        text = { Text("This removes every habit, record, routine and journal entry from this device. It cannot be undone.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteAll { } }) { Text("Delete everything", color = HFRed) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
    )
}

@Composable
fun PremiumScreen(vm: AppViewModel, nav: NavController) {
    var yearly by remember { mutableStateOf(true) }
    var dialog by remember { mutableStateOf(false) }
    val rows = listOf(
        Triple("Active habits", "$FREE_HABITS", "Unlimited"), Triple("Routines", "$FREE_ROUTINES", "Unlimited"),
        Triple("Analytics", "Basic", "Advanced"), Triple("Journal entries", "$FREE_JOURNAL", "Unlimited"),
        Triple("Ads", "Shown", "None"), Triple("Cloud backup", "–", "Coming soon")
    )
    Page("HabitFlow Premium", { nav.popBackStack() }) {
        if (vm.premium) Text("You have Premium. Thank you!", color = HFGreen, fontWeight = FontWeight.Bold)
        HFCard {
            Row { Text("Feature", Modifier.weight(1.4f), fontWeight = FontWeight.Bold); Text("Free", Modifier.weight(1f), fontWeight = FontWeight.Bold); Text("Premium", Modifier.weight(1f), fontWeight = FontWeight.Bold, color = HFPrimary) }
            rows.forEach { (a, b, c) ->
                Row(Modifier.padding(top = 10.dp)) { Text(a, Modifier.weight(1.4f)); Muted(b, Modifier.weight(1f)); Text(c, Modifier.weight(1f), color = HFPrimary, fontWeight = FontWeight.SemiBold) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HFCard(Modifier.weight(1f), onClick = { yearly = false }) { Text(if (!yearly) "✓ Monthly" else "Monthly", fontWeight = FontWeight.Bold); Text("$3.99") }
            HFCard(Modifier.weight(1f), onClick = { yearly = true }) { Text(if (yearly) "✓ Yearly" else "Yearly", fontWeight = FontWeight.Bold); Text("$24.99"); Muted("Best value") }
        }
        PrimaryButton("Upgrade to Premium") { dialog = true }
        TextButton(onClick = { dialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Restore purchases") }
        Muted("Premium unlocks only after the store verifies a purchase.")
    }
    if (dialog) AlertDialog(
        onDismissRequest = { dialog = false },
        title = { Text("Billing is not connected yet") },
        text = { Text("No payment was made. Connect Google Play Billing (see README, section Billing) so purchases can be verified before Premium is unlocked.") },
        confirmButton = { TextButton(onClick = { dialog = false }) { Text("OK") } }
    )
}

@Composable
fun LegalScreen(title: String, nav: NavController, privacy: Boolean) {
    val sections = if (privacy) listOf(
        "Overview" to "HabitFlow stores your habits, records, routines and journal on your device. No account is required.",
        "Data we collect" to "We do not collect your habit or journal data. The free version shows ads from Google AdMob, which may collect device identifiers and usage data as described in Google's policies.",
        "Your rights" to "You can export all your data and delete it at any time from Profile. [Add the full rights wording required for your markets, for example the UK, EU and Germany.]",
        "Contact" to "[Add your support email address]"
    ) else listOf(
        "Using HabitFlow" to "HabitFlow is a personal habit tracker. It is not medical advice.",
        "Subscriptions" to "Premium is billed through the app store and can be cancelled in your store account settings. [Add refund and renewal wording.]",
        "Liability" to "[Add limitation of liability wording.]",
        "Contact" to "[Add your support email address]"
    )
    Page(title, { nav.popBackStack() }) {
        Text("Draft text. Have a lawyer review and complete the bracketed parts before you publish.", color = HFAmber, fontWeight = FontWeight.SemiBold)
        sections.forEach { (h, t) -> HFCard { Text(h, fontWeight = FontWeight.Bold); Muted(t) } }
    }
}
