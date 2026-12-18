package com.habitflow.app.data

data class Tpl(
    val name: String, val desc: String, val icon: String, val category: String,
    val measurable: Boolean = false, val target: Int = 1, val unit: String = ""
)

data class RoutineTpl(val name: String, val steps: List<Pair<String, Int>>)

val CATEGORIES = listOf("Health", "Fitness", "Productivity", "Learning", "Mindfulness", "Personal Growth", "Finance", "Lifestyle", "Custom")

val TEMPLATES = listOf(
    Tpl("Drink water", "Stay hydrated", "💧", "Health", true, 8, "glasses"),
    Tpl("Sleep eight hours", "Rest well", "😴", "Health", true, 8, "hours"),
    Tpl("Walk daily", "Move every day", "🚶", "Health", true, 5000, "steps"),
    Tpl("Eat healthy", "Choose whole foods", "🥗", "Health"),
    Tpl("Exercise", "Get moving", "💪", "Fitness", true, 30, "minutes"),
    Tpl("Stretch", "Loosen up", "🤸", "Fitness"),
    Tpl("Run", "Go for a run", "🏃", "Fitness", true, 3, "km"),
    Tpl("Workout", "Strength or cardio", "🏋️", "Fitness"),
    Tpl("Read ten pages", "Keep reading", "📖", "Learning", true, 10, "pages"),
    Tpl("Learn a new language", "Practice daily", "🌍", "Learning", true, 15, "minutes"),
    Tpl("Study for one hour", "Focus time", "🎓", "Learning", true, 60, "minutes"),
    Tpl("Practice a skill", "Deliberate practice", "🎯", "Learning"),
    Tpl("Plan the day", "Set your priorities", "🗓️", "Productivity"),
    Tpl("Avoid distractions", "Phone away", "📵", "Productivity"),
    Tpl("Complete important tasks", "Do the big three", "✅", "Productivity"),
    Tpl("Review daily goals", "Check your progress", "📝", "Productivity"),
    Tpl("Meditate", "Calm your mind", "🧘", "Mindfulness", true, 10, "minutes"),
    Tpl("Practice gratitude", "Note three good things", "🙏", "Mindfulness"),
    Tpl("Journal", "Write it down", "✍️", "Mindfulness"),
    Tpl("Breathing exercises", "Slow, deep breaths", "🌬️", "Mindfulness", true, 5, "minutes")
)

val ROUTINE_TEMPLATES = listOf(
    RoutineTpl("Morning Routine", listOf("Wake up" to 1, "Drink water" to 1, "Make the bed" to 2, "Exercise" to 10, "Meditate" to 5, "Read" to 5)),
    RoutineTpl("Evening Routine", listOf("Stop screen usage" to 5, "Prepare for tomorrow" to 5, "Journal" to 5, "Read" to 10, "Sleep" to 1)),
    RoutineTpl("Study Routine", listOf("Review notes" to 10, "Study session" to 25, "Short break" to 5, "Practice questions" to 15)),
    RoutineTpl("Fitness Routine", listOf("Warm up" to 5, "Workout" to 30, "Stretch" to 5, "Recovery" to 5))
)

val GOALS = listOf(
    "Improve fitness" to listOf("Fitness"), "Improve mental wellness" to listOf("Mindfulness"),
    "Become more productive" to listOf("Productivity"), "Read more books" to listOf("Learning"),
    "Sleep better" to listOf("Health"), "Learn new skills" to listOf("Learning"),
    "Build discipline" to listOf("Productivity", "Fitness"), "Improve daily routines" to listOf("Productivity", "Health")
)

val QUOTES = listOf(
    "Small steps today build the person you want to be.", "Consistency beats intensity.",
    "Done is better than perfect.", "One habit at a time.", "Show up today. That is the win.",
    "You do not have to be great to start, but you have to start.", "Tiny progress is still progress."
)
