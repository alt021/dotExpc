package com.dotexpc.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.dotexpc.app.data.ThemeMode
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

fun ThemeMode.toColorSchemeMode(): ColorSchemeMode = when (this) {
    ThemeMode.System -> ColorSchemeMode.System
    ThemeMode.Light -> ColorSchemeMode.Light
    ThemeMode.Dark -> ColorSchemeMode.Dark
}

@Composable
fun DotExpcTheme(
    colorSchemeMode: ColorSchemeMode = ColorSchemeMode.System,
    content: @Composable () -> Unit,
) {
    val controller = remember(colorSchemeMode) { ThemeController(colorSchemeMode = colorSchemeMode) }
    MiuixTheme(controller = controller, content = content)
}
