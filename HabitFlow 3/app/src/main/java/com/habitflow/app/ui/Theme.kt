package com.habitflow.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HFPrimary = Color(0xFF6C63FF)
val HFGreen = Color(0xFF22C55E)
val HFAmber = Color(0xFFF59E0B)
val HFRed = Color(0xFFEF4444)

@Composable
fun HabitFlowTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) darkColorScheme(
        primary = HFPrimary, secondary = HFGreen, background = Color(0xFF111827), surface = Color(0xFF1F2937),
        onBackground = Color(0xFFF9FAFB), onSurface = Color(0xFFF9FAFB), surfaceVariant = Color(0xFF374151),
        onSurfaceVariant = Color(0xFF9CA3AF), error = HFRed
    ) else lightColorScheme(
        primary = HFPrimary, secondary = HFGreen, background = Color(0xFFF8FAFC), surface = Color.White,
        onBackground = Color(0xFF111827), onSurface = Color(0xFF111827), surfaceVariant = Color(0xFFE2E8F0),
        onSurfaceVariant = Color(0xFF64748B), error = HFRed
    )
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
