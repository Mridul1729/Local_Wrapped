package com.localwrapped.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

enum class IconKind { HOME, STAR, LAYERS, LOCK, SUN, CRESCENT, BACK, CLOSE }

@Composable
fun PhasesIcon(kind: IconKind, tint: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            IconKind.HOME -> {
                val roof = Path().apply {
                    moveTo(w * 0.10f, w * 0.50f); lineTo(w * 0.50f, w * 0.14f); lineTo(w * 0.90f, w * 0.50f)
                }
                drawPath(roof, tint, style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.22f, w * 0.44f); lineTo(w * 0.22f, w * 0.86f)
                    lineTo(w * 0.78f, w * 0.86f); lineTo(w * 0.78f, w * 0.44f)
                }
                drawPath(body, tint, style = stroke)
            }
            IconKind.STAR -> {
                val star = Path().apply {
                    moveTo(w * 0.50f, w * 0.06f); lineTo(w * 0.60f, w * 0.40f); lineTo(w * 0.94f, w * 0.50f)
                    lineTo(w * 0.60f, w * 0.60f); lineTo(w * 0.50f, w * 0.94f); lineTo(w * 0.40f, w * 0.60f)
                    lineTo(w * 0.06f, w * 0.50f); lineTo(w * 0.40f, w * 0.40f); close()
                }
                drawPath(star, tint)
            }
            IconKind.LAYERS -> {
                drawRoundRect(
                    color = tint, topLeft = Offset(w * 0.10f, w * 0.30f), size = Size(w * 0.50f, w * 0.50f),
                    cornerRadius = CornerRadius(w * 0.08f), style = stroke,
                )
                drawRoundRect(
                    color = tint, topLeft = Offset(w * 0.40f, w * 0.14f), size = Size(w * 0.50f, w * 0.50f),
                    cornerRadius = CornerRadius(w * 0.08f), style = stroke,
                )
            }
            IconKind.LOCK -> {
                drawRoundRect(
                    color = tint, topLeft = Offset(w * 0.20f, w * 0.46f), size = Size(w * 0.60f, w * 0.44f),
                    cornerRadius = CornerRadius(w * 0.10f),
                )
                drawArc(
                    color = tint, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(w * 0.30f, w * 0.12f), size = Size(w * 0.40f, w * 0.70f), style = stroke,
                )
            }
            IconKind.SUN -> {
                val c = Offset(w / 2f, w / 2f)
                drawCircle(tint, radius = w * 0.20f, center = c)
                for (i in 0 until 8) {
                    val a = (i * Math.PI / 4).toFloat()
                    drawLine(
                        tint,
                        start = Offset(c.x + cos(a) * w * 0.32f, c.y + sin(a) * w * 0.32f),
                        end = Offset(c.x + cos(a) * w * 0.44f, c.y + sin(a) * w * 0.44f),
                        strokeWidth = w * 0.08f, cap = StrokeCap.Round,
                    )
                }
            }
            IconKind.CRESCENT -> {
                val a = Path().apply { addOval(Rect(Offset(w * 0.46f, w * 0.5f), w * 0.36f)) }
                val b = Path().apply { addOval(Rect(Offset(w * 0.60f, w * 0.40f), w * 0.32f)) }
                drawPath(Path.combine(PathOperation.Difference, a, b), tint)
            }
            IconKind.BACK -> {
                val p = Path().apply {
                    moveTo(w * 0.78f, w * 0.50f); lineTo(w * 0.24f, w * 0.50f)
                    moveTo(w * 0.46f, w * 0.26f); lineTo(w * 0.24f, w * 0.50f); lineTo(w * 0.46f, w * 0.74f)
                }
                drawPath(p, tint, style = stroke)
            }
            IconKind.CLOSE -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, w * 0.24f); lineTo(w * 0.76f, w * 0.76f)
                    moveTo(w * 0.76f, w * 0.24f); lineTo(w * 0.24f, w * 0.76f)
                }
                drawPath(p, tint, style = stroke)
            }
        }
    }
}

/** The dark glassy moon sphere with a glowing rim. [lit] widens the bright rim. */
@Composable
fun MoonOrb(lit: Float, modifier: Modifier = Modifier, diameter: Dp = 120.dp) {
    val breathe = rememberInfiniteTransition(label = "orb")
    val glow by breathe.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )
    Canvas(modifier.size(diameter)) {
        val r = this.size.minDimension / 2f * 0.82f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val amount = lit.coerceIn(0f, 1f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Rose.copy(alpha = glow), Color.Transparent),
                center = c, radius = r * 1.5f,
            ),
            radius = r * 1.5f, center = c,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF5A3238), Color(0xFF1E0F11), Color(0xFF0A0506)),
                center = Offset(c.x - r * 0.25f, c.y - r * 0.30f), radius = r * 1.3f,
            ),
            radius = r, center = c,
        )
        val sphere = Path().apply { addOval(Rect(c, r)) }
        val shadow = Path().apply {
            addOval(Rect(Offset(c.x + r * (0.14f + 0.50f * amount), c.y - r * 0.04f), r))
        }
        val rim = Path.combine(PathOperation.Difference, sphere, shadow)
        drawPath(
            rim,
            brush = Brush.linearGradient(
                colors = listOf(Rose.copy(alpha = 0.95f), Rose.copy(alpha = 0.08f)),
                start = Offset(c.x - r, c.y), end = Offset(c.x + r * 0.2f, c.y),
            ),
        )
        drawCircle(Color.White.copy(alpha = 0.14f), radius = r, center = c, style = Stroke(width = r * 0.02f))
    }
}
