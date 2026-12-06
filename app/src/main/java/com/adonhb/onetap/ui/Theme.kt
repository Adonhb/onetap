package com.adonhb.onetap.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val OkGreen = Color(0xFF2E9E62)
val PassRed = Color(0xFFD24B45)

private val LightColors = lightColorScheme(primary = OkGreen)
private val DarkColors = darkColorScheme(primary = OkGreen)

@Composable
fun OneTapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
