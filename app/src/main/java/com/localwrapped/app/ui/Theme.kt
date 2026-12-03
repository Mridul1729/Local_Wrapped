package com.localwrapped.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PhasesNight = Color(0xFF0B0B1E)
val PhasesCard = Color(0xFF15153A)
val PhasesIndigo = Color(0xFF2A1B6B)
val PhasesGold = Color(0xFFF5D98B)
val PhasesLavender = Color(0xFFB7A6FF)

@Composable
fun PhasesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = PhasesGold,
            onPrimary = PhasesNight,
            secondary = PhasesLavender,
            background = PhasesNight,
            surface = PhasesCard,
            onBackground = Color.White,
            onSurface = Color.White,
            secondaryContainer = PhasesIndigo,
            onSecondaryContainer = Color.White,
        ),
        content = content,
    )
}
