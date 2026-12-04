package com.localwrapped.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.localwrapped.app.stats.WrappedStats
import com.localwrapped.app.stats.fmtInt
import kotlinx.coroutines.launch

private const val PAGES = 4

@Composable
fun StoryScreen(
    stats: WrappedStats?,
    title: String,
    dark: Boolean,
    onToggleTheme: () -> Unit,
    onClose: () -> Unit,
    onShare: () -> Unit,
) {
    val p = palette()
    val pager = rememberPagerState(pageCount = { PAGES })
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(PAGES) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i <= pager.currentPage) p.primary else p.cardBorder)
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PhasesIcon(IconKind.CRESCENT, p.primary, 16.dp)
                Spacer(Modifier.width(8.dp))
                Txt(title, PhasesFonts.body(12, true))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundIconButton(if (dark) IconKind.SUN else IconKind.CRESCENT, onToggleTheme)
                RoundIconButton(IconKind.CLOSE, onClose)
            }
        }

        if (stats == null) {
            GlassCard(Modifier.weight(1f).fillMaxWidth(), corner = 32.dp, padding = 24.dp) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    MoonOrb(0.1f, diameter = 160.dp)
                    Spacer(Modifier.height(16.dp))
                    Txt("Your story is warming up", PhasesFonts.display(26), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Txt("Listen to a few songs or import your history and it will appear here.", PhasesFonts.body(14), color = p.muted, textAlign = TextAlign.Center)
                }
            }
        } else {
            GlassCard(Modifier.weight(1f).fillMaxWidth(), corner = 32.dp, padding = 0.dp) {
                HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                    Column(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val off = abs((pager.currentPage - page) + pager.currentPageOffsetFraction)
                                alpha = 1f - off * 0.55f
                                scaleX = 1f - off * 0.07f
                                scaleY = 1f - off * 0.07f
                            }
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when (page) {
                            0 -> {
                                Label("Your listening phase")
                                Spacer(Modifier.height(16.dp))
                                MoonOrb(stats.phaseLit, diameter = 210.dp)
                                Spacer(Modifier.height(12.dp))
                                Txt(stats.phaseName, PhasesFonts.display(38), textAlign = TextAlign.Center)
                                Spacer(Modifier.height(10.dp))
                                val top = stats.topArtists.firstOrNull()?.name ?: "your favourites"
                                Txt(
                                    "You logged ${fmtInt(stats.minutes)} minutes locally, peaking around ${stats.peakTimeLabel} with $top on repeat.",
                                    PhasesFonts.body(14), color = p.muted, textAlign = TextAlign.Center,
                                )
                            }
                            1 -> {
                                Label("Top artist orbit")
                                Spacer(Modifier.height(14.dp))
                                Txt(stats.topArtists.firstOrNull()?.name ?: "-", PhasesFonts.display(36), textAlign = TextAlign.Center, maxLines = 2)
                                Txt("${fmtInt(stats.topArtists.firstOrNull()?.minutes ?: 0)} min", PhasesFonts.mono(14), color = p.primary)
                                Spacer(Modifier.height(20.dp))
                                stats.topArtists.drop(1).forEachIndexed { i, r ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Txt("0${i + 2}  ${r.name}", PhasesFonts.body(14, true), maxLines = 1, modifier = Modifier.weight(1f))
                                        Txt("${fmtInt(r.minutes)}m", PhasesFonts.mono(12), color = p.muted)
                                    }
                                }
                            }
                            2 -> {
                                Label("Nocturnal peak")
                                Spacer(Modifier.height(14.dp))
                                Txt(stats.peakTimeLabel, PhasesFonts.mono(50), textAlign = TextAlign.Center, maxLines = 1)
                                Spacer(Modifier.height(14.dp))
                                ClockBars(stats.hourCounts, Modifier.fillMaxWidth().height(70.dp))
                                Spacer(Modifier.height(10.dp))
                                Txt(
                                    "${stats.nightShare}% of your plays happen after moonrise, and ${stats.lateMinutesShare}% of your minutes land after 9 PM.",
                                    PhasesFonts.body(14), color = p.muted, textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(10.dp))
                                Txt("Busiest day: ${stats.busiestDay}", PhasesFonts.body(13, true), color = p.accent)
                            }
                            else -> {
                                Label("Signature track")
                                Spacer(Modifier.height(14.dp))
                                val t = stats.rotation.firstOrNull()
                                ArtTile(t?.name ?: "-", t?.sub ?: "", 120.dp)
                                Spacer(Modifier.height(14.dp))
                                Txt(t?.name ?: "-", PhasesFonts.display(30), textAlign = TextAlign.Center, maxLines = 2)
                                Txt(t?.sub ?: "", PhasesFonts.body(14), color = p.muted)
                                Spacer(Modifier.height(14.dp))
                                Txt(
                                    "${stats.uniqueArtists} artists · ${stats.uniqueTracks} songs · ${stats.longestStreak}-day streak",
                                    PhasesFonts.mono(12), color = p.muted, textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(18.dp))
                                PillButton("Share this recap", onShare)
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PillButton("← Prev", {
                    scope.launch { if (pager.currentPage > 0) pager.animateScrollToPage(pager.currentPage - 1) }
                }, filled = false, small = true)
                Txt("${pager.currentPage + 1} / $PAGES", PhasesFonts.mono(12), color = p.muted)
                PillButton(if (pager.currentPage == PAGES - 1) "Share →" else "Next →", {
                    scope.launch {
                        if (pager.currentPage < PAGES - 1) pager.animateScrollToPage(pager.currentPage + 1) else onShare()
                    }
                }, small = true)
            }
        }
    }
}
