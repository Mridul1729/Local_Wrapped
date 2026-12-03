package com.localwrapped.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.localwrapped.app.data.AppDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var listenerEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    HomeScreen(
                        listenerEnabled = listenerEnabled,
                        onGrant = {
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        listenerEnabled = NotificationManagerCompat
            .getEnabledListenerPackages(this)
            .contains(packageName)
    }
}

@Composable
fun HomeScreen(listenerEnabled: Boolean, onGrant: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).playDao() }
    val totalPlays by dao.totalPlays().collectAsState(initial = 0)
    val totalMs by dao.totalListenedMs().collectAsState(initial = 0L)
    val topTracks by dao.topTracks(5).collectAsState(initial = emptyList())
    val topArtists by dao.topArtists(5).collectAsState(initial = emptyList())
    val recent by dao.recent(20).collectAsState(initial = emptyList())
    val fmt = remember { SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("LocalWrapped", style = MaterialTheme.typography.headlineLarge) }

        if (!listenerEnabled) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("One-time setup", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Allow notification access so the app can see which song is playing. " +
                                "Everything stays on your phone."
                        )
                        Button(onClick = onGrant) { Text("Grant access") }
                    }
                }
            }
        }

        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("$totalPlays plays", style = MaterialTheme.typography.headlineMedium)
                    Text("${totalMs / 60_000} minutes listened")
                }
            }
        }

        item { Text("Top tracks", style = MaterialTheme.typography.titleMedium) }
        items(topTracks) { Text("${it.title} — ${it.artist}  (${it.plays})") }

        item { Text("Top artists", style = MaterialTheme.typography.titleMedium) }
        items(topArtists) { Text("${it.artist}  (${it.plays})") }

        item { Text("Recent", style = MaterialTheme.typography.titleMedium) }
        items(recent) {
            Text("${fmt.format(Date(it.startedAt))}  ${it.title} — ${it.artist}")
        }
    }
}
