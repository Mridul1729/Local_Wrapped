package com.localwrapped.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.localwrapped.app.data.PlayEvent
import com.localwrapped.app.service.NowTrack
import com.localwrapped.app.stats.WrappedStats
import com.localwrapped.app.stats.fmtInt

@Composable
fun HomeScreen(
    stats: WrappedStats?,
    plays: List<PlayEvent>,
    userName: String,
    onEditName: () -> Unit,
    range: Int,
    onRange: (Int) -> Unit,
    year: Int,
    now: NowTrack?,
    listenerEnabled: Boolean,
    onGrant: () -> Unit,
    onOpenRecap: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenImport: () -> Unit,
) {
    val p = palette()
    val pct = ((stats?.phaseLit ?: 0f) * 100).toInt()
    val phase = stats?.phaseName ?: "New Moon"
    val title = if (userName.isBlank()) "Your Listening Phase" else "$userName's Listening Phase"

    val last = plays.lastOrNull()
    val nowTitle: String? = now?.title ?: last?.title
    val nowArtist: String = now?.artist ?: last?.artist ?: ""
    val nowLabel = when {
        now != null && now.playing -> "Listening Now · Saved Locally"
        now != null -> "Paused · Saved Locally"
        else -> "Last Played · Saved Locally"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Appear(0) { SegmentedTabs(listOf("This Cycle", "$year", "All Time"), range, onRange) } }

        if (!listenerEnabled) {
            item {
                Appear(1) {
                    GlassCard(Modifier.fillMaxWidth(), inner = true) {
                        Label("One-time setup", p.primary)
                        Spacer(Modifier.height(4.dp))
                        Txt("Allow notification access so Phases can see which song is playing. Nothing leaves your phone.", PhasesFonts.body(13))
                        Spacer(Modifier.height(10.dp))
                        PillButton("Grant access", onGrant, small = true)
                    }
                }
            }
        }

        item {
            Appear(1) {
                GlassCard(Modifier.fillMaxWidth(), corner = 32.dp, padding = 20.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Label("$phase · $pct%", p.primary)
                            Spacer(Modifier.height(6.dp))
                            Txt(title, PhasesFonts.display(30), modifier = Modifier.clickable(onClick = onEditName))
                        }
                        Spacer(Modifier.width(8.dp))
                        MoonOrb(lit = stats?.phaseLit ?: 0f, diameter = 96.dp)
                    }
                    Spacer(Modifier.height(14.dp))
                    if (nowTitle != null) {
                        GlassCard(Modifier.fillMaxWidth(), corner = 20.dp, padding = 12.dp, inner = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ArtTile(nowTitle, nowArtist, 52.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Label(nowLabel)
                                    Txt(nowTitle, PhasesFonts.body(15, true), maxLines = 1)
                                    Txt(nowArtist, PhasesFonts.body(12), color = p.muted, maxLines = 1)
                                }
                            }
                        }
                    } else {
                        Txt(
                            "Play a song for 30 seconds in any music app and it appears here. Or import your history from the link below.",
                            PhasesFonts.body(13), color = p.muted,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Txt("${fmtInt(plays.size.toLong())} plays", PhasesFonts.mono(12), color = p.muted)
                        PillButton("Open Recap", onOpenRecap, small = true)
                    }
                }
            }
        }

        if (stats != null) {
            item {
                Appear(2) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassCard(Modifier.weight(1f), corner = 24.dp, padding = 14.dp) {
                            Label("Minutes Logged", p.muted)
                            Spacer(Modifier.height(6.dp))
                            AnimatedCount(stats.minutes, PhasesFonts.mono(28))
                            Txt("${stats.lateMinutesShare}% after 9 PM", PhasesFonts.body(12, true), color = p.accent, maxLines = 1)
                        }
                        GlassCard(Modifier.weight(1f), corner = 24.dp, padding = 14.dp) {
                            Label("Nocturnal Peak", p.muted)
                            Spacer(Modifier.height(6.dp))
                            Txt(stats.peakTimeLabel, PhasesFonts.mono(28), maxLines = 1)
                            Txt("${stats.nightShare}% moonrise", PhasesFonts.body(12, true), color = p.accent, maxLines = 1)
                        }
                    }
                }
            }

            item {
                Appear(3) {
                    Column {
                        Txt("Top Artists", PhasesFonts.display(22))
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(stats.topArtists) { r ->
                                Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    ArtTile(r.name, r.name, 70.dp, circle = true, artistImage = true)
                                    Spacer(Modifier.height(6.dp))
                                    Txt(r.name, PhasesFonts.body(11, true), maxLines = 1, textAlign = TextAlign.Center)
                                    Txt("${fmtInt(r.minutes)}m", PhasesFonts.mono(10), color = p.muted, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Appear(4) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Txt("Top Rotation", PhasesFonts.display(22))
                        Txt("Recap Cards", PhasesFonts.body(12, true), color = p.primary, modifier = Modifier.clickable(onClick = onOpenTemplates))
                    }
                }
            }
            item {
                Appear(5) {
                    GlassCard(Modifier.fillMaxWidth(), corner = 28.dp, padding = 0.dp) {
                        stats.rotation.forEachIndexed { i, r ->
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Txt("0${i + 1}", PhasesFonts.mono(12), color = p.muted)
                                Spacer(Modifier.width(12.dp))
                                ArtTile(r.name, r.sub, 46.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Txt(r.name, PhasesFonts.body(14, true), maxLines = 1)
                                    Txt(r.sub, PhasesFonts.body(12), color = p.muted, maxLines = 1)
                                }
                                Spacer(Modifier.width(8.dp))
                                Txt("${fmtInt(r.minutes)} min", PhasesFonts.mono(12), color = p.muted, maxLines = 1)
                            }
                            if (i < stats.rotation.lastIndex) Divider()
                        }
                    }
                }
            }

            item {
                Appear(6) {
                    GlassCard(Modifier.fillMaxWidth(), corner = 28.dp, padding = 16.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Label("Listening Clock", p.muted)
                            Txt("Peak ${stats.peakHourLabel}", PhasesFonts.mono(11), color = p.accent)
                        }
                        Spacer(Modifier.height(12.dp))
                        ClockBars(stats.hourCounts, Modifier.fillMaxWidth().height(86.dp))
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("12a", "6a", "12p", "6p", "11p").forEach { Txt(it, PhasesFonts.mono(10), color = p.muted) }
                        }
                    }
                }
            }
        }

        item {
            Appear(7) {
                GlassCard(Modifier.fillMaxWidth().clickable(onClick = onOpenImport), corner = 24.dp, padding = 16.dp, inner = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Txt("Import your listening history", PhasesFonts.body(14, true))
                            Txt("Spotify · YouTube Music · CSV", PhasesFonts.body(12), color = p.muted)
                        }
                        Txt("→", PhasesFonts.body(18, true), color = p.primary)
                    }
                }
            }
        }
    }
}
