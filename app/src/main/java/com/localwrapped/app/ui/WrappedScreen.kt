package com.localwrapped.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localwrapped.app.stats.Ranked
import com.localwrapped.app.stats.WrappedStats

private const val PAGE_COUNT = 7

private val gradients = listOf(
    listOf(Color(0xFF2A1B6B), Color(0xFF0B0B1E)),
    listOf(Color(0xFF7A1FA2), Color(0xFF1A0B2E)),
    listOf(Color(0xFFB83A4B), Color(0xFF1E0B1E)),
    listOf(Color(0xFF0B5FA5), Color(0xFF071428)),
    listOf(Color(0xFFA8541E), Color(0xFF1A0F1E)),
    listOf(Color(0xFF0E7C7B), Color(0xFF0B1220)),
    listOf(Color(0xFF4B2BA8), Color(0xFF0B0B1E)),
)

@Composable
fun WrappedScreen(stats: WrappedStats?, onShare: () -> Unit) {
    if (stats == null || stats.totalPlays < 3) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Moon(lit = 0.2f, diameter = 120.dp)
            Spacer(Modifier.height(24.dp))
            Text("Your Wrapped is warming up", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "Listen to a few more songs (3+ plays), or import your history, and your story will appear here.",
                textAlign = TextAlign.Center,
                color = PhasesLavender,
            )
        }
        return
    }

    val pager = rememberPagerState(pageCount = { PAGE_COUNT })
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(gradients[page]))) {
                // The moon grows through the story: one phase per page.
                Moon(
                    lit = page / (PAGE_COUNT - 1f),
                    diameter = 260.dp,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 80.dp, y = 56.dp).alpha(0.35f),
                )
                StoryPage(page, stats, onShare)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(PAGE_COUNT) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i <= pager.currentPage) PhasesGold else Color.White.copy(alpha = 0.25f))
                )
            }
        }
    }
}

@Composable
private fun StoryPage(page: Int, s: WrappedStats, onShare: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, top = 48.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (page) {
            0 -> {
                Moon(lit = 1f, diameter = 180.dp)
                Spacer(Modifier.height(28.dp))
                Label("WELCOME TO")
                Text("Your Phases", fontSize = 46.sp, fontWeight = FontWeight.Bold, color = PhasesGold)
                Spacer(Modifier.height(12.dp))
                Body("Swipe to see how you listened.")
            }
            1 -> {
                Label("YOU LISTENED FOR")
                CountUp(s.minutes)
                Text("minutes", fontSize = 28.sp, color = Color.White)
                Spacer(Modifier.height(20.dp))
                GlassCard(corner = 20.dp) {
                    val hours = s.minutes / 60
                    Body(if (hours >= 1) "That's about $hours hours across ${s.totalPlays} plays" else "across ${s.totalPlays} plays")
                }
            }
            2 -> {
                Label("YOUR TOP ARTIST")
                Name(s.topArtists.firstOrNull()?.name ?: "-")
                Body("${s.topArtists.firstOrNull()?.count ?: 0} plays")
                Spacer(Modifier.height(24.dp))
                RankPanel(s.topArtists.drop(1), startRank = 2)
            }
            3 -> {
                Label("YOUR TOP SONG")
                Name(s.topTracks.firstOrNull()?.name ?: "-")
                Body(s.topTracks.firstOrNull()?.sub ?: "")
                Spacer(Modifier.height(24.dp))
                RankPanel(s.topTracks.drop(1), startRank = 2)
            }
            4 -> {
                Label("YOU LISTEN MOST AT")
                Big(s.peakHourLabel)
                Spacer(Modifier.height(20.dp))
                GlassCard(corner = 20.dp) { Body("Your busiest day is ${s.busiestDay}") }
            }
            5 -> {
                Label("YOUR VARIETY")
                CountUp(s.uniqueArtists.toLong())
                Text("different artists", fontSize = 28.sp, color = Color.White)
                Spacer(Modifier.height(20.dp))
                GlassCard(corner = 20.dp) {
                    Body("${s.uniqueTracks} unique songs")
                    Spacer(Modifier.height(4.dp))
                    Body("Longest streak: ${s.longestStreak} day${if (s.longestStreak == 1) "" else "s"}")
                }
            }
            else -> {
                Label("YOUR LISTENING PERSONALITY")
                Text(s.personality.emoji, fontSize = 76.sp)
                Spacer(Modifier.height(8.dp))
                Name(s.personality.title)
                Spacer(Modifier.height(8.dp))
                Body(s.personality.blurb)
                Spacer(Modifier.height(32.dp))
                Button(onClick = onShare) { Text("Open share studio ✨") }
            }
        }
    }
}

@Composable
private fun CountUp(target: Long) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) { anim.animateTo(target.toFloat(), tween(1400)) }
    Big("${anim.value.toLong()}")
}

@Composable
private fun Label(text: String) {
    Text(text, fontSize = 14.sp, letterSpacing = 3.sp, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Big(text: String) {
    Text(text, fontSize = 96.sp, fontWeight = FontWeight.Bold, color = PhasesGold, maxLines = 1, textAlign = TextAlign.Center)
}

@Composable
private fun Name(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun Body(text: String) {
    Text(text, fontSize = 18.sp, color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
}

@Composable
private fun RankPanel(items: List<Ranked>, startRank: Int) {
    if (items.isEmpty()) return
    GlassCard(Modifier.fillMaxWidth(), corner = 22.dp) {
        items.forEachIndexed { i, r ->
            Row {
                Text("${startRank + i}", color = PhasesGold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 14.dp))
                Text(r.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (i < items.lastIndex) Spacer(Modifier.height(8.dp))
        }
    }
}
