package com.dvn.dailyplanner.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF2B4C8C),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFDCE5F7),
    onSecondaryContainer = Color(0xFF172033),
    background = Color(0xFFF6F7FA),
    onBackground = Color(0xFF172033),
    surface = Color.White,
    onSurface = Color(0xFF172033),
    onSurfaceVariant = Color(0xFF566078),
    error = Color(0xFFB3372B),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFC857),
    onPrimary = Color(0xFF172033),
    secondaryContainer = Color(0xFF34456B),
    onSecondaryContainer = Color(0xFFF2F4F8),
    background = Color(0xFF101828),
    onBackground = Color(0xFFF2F4F8),
    surface = Color(0xFF1B2740),
    onSurface = Color(0xFFF2F4F8),
    onSurfaceVariant = Color(0xFFAEB8CC),
    error = Color(0xFFFF9C8F),
)

@Composable
fun DailyTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
