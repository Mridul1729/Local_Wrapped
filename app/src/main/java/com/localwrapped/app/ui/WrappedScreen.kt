package com.localwrapped.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    listOf(Color(0xFF3B1E7A), Color(0xFF12123A)),
    listOf(Color(0xFF5B1F6B), Color(0xFF14102E)),
    listOf(Color(0xFF1F3A7A), Color(0xFF0B0B1E)),
    listOf(Color(0xFF6B3A1B), Color(0xFF1A0F1E)),
    listOf(Color(0xFF1B5B6B), Color(0xFF0B1220)),
    listOf(Color(0xFF3B1E7A), Color(0xFF0B0B1E)),
)

@OptIn(ExperimentalFoundationApi::class)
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
                "Listen to a few more songs (3+ plays) and your story will appear here.",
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
        Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (page) {
            0 -> {
                Moon(lit = 1f, diameter = 180.dp)
                Spacer(Modifier.height(28.dp))
                Label("WELCOME TO")
                Text("Your Phases", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = PhasesGold)
                Spacer(Modifier.height(12.dp))
                Body("Swipe to see how you listened.")
            }
            1 -> {
                Label("YOU LISTENED FOR")
                Big("${s.minutes}")
                Text("minutes", fontSize = 28.sp, color = Color.White)
                Spacer(Modifier.height(12.dp))
                Body("across ${s.totalPlays} plays")
            }
            2 -> {
                Label("YOUR TOP ARTIST")
                Name(s.topArtists.firstOrNull()?.name ?: "-")
                Body("${s.topArtists.firstOrNull()?.count ?: 0} plays")
                Spacer(Modifier.height(28.dp))
                RankList(s.topArtists.drop(1), startRank = 2)
            }
            3 -> {
                Label("YOUR TOP SONG")
                Name(s.topTracks.firstOrNull()?.name ?: "-")
                Body(s.topTracks.firstOrNull()?.sub ?: "")
                Spacer(Modifier.height(28.dp))
                RankList(s.topTracks.drop(1), startRank = 2)
            }
            4 -> {
                Label("YOU LISTEN MOST AT")
                Big(s.peakHourLabel)
                Spacer(Modifier.height(12.dp))
                Body("Your busiest day is ${s.busiestDay}.")
            }
            5 -> {
                Label("YOUR VARIETY")
                Big("${s.uniqueArtists}")
                Text("different artists", fontSize = 28.sp, color = Color.White)
                Spacer(Modifier.height(12.dp))
                Body("${s.uniqueTracks} unique songs")
                Body("Longest streak: ${s.longestStreak} day${if (s.longestStreak == 1) "" else "s"}")
            }
            else -> {
                Label("YOUR LISTENING PERSONALITY")
                Text(s.personality.emoji, fontSize = 72.sp)
                Spacer(Modifier.height(8.dp))
                Name(s.personality.title)
                Spacer(Modifier.height(8.dp))
                Body(s.personality.blurb)
                Spacer(Modifier.height(32.dp))
                Button(onClick = onShare) { Text("Share my Phases") }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, fontSize = 14.sp, letterSpacing = 3.sp, color = PhasesLavender, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun Big(text: String) {
    Text(text, fontSize = 84.sp, fontWeight = FontWeight.Bold, color = PhasesGold, maxLines = 1, textAlign = TextAlign.Center)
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
    Text(text, fontSize = 18.sp, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
}

@Composable
private fun RankList(items: List<Ranked>, startRank: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        items.forEachIndexed { i, r ->
            Text(
                "${startRank + i}. ${r.name}",
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
