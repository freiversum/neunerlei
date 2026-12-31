// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package de.linuxundich.neunerlei

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.linuxundich.neunerlei.ui.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) open(intent)
        setContent {
            val dark = when (model.settings.theme) { ThemeMode.System -> isSystemInDarkTheme(); ThemeMode.Light -> false; ThemeMode.Dark -> true }
            // Der Gewinnbildschirm hat die Primärfarbe: hell im dunklen, dunkel im hellen Design
            val lightBars = if (model.win != null) dark else !dark
            LaunchedEffect(lightBars) {
                val t = android.graphics.Color.TRANSPARENT
                val style = if (lightBars) SystemBarStyle.light(t, t) else SystemBarStyle.dark(t)
                enableEdgeToEdge(style, style)
            }
            AppTheme(dark) { App(model) }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); open(intent) }
    override fun onPause() { super.onPause(); model.keep() }
    private fun open(intent: Intent?) { if (intent?.action == Intent.ACTION_VIEW) intent.dataString?.let(model::openLink) }
}

@Composable
private fun App(m: AppModel) {
    val snack = remember { SnackbarHostState() }; val scope = rememberCoroutineScope(); val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) { m.messages.collect { snack.currentSnackbarData?.dismiss(); scope.launch { snack.showSnackbar(context.getString(it)) } } }
    BackHandler(m.screen != Screen.Home) { m.win = null; m.go(if (m.screen == Screen.Level) Screen.Stats else Screen.Home) }
    val motion = MaterialTheme.motionScheme
    Surface(color = MaterialTheme.colorScheme.surface) {
        Box {
            Column {
                AnimatedContent(m.screen, Modifier.weight(1f), {
                    val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    (slideInHorizontally(motion.defaultSpatialSpec()) { dir * it / 8 } + fadeIn(motion.defaultEffectsSpec())) togetherWith fadeOut(motion.fastEffectsSpec())
                }, label = "Seite") {
                    when (it) { Screen.Home -> HomeScreen(m); Screen.Stats -> StatsScreen(m); Screen.Settings -> SettingsScreen(m); Screen.Game -> GameScreen(m); Screen.Create -> CreateScreen(m); Screen.Level -> LevelScreen(m) }
                }
                if (m.screen.ordinal <= Screen.Settings.ordinal) NavBar(m)
            }
            if (m.loading) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = .4f)).clickable(null, null) {}, Alignment.Center) { ContainedLoadingIndicator(Modifier.size(96.dp)) }
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = if (m.screen.ordinal <= Screen.Settings.ordinal) 72.dp else 8.dp))
        }
    }
}
