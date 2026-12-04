package com.localwrapped.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A moon that fills as [lit] goes from 0f (new moon) to 1f (full moon). */
@Composable
fun Moon(lit: Float, modifier: Modifier = Modifier, diameter: Dp = 120.dp) {
    Canvas(modifier.size(diameter)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val amount = lit.coerceIn(0f, 1f)

        drawCircle(PhasesGold.copy(alpha = 0.07f), radius = r * 1.3f, center = c)
        drawCircle(Color.White.copy(alpha = 0.12f), radius = r, center = c)

        val moon = Path().apply { addOval(Rect(c, r)) }
        val shadow = Path().apply { addOval(Rect(Offset(c.x + 2f * r * amount, c.y), r)) }
        val crescent = Path.combine(PathOperation.Difference, moon, shadow)
        drawPath(crescent, PhasesGold)
    }
}

fun moonPhaseName(lit: Float): String = when {
    lit <= 0f -> "New Moon"
    lit < 0.34f -> "Waxing Crescent"
    lit < 0.67f -> "First Quarter"
    lit < 1f -> "Waxing Gibbous"
    else -> "Full Moon"
}
