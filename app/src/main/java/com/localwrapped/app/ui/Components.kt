package com.localwrapped.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Txt(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = palette().text,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null,
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
    )
}

/** Soft pink / mint (light) or burgundy / green (dark) liquid glow behind everything. */
@Composable
fun LiquidBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = palette()
    val transition = rememberInfiniteTransition(label = "liquid")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift",
    )
    Box(modifier.fillMaxSize().background(p.bgBase)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun orb(cx: Float, cy: Float, r: Float, color: Color) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color, Color.Transparent),
                        center = Offset(cx, cy), radius = r,
                    ),
                    radius = r, center = Offset(cx, cy),
                )
            }
            if (p.dark) {
                orb(w * (0.95f - 0.20f * drift), h * 0.08f, w * 1.10f, p.blobA.copy(alpha = 0.75f))
                orb(w * (0.05f + 0.15f * drift), h * 0.62f, w * 0.95f, p.blobB.copy(alpha = 0.55f))
            } else {
                orb(w * (0.15f + 0.20f * drift), h * 0.03f, w * 1.05f, p.blobA.copy(alpha = 0.85f))
                orb(w * (0.05f + 0.15f * drift), h * 0.60f, w * 0.90f, p.blobB.copy(alpha = 0.75f))
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = 28.dp,
    padding: Dp = 16.dp,
    inner: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = palette()
    val shape = RoundedCornerShape(corner)
    val base = if (!p.dark && !inner) {
        modifier.shadow(10.dp, shape, ambientColor = Color(0x22780026), spotColor = Color(0x22780026))
    } else {
        modifier
    }
    Column(
        modifier = base
            .clip(shape)
            .background(if (inner) p.cardInner else p.card)
            .border(1.dp, p.cardBorder, shape)
            .padding(padding),
        content = content,
    )
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    small: Boolean = false,
) {
    val p = palette()
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (filled) Modifier.background(p.primary)
                else Modifier.background(p.card).border(1.dp, p.cardBorder, shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (small) 14.dp else 22.dp, vertical = if (small) 8.dp else 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Txt(
            text, PhasesFonts.body(if (small) 12 else 14, bold = true),
            color = if (filled) p.onPrimary else p.text, maxLines = 1,
        )
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = palette()
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) p.primary else p.card)
            .border(1.dp, if (selected) p.primary else p.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Txt(text, PhasesFonts.body(12, bold = true), color = if (selected) p.onPrimary else p.text, maxLines = 1)
    }
}

@Composable
fun SegmentedTabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = palette()
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.card)
            .border(1.dp, p.cardBorder, shape)
            .padding(4.dp),
    ) {
        items.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (sel) p.primary else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Txt(label, PhasesFonts.body(13, bold = true), color = if (sel) p.onPrimary else p.muted, maxLines = 1)
            }
        }
    }
}

/** Floating bottom pill: Home / Story / Templates. */
@Composable
fun NavPill(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = palette()
    val shape = RoundedCornerShape(32.dp)
    val items = listOf(
        Triple(IconKind.HOME, "Home", 0),
        Triple(IconKind.STAR, "Story", 1),
        Triple(IconKind.LAYERS, "Templates", 2),
    )
    Row(
        modifier
            .shadow(if (p.dark) 0.dp else 12.dp, shape, ambientColor = Color(0x33780026), spotColor = Color(0x33780026))
            .clip(shape)
            .background(p.navBg)
            .border(1.dp, p.cardBorder, shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEach { (icon, label, index) ->
            val sel = index == selected
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (sel) p.primary else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PhasesIcon(icon, if (sel) p.onPrimary else p.muted, 20.dp)
                Txt(label, PhasesFonts.body(11, bold = true), color = if (sel) p.onPrimary else p.muted, maxLines = 1)
            }
        }
    }
}

@Composable
fun ArtTile(name: String, size: Dp, modifier: Modifier = Modifier) {
    val (a, b) = ArtColors.pair(name)
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size / 4))
            .background(Brush.linearGradient(listOf(Color(a), Color(b)))),
        contentAlignment = Alignment.Center,
    ) {
        Txt(
            name.trim().take(1).uppercase(),
            PhasesFonts.display((size.value * 0.42f).toInt().coerceAtLeast(10)),
            color = Color.White.copy(alpha = 0.92f), maxLines = 1,
        )
    }
}

@Composable
fun RoundIconButton(kind: IconKind, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = palette()
    Box(
        modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(p.card)
            .border(1.dp, p.cardBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        PhasesIcon(kind, p.text, 18.dp)
    }
}

@Composable
fun Label(text: String, color: Color = palette().accent) {
    Txt(text, PhasesFonts.body(11, bold = true), color = color, maxLines = 1)
}

@Composable
fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(palette().cardBorder))
}
