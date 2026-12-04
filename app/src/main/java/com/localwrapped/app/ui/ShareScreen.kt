package com.localwrapped.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.localwrapped.app.share.CardStyle
import com.localwrapped.app.share.ShareCard
import com.localwrapped.app.share.ShareTarget
import com.localwrapped.app.stats.WrappedStats

@Composable
fun ShareScreen(stats: WrappedStats?) {
    val context = LocalContext.current

    if (stats == null || stats.totalPlays < 3) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Moon(lit = 0.3f, diameter = 100.dp)
            Spacer(Modifier.height(20.dp))
            Text("Nothing to share yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Play a few songs or import your history first.", color = PhasesLavender, textAlign = TextAlign.Center)
        }
        return
    }

    val styles = remember { CardStyle.values().toList() }
    val previews = remember(stats) { styles.map { ShareCard.render(stats, it, 0.4f).asImageBitmap() } }
    val pager = rememberPagerState(pageCount = { styles.size })

    Column(
        Modifier.fillMaxSize().padding(top = 16.dp, bottom = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Share studio", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = PhasesGold)
        Text("Swipe to pick a card", color = PhasesLavender)
        Spacer(Modifier.height(12.dp))

        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 64.dp),
            pageSpacing = 14.dp,
        ) { page ->
            Image(
                bitmap = previews[page],
                contentDescription = styles[page].label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(styles.size) { i ->
                Spacer(
                    Modifier
                        .size(if (i == pager.currentPage) 10.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (i == pager.currentPage) PhasesGold else Color.White.copy(alpha = 0.3f))
                )
            }
        }
        Text(styles[pager.currentPage].label, color = Color.White, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(12.dp))

        val current = { styles[pager.currentPage] }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShareButton("Instagram Story", Modifier.weight(1f), primary = true) {
                    ShareCard.shareTo(context, stats, current(), ShareTarget.INSTAGRAM_STORY)
                }
                ShareButton("WhatsApp", Modifier.weight(1f)) {
                    ShareCard.shareTo(context, stats, current(), ShareTarget.WHATSAPP)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShareButton("Snapchat", Modifier.weight(1f)) {
                    ShareCard.shareTo(context, stats, current(), ShareTarget.SNAPCHAT)
                }
                ShareButton("More…", Modifier.weight(1f)) {
                    ShareCard.shareTo(context, stats, current(), ShareTarget.OTHER)
                }
            }
        }
    }
}

@Composable
private fun ShareButton(label: String, modifier: Modifier, primary: Boolean = false, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = if (primary) {
            ButtonDefaults.buttonColors(containerColor = PhasesGold, contentColor = PhasesNight)
        } else {
            ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f), contentColor = Color.White)
        },
        border = if (primary) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
    ) {
        Text(label, maxLines = 1)
    }
}
