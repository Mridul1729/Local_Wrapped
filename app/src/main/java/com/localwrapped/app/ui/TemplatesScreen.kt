package com.localwrapped.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.localwrapped.app.data.ArtStore
import com.localwrapped.app.share.ShareCard
import com.localwrapped.app.share.ShareTarget
import com.localwrapped.app.share.Template
import com.localwrapped.app.stats.WrappedStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun TemplatesScreen(stats: WrappedStats?, period: String) {
    val p = palette()
    val context = LocalContext.current
    var filter by remember { mutableStateOf(0) }
    var sharing by remember { mutableStateOf<Template?>(null) }

    if (stats == null || stats.totalPlays < 3) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MoonOrb(0.1f, diameter = 130.dp)
            Spacer(Modifier.height(16.dp))
            Txt("No cards yet", PhasesFonts.display(26), textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Txt("Play a few songs (3+) or import your history to unlock your recap cards.", PhasesFonts.body(14), color = p.muted, textAlign = TextAlign.Center)
        }
        return
    }

    // Rendered off the main thread so the screen opens instantly; refreshes when new covers arrive.
    val artVersion by ArtStore.version.collectAsState()
    val previews by produceState<Map<Template, ImageBitmap>>(emptyMap(), stats, period, artVersion) {
        value = withContext(Dispatchers.Default) {
            Template.values().associateWith { ShareCard.render(stats, it, period, 0.3f, context).asImageBitmap() }
        }
    }

    val chips = listOf("All Cards", "Aura", "Orbit", "Nocturnal", "Signature", "Rotation", "Clock")
    val shown = Template.values().filter { filter == 0 || it.ordinal == filter - 1 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Appear(0) {
                Column {
                    Txt("Recap Card Templates", PhasesFonts.display(28))
                    Spacer(Modifier.height(4.dp))
                    Txt("${Template.values().size} cards generated from your local listening vault.", PhasesFonts.body(13), color = p.muted)
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEachIndexed { i, c -> Chip(c, filter == i) { filter = i } }
            }
        }
        itemsIndexed(shown) { index, t ->
            Appear(index.coerceAtMost(4)) {
                GlassCard(Modifier.fillMaxWidth(), corner = 28.dp, padding = 14.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Label(t.tag)
                        Label(period, p.muted)
                    }
                    Spacer(Modifier.height(10.dp))
                    val preview = previews[t]
                    if (preview != null) {
                        Image(
                            bitmap = preview,
                            contentDescription = t.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(20.dp)),
                        )
                    } else {
                        Box(Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(20.dp)).background(p.cardInner))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Txt(t.title, PhasesFonts.body(13, true), color = p.muted)
                        PillButton("Use Card", { sharing = t }, small = true, filled = false)
                    }
                }
            }
        }
    }

    sharing?.let { t ->
        val go = { target: ShareTarget ->
            ShareCard.shareTo(context, stats, t, period, target)
            sharing = null
        }
        AlertDialog(
            onDismissRequest = { sharing = null },
            containerColor = p.bgBase,
            title = { Txt("Share ${t.title}", PhasesFonts.display(20)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("Instagram Story", { go(ShareTarget.INSTAGRAM_STORY) }, Modifier.fillMaxWidth())
                    PillButton("WhatsApp", { go(ShareTarget.WHATSAPP) }, Modifier.fillMaxWidth(), filled = false)
                    PillButton("Snapchat", { go(ShareTarget.SNAPCHAT) }, Modifier.fillMaxWidth(), filled = false)
                    PillButton("More…", { go(ShareTarget.OTHER) }, Modifier.fillMaxWidth(), filled = false)
                }
            },
            confirmButton = {},
        )
    }
}
