package com.delivery.bill.cue.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Green = Color(0xFF176E60)
val Ink = Color(0xFF18332F)
private val LightColors = lightColorScheme(
    primary = Green, onPrimary = Color.White, primaryContainer = Color(0xFFE2F2E9), onPrimaryContainer = Green,
    secondary = Green, onSecondary = Color.White, secondaryContainer = Color(0xFFE2F2E9), onSecondaryContainer = Green,
    background = Color(0xFFF4F7F4), onBackground = Ink, surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFE8F2EB), onSurfaceVariant = Color(0xFF687B75),
    tertiaryContainer = Color(0xFFF8E9C9), onTertiaryContainer = Color(0xFF946C2D),
    outline = Color(0xFF8A9E94), outlineVariant = Color(0xFFE2E9E5), error = Color(0xFFA84A41)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF8DD5BC), onPrimary = Color(0xFF00382D), primaryContainer = Color(0xFF214B3F), onPrimaryContainer = Color(0xFFB9EED6),
    secondary = Color(0xFF8DD5BC), onSecondary = Color(0xFF00382D), secondaryContainer = Color(0xFF214B3F), onSecondaryContainer = Color(0xFFB9EED6),
    background = Color(0xFF101C18), onBackground = Color(0xFFE0EAE4), surface = Color(0xFF1A2A23), onSurface = Color(0xFFE0EAE4),
    tertiaryContainer = Color(0xFF4C3E25), onTertiaryContainer = Color(0xFFF2D89B),
    surfaceVariant = Color(0xFF263C32), onSurfaceVariant = Color(0xFFB0C3B8), outlineVariant = Color(0xFF3B5146)
)
@Composable fun BillTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
