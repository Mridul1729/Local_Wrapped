package com.localwrapped.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localwrapped.app.importer.HistoryImporter
import kotlinx.coroutines.launch

@Composable
fun ImportScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            status = null
            scope.launch {
                status = try {
                    val r = HistoryImporter.import(context, uri)
                    if (r.added == 0 && r.duplicates == 0) {
                        "No plays found in that file. Make sure it's a Spotify, YouTube Music (Takeout) or CSV export."
                    } else {
                        "Imported ${r.added} plays" +
                            (if (r.duplicates > 0) " (${r.duplicates} were already in Phases)" else "") + "."
                    }
                } catch (e: Throwable) {
                    "Import failed: ${e.message ?: "unknown error"}"
                }
                busy = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Import history", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = PhasesGold)
                Text("Bring in your old listening so your Wrapped isn't empty. Files are read on your phone and never uploaded.", color = PhasesLavender)
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth(), tint = PhasesGold) {
                Button(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !busy) {
                    Text(if (busy) "Importing…" else "Choose a file (.zip, .json, .csv)")
                }
                status?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it)
                }
            }
        }
        item {
            GuideCard(
                "Spotify",
                "1. Open spotify.com/account/privacy in a browser.\n" +
                    "2. Under \"Download your data\", tick Extended streaming history and request it. " +
                    "It can take days (up to 30) to arrive by email.\n" +
                    "3. Download the .zip and pick it here. Plays under 30 seconds are skipped.",
            )
        }
        item {
            GuideCard(
                "YouTube Music",
                "1. Open takeout.google.com.\n" +
                    "2. Choose only YouTube and YouTube Music, and under History pick the JSON format.\n" +
                    "3. Pick the downloaded .zip here. Google doesn't record how long you listened, " +
                    "so each play counts as about 3 minutes.",
            )
        }
        item {
            GuideCard(
                "Last.fm and other CSV files",
                "Any CSV export with artist, track and time columns works (for example the Last.fm export tools). " +
                    "Pick the .csv file here.",
            )
        }
    }
}

@Composable
private fun GuideCard(title: String, body: String) {
    GlassCard(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.88f))
    }
}
