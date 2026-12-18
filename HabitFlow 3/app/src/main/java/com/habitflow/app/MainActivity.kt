package com.habitflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.habitflow.app.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ads.load(this)
        setContent {
            val vm: AppViewModel = viewModel()
            val dark = when (vm.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
            HabitFlowTheme(dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (!vm.onboarded) OnboardingScreen(vm) else AppNav(vm)
                }
            }
        }
    }
}

@Composable
fun AppNav(vm: AppViewModel) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val tabs = listOf(Triple("home", "Home", "🏠"), Triple("habits", "Habits", "✅"), Triple("routines", "Routines", "☰"),
        Triple("insights", "Insights", "📊"), Triple("profile", "Profile", "👤"))
    val idArg = listOf(navArgument("id") { type = NavType.LongType })
    Scaffold(bottomBar = {
        if (route in tabs.map { it.first }) NavigationBar {
            tabs.forEach { (r, label, emoji) ->
                NavigationBarItem(
                    selected = route == r,
                    onClick = { nav.navigate(r) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                    icon = { Text(emoji) }, label = { Text(label) }
                )
            }
        }
    }) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") { HomeScreen(vm, nav) }
            composable("habits") { HabitsScreen(vm, nav) }
            composable("routines") { RoutinesScreen(vm, nav) }
            composable("insights") { InsightsScreen(vm, nav) }
            composable("profile") { ProfileScreen(vm, nav) }
            composable("habit/{id}", idArg) { HabitDetailScreen(vm, nav, it.arguments?.getLong("id") ?: 0L) }
            composable("edit/{id}", idArg) { HabitEditScreen(vm, nav, it.arguments?.getLong("id") ?: 0L) }
            composable("routineEdit/{id}", idArg) { RoutineEditScreen(vm, nav, it.arguments?.getLong("id") ?: 0L) }
            composable("run/{id}", idArg) { RoutineRunScreen(vm, nav, it.arguments?.getLong("id") ?: 0L) }
            composable("journal") { JournalScreen(vm, nav) }
            composable("templates") { TemplatesScreen(vm, nav) }
            composable("achievements") { AchievementsScreen(vm, nav) }
            composable("premium") { PremiumScreen(vm, nav) }
            composable("privacy") { LegalScreen("Privacy policy", nav, true) }
            composable("terms") { LegalScreen("Terms of service", nav, false) }
        }
    }
}
