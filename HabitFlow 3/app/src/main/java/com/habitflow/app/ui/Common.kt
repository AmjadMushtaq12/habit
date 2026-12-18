@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.habitflow.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val MOODS = listOf("😞", "🙁", "😐", "🙂", "😄")
val MOOD_NAMES = listOf("Very bad", "Bad", "Neutral", "Good", "Excellent")
val HABIT_ICONS = listOf("💧", "🏃", "📖", "🧘", "💪", "😴", "🥗", "✍️", "🎯", "🧠", "☀️", "🚶")
val HABIT_COLORS = listOf(0xFF6C63FF, 0xFF22C55E, 0xFFF59E0B, 0xFFEF4444, 0xFF2563EB, 0xFFEC4899)

fun Context.findActivity(): Activity? {
    var c = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

fun fmtTime(minutes: Int): String = if (minutes < 0) "None" else "%02d:%02d".format(minutes / 60, minutes % 60)

@Composable
fun Page(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) TextButton(onClick = onBack) { Text("←", fontSize = 22.sp) }
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(start = if (onBack == null) 8.dp else 0.dp))
            actions()
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun HFCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val shape = RoundedCornerShape(16.dp)
    val elev = CardDefaults.cardElevation(defaultElevation = 1.dp)
    if (onClick != null) Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, elevation = elev) {
        Column(Modifier.padding(14.dp), content = content)
    } else Card(modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, elevation = elev) {
        Column(Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)

@Composable
fun Section(text: String) =
    Text(text, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
        Text(text, fontWeight = FontWeight.Bold)
    }

@Composable
fun SecondaryButton(text: String, color: Color = Color.Unspecified, onClick: () -> Unit) =
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
        Text(text, fontWeight = FontWeight.SemiBold, color = color)
    }

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) =
    FilterChip(selected = selected, onClick = onClick, label = { Text(text) })

@Composable
fun DaysPicker(mask: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, l ->
            val on = (mask and (1 shl i)) != 0
            FilterChip(selected = on, onClick = { onChange(mask xor (1 shl i)) }, label = { Text(l, maxLines = 1) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun Ring(progress: Float, dia: Dp, track: Color, color: Color, stroke: Dp = 9.dp) {
    Canvas(Modifier.size(dia)) {
        val s = stroke.toPx()
        val sz = Size(this.size.width - s, this.size.height - s)
        drawArc(track, 0f, 360f, false, topLeft = Offset(s / 2, s / 2), size = sz, style = Stroke(s, cap = StrokeCap.Round))
        drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, topLeft = Offset(s / 2, s / 2), size = sz, style = Stroke(s, cap = StrokeCap.Round))
    }
}

@Composable
fun EmptyState(emoji: String, title: String, text: String, button: String? = null, onClick: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(emoji, fontSize = 56.sp)
        Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
        Muted(text)
        if (button != null) Button(onClick = onClick) { Text(button) }
    }
}
