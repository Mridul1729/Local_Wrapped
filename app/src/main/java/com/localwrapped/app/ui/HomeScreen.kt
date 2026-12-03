package com.localwrapped.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.localwrapped.app.data.PlayEvent
import com.localwrapped.app.stats.Ranked
import com.localwrapped.app.stats.WrappedStats
import java.text.SimpleDateFormat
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
    val total = plays.size
    val lit = (total / 100f).coerceAtMost(1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Phases", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = PhasesGold)
                Text("Your music, your year, only on your phone.", color = PhasesLavender)
            }
        }

        if (!listenerEnabled) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = PhasesIndigo)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("One-time setup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Allow notification access so Phases can see which song is playing. Nothing leaves your phone.")
                        Button(onClick = onGrant) { Text("Grant access") }
                    }
                }
            }
        }

        item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = PhasesCard)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Moon(lit = lit, diameter = 96.dp)
                    Spacer(Modifier.width(20.dp))
                    Column {
                        Text("$total plays", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("${stats?.minutes ?: 0} minutes listened", color = PhasesLavender)
                        Text(
                            if (lit >= 1f) "Full moon reached 🌕"
                            else "Moon ${(lit * 100).toInt()}% full · ${100 - total} plays to go",
                            style = MaterialTheme.typography.bodySmall,
                            color = PhasesGold,
                        )
                    }
                }
            }
        }

        if (stats == null) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = PhasesCard)) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Nothing here yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Play a song for 30 seconds in any music app and it will appear here.")
                    }
                }
            }
        } else {
            item { SectionTitle("Top artists") }
            item { RankCard(stats.topArtists) }
            item { SectionTitle("Top tracks") }
            item { RankCard(stats.topTracks) }
            item { SectionTitle("Recent") }
            items(plays.takeLast(10).reversed()) { p ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = PhasesCard)) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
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
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PhasesGold)
}

@Composable
private fun RankCard(items: List<Ranked>) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = PhasesCard)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.forEachIndexed { i, r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", color = PhasesGold, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                        if (r.sub.isNotEmpty()) {
                            Text(r.sub, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = PhasesLavender)
                        }
                    }
                    Text("${r.count}x", color = PhasesLavender)
                }
            }
        }
    }
}
