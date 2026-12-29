package com.friendschess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF17212B)
val Teal = Color(0xFF0F6E66)
val Ground = Color(0xFFF6F7F8)
val LightSquare = Color(0xFFE8EDF1)
val DarkSquare = Color(0xFF7D95A9)
val Highlight = Color(0xFFF2C94C)
val Alert = Color(0xFFC0392B)
val PieceDark = Color(0xFF2B333B)

private val colors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    background = Ground,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
)

@Composable
fun ChessTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors) {
        Box(Modifier.fillMaxSize().background(Ground).safeDrawingPadding()) {
            CompositionLocalProvider(LocalContentColor provides Ink, content = content)
        }
    }
}
