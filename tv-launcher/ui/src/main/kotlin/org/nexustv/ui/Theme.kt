@file:OptIn(ExperimentalTvMaterial3Api::class)

package org.nexustv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme
import org.nexustv.models.ThemeMode

private val Dark = darkColorScheme(
    primary = Color(0xFF7CC4FF),
    onPrimary = Color(0xFF00263F),
    background = Color(0xFF070B18),
    onBackground = Color(0xFFF2F5FF),
    surface = Color(0xFF151C30),
    onSurface = Color(0xFFF2F5FF),
)

private val Light = lightColorScheme(
    primary = Color(0xFF0B5FA5),
    onPrimary = Color.White,
    background = Color(0xFFE9EEF8),
    onBackground = Color(0xFF101728),
    surface = Color.White,
    onSurface = Color(0xFF101728),
)

@Composable
fun NexusTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val colors = if (mode == ThemeMode.DARK) Dark else Light
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = content)
    }
}
