package com.localwrapped.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.localwrapped.app.data.PlayEvent
import com.localwrapped.app.stats.Ranked
import com.localwrapped.app.stats.WrappedStats
import java.text.SimpleDateFormat
import java.time.LocalTime
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    listenerEnabled: Boolean,
    onGrant: () -> Unit,
    plays: List<PlayEvent>,
    stats: WrappedStats?,
) {
    val fmt = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }
    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Good night"
        }
    }
    val total = plays.size
    val lit = (total / 100f).coerceAtMost(1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(greeting, color = PhasesLavender)
                Text("Phases", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = PhasesGold)
            }
        }

        if (!listenerEnabled) {
            item {
                GlassCard(Modifier.fillMaxWidth(), tint = PhasesGold) {
                    Text("One-time setup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Allow notification access so Phases can see which song is playing. Nothing leaves your phone.")
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onGrant) { Text("Grant access") }
                }
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth(), corner = 32.dp, contentPadding = 24.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Moon(lit = lit, diameter = 150.dp)
                    Spacer(Modifier.height(14.dp))
                    Text("$total plays", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("${moonPhaseName(lit)} · ${(lit * 100).toInt()}% lit", color = PhasesGold)
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(lit)
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(PhasesLavender, PhasesGold)))
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (lit >= 1f) "Full moon reached 🌕" else "${100 - total} plays to a full moon",
                        style = MaterialTheme.typography.bodySmall,
                        color = PhasesLavender,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        if (stats == null) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Nothing here yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Play a song for 30 seconds in any music app and it will appear here. Or open the Import tab to bring in your old history.")
                }
            }
        } else {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Minutes", "${stats.minutes}", Modifier.weight(1f))
                    StatTile("Artists", "${stats.uniqueArtists}", Modifier.weight(1f))
                    StatTile("Streak", "${stats.longestStreak}d", Modifier.weight(1f))
                }
            }
            item { SectionTitle("Top artists") }
            item { RankCard(stats.topArtists) }
            item { SectionTitle("Top tracks") }
            item { RankCard(stats.topTracks) }
            item { SectionTitle("Recent") }
            items(plays.takeLast(10).reversed()) { p ->
                GlassCard(Modifier.fillMaxWidth(), corner = 18.dp, contentPadding = 12.dp) {
                    Text(p.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${p.artist} · ${fmt.format(Date(p.startedAt))}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = PhasesLavender,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier, corner = 20.dp, contentPadding = 14.dp) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = PhasesGold, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = PhasesLavender)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
}

@Composable
private fun RankCard(items: List<Ranked>) {
    val max = (items.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    GlassCard(Modifier.fillMaxWidth()) {
        items.forEachIndexed { i, r ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", color = PhasesGold, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                    if (r.sub.isNotEmpty()) {
                        Text(r.sub, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = PhasesLavender)
                    }
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .fillMaxWidth(r.count.toFloat() / max)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Brush.horizontalGradient(listOf(PhasesLavender, PhasesGold)))
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text("${r.count}x", color = PhasesLavender)
            }
            if (i < items.lastIndex) Spacer(Modifier.height(14.dp))
        }
    }
}
