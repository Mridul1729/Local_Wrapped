package com.localwrapped.app.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.localwrapped.app.Prefs
import com.localwrapped.app.data.AppDatabase
import com.localwrapped.app.service.NowPlaying
import com.localwrapped.app.stats.WrappedStats
import com.localwrapped.app.stats.computeStats
import com.localwrapped.app.stats.filterPlays
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PhasesApp(listenerEnabled: Boolean, onGrant: () -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    var darkOverride by remember { mutableStateOf(Prefs.dark(context)) }
    val dark = darkOverride ?: systemDark

    PhasesTheme(dark) {
        PhasesRoot(
            dark = dark,
            onToggleTheme = {
                val next = !dark
                darkOverride = next
                Prefs.setDark(context, next)
            },
            listenerEnabled = listenerEnabled,
            onGrant = onGrant,
        )
    }
}

@Composable
private fun PhasesRoot(dark: Boolean, onToggleTheme: () -> Unit, listenerEnabled: Boolean, onGrant: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).playDao() }
    val plays by dao.all().collectAsState(initial = emptyList())
    val now by NowPlaying.state.collectAsState()

    var tab by rememberSaveable { mutableStateOf(0) }
    var showImport by rememberSaveable { mutableStateOf(false) }
    var rangeChoice by rememberSaveable { mutableStateOf(-1) }
    var userName by remember { mutableStateOf(Prefs.name(context)) }
    var editingName by remember { mutableStateOf(false) }
    val year = remember { LocalDate.now().year }

    val cycleHasData = remember(plays) { filterPlays(plays, 0).isNotEmpty() }
    val range = if (rangeChoice >= 0) rangeChoice else if (cycleHasData) 0 else 2
    val shown = remember(plays, range) { filterPlays(plays, range) }
    val stats by produceState<WrappedStats?>(initialValue = null, shown) {
        value = withContext(Dispatchers.Default) { if (shown.isEmpty()) null else computeStats(shown) }
    }
    val period = when (range) {
        0 -> "This Cycle"
        1 -> "$year"
        else -> "All Time"
    }
    val storyTitle = when (range) {
        1 -> "$year Lunar Wrapped"
        0 -> "Cycle Wrapped"
        else -> "Lunar Wrapped"
    }

    // Transparent system bars with icons that match our (possibly overridden) theme.
    val activity = context as? ComponentActivity
    LaunchedEffect(dark) {
        val style = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
        activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    BackHandler(enabled = showImport || tab != 0) {
        if (showImport) showImport = false else tab = 0
    }

    val chrome = !showImport && tab != 1

    LiquidBackground {
        Box(Modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                if (chrome) Header(dark, onToggleTheme)
                val screen = if (showImport) 3 else tab
                AnimatedContent(
                    targetState = screen,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (fadeIn(tween(280)) + slideInVertically(tween(280)) { it / 18 }) togetherWith
                            fadeOut(tween(140))
                    },
                    label = "screen",
                ) { key ->
                    when (key) {
                        3 -> ImportScreen(onBack = { showImport = false })
                        0 -> HomeScreen(
                            stats = stats,
                            plays = shown,
                            userName = userName,
                            onEditName = { editingName = true },
                            range = range,
                            onRange = { rangeChoice = it },
                            year = year,
                            now = now,
                            listenerEnabled = listenerEnabled,
                            onGrant = onGrant,
                            onOpenRecap = { tab = 1 },
                            onOpenTemplates = { tab = 2 },
                            onOpenImport = { showImport = true },
                        )
                        1 -> StoryScreen(
                            stats = stats,
                            title = storyTitle,
                            dark = dark,
                            onToggleTheme = onToggleTheme,
                            onClose = { tab = 0 },
                            onShare = { tab = 2 },
                        )
                        else -> TemplatesScreen(stats, period)
                    }
                }
            }
        }
        if (chrome) {
            NavPill(
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
            )
        }
    }

    if (editingName) {
        NameDialog(
            initial = userName,
            onDismiss = { editingName = false },
            onSave = {
                userName = it.trim()
                Prefs.setName(context, userName)
                editingName = false
            },
        )
    }
}

@Composable
private fun Header(dark: Boolean, onToggleTheme: () -> Unit) {
    val p = palette()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(p.card).border(1.dp, p.cardBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) { MoonOrb(0.5f, diameter = 34.dp) }
        Spacer(Modifier.width(10.dp))
        Txt("Phases", PhasesFonts.display(24))
        Spacer(Modifier.weight(1f))
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(p.card)
                .border(1.dp, p.cardBorder, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PhasesIcon(IconKind.LOCK, p.accent, 13.dp)
            Spacer(Modifier.width(5.dp))
            Txt("On-Device", PhasesFonts.body(11, true), color = p.accent)
        }
        Spacer(Modifier.width(10.dp))
        RoundIconButton(if (dark) IconKind.SUN else IconKind.CRESCENT, onToggleTheme)
    }
}

@Composable
private fun NameDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val p = palette()
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.bgBase,
        title = { Txt("What should we call you?", PhasesFonts.display(20)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(24) },
                singleLine = true,
                placeholder = { Txt("Your name", PhasesFonts.body(14), color = p.muted) },
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Txt("Save", PhasesFonts.body(14, true), color = p.primary) } },
        dismissButton = { TextButton(onClick = onDismiss) { Txt("Cancel", PhasesFonts.body(14), color = p.muted) } },
    )
}
