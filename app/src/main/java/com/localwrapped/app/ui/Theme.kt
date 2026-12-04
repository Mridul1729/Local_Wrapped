package com.localwrapped.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** "Lunar Liquid Glass": burgundy / teal / forest, in a dark and a White Moon (light) variant. */
data class PhasesPalette(
    val dark: Boolean,
    val bgBase: Color,
    val blobA: Color,
    val blobB: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val text: Color,
    val muted: Color,
    val card: Color,
    val cardBorder: Color,
    val cardInner: Color,
    val navBg: Color,
)

val LightPalette = PhasesPalette(
    dark = false,
    bgBase = Color(0xFFEBDADC),
    blobA = Color(0xFFDDA3AF),
    blobB = Color(0xFF8FCFC6),
    primary = Color(0xFF780026),
    onPrimary = Color.White,
    accent = Color(0xFF006A63),
    text = Color(0xFF2B1517),
    muted = Color(0xFF7A5F62),
    card = Color.White.copy(alpha = 0.52f),
    cardBorder = Color.White.copy(alpha = 0.70f),
    cardInner = Color(0xFFF3D3D7).copy(alpha = 0.75f),
    navBg = Color(0xFFF4E6E7).copy(alpha = 0.94f),
)

val DarkPalette = PhasesPalette(
    dark = true,
    bgBase = Color(0xFF140B0D),
    blobA = Color(0xFF6B1230),
    blobB = Color(0xFF0B4A3F),
    primary = Color(0xFFFFB2BA),
    onPrimary = Color(0xFF4A0016),
    accent = Color(0xFF7FE5D9),
    text = Color(0xFFF6E8E8),
    muted = Color(0xFFB59DA0),
    card = Color.White.copy(alpha = 0.07f),
    cardBorder = Color.White.copy(alpha = 0.14f),
    cardInner = Color.White.copy(alpha = 0.06f),
    navBg = Color(0xFF241416).copy(alpha = 0.94f),
)

val Rose = Color(0xFFFFB2BA)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

@Composable
fun palette(): PhasesPalette = LocalPalette.current

@Composable
fun PhasesTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) {
        darkColorScheme(
            primary = p.primary, onPrimary = p.onPrimary,
            background = p.bgBase, surface = p.bgBase,
            onBackground = p.text, onSurface = p.text,
        )
    } else {
        lightColorScheme(
            primary = p.primary, onPrimary = p.onPrimary,
            background = p.bgBase, surface = p.bgBase,
            onBackground = p.text, onSurface = p.text,
        )
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
