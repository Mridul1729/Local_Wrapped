package com.localwrapped.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.localwrapped.app.data.AppDatabase
import com.localwrapped.app.stats.WrappedStats
import com.localwrapped.app.stats.computeStats

@Composable
fun PhasesApp(
    listenerEnabled: Boolean,
    onGrant: () -> Unit,
    onShare: (WrappedStats) -> Unit,
) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).playDao() }
    val plays by dao.all().collectAsState(initial = emptyList())
    val stats = remember(plays) { if (plays.isEmpty()) null else computeStats(plays) }
    var tab by rememberSaveable { mutableStateOf(0) }

    Scaffold(
        containerColor = PhasesNight,
        bottomBar = {
            NavigationBar(containerColor = PhasesCard) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Text("🌙") },
                    label = { Text("Home") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Text("✨") },
                    label = { Text("Wrapped") },
                )
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            if (tab == 0) {
                HomeScreen(listenerEnabled, onGrant, plays, stats)
            } else {
                WrappedScreen(stats) { stats?.let(onShare) }
            }
        }
    }
}
