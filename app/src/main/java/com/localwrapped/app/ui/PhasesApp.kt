package com.localwrapped.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.localwrapped.app.data.AppDatabase
import com.localwrapped.app.stats.computeStats

private val tabs = listOf(
    "🌙" to "Home",
    "✨" to "Wrapped",
    "📤" to "Share",
    "📥" to "Import",
)

@Composable
fun PhasesApp(listenerEnabled: Boolean, onGrant: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).playDao() }
    val plays by dao.all().collectAsState(initial = emptyList())
    val stats = remember(plays) { if (plays.isEmpty()) null else computeStats(plays) }
    var tab by rememberSaveable { mutableStateOf(0) }

    AuroraBackground {
        Box(Modifier.fillMaxSize()) {
            when (tab) {
                0 -> HomeScreen(listenerEnabled, onGrant, plays, stats)
                1 -> WrappedScreen(stats, onShare = { tab = 2 })
                2 -> ShareScreen(stats)
                else -> ImportScreen()
            }
        }
        GlassNavBar(
            selected = tab,
            items = tabs,
            onSelect = { tab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}
