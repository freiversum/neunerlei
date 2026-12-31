// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package de.linuxundich.neunerlei.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.linuxundich.neunerlei.*
import de.linuxundich.neunerlei.R
import de.linuxundich.neunerlei.core.GameDifficulty
import de.linuxundich.neunerlei.core.GameType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Gemeinsames Gerüst der drei Hauptseiten: scrollt, gleiche Ränder, höchstens 640 dp breit. */
@Composable
private fun Page(title: String, content: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
    Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 20.dp, bottom = 24.dp), Arrangement.spacedBy(16.dp)) {
        Text(title, Modifier.padding(start = 4.dp), style = MaterialTheme.typography.displayMedium.copy(fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = (-.8).sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        content()
    }
}

@Composable
fun <T> Choice(items: List<Pair<T, String>>, value: T, onChange: (T) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
    items.forEachIndexed { i, (v, label) ->
        ToggleButton(v == value, { onChange(v) }, Modifier.weight(1f).height(48.dp), contentPadding = PaddingValues(horizontal = 4.dp), shapes = when (i) {
            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
            items.size - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        }, colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurface)) { Text(label, maxLines = 1, softWrap = false, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(9.sp, 15.sp, .5.sp)) }
    }
}

private val sizes = GameType.playable.map { it.size to "${it.size}×${it.size}" }

@Composable
private fun Line(title: String, sub: String, onClick: () -> Unit, lead: (@Composable () -> Unit)? = null, trail: (@Composable () -> Unit)? = null) = Surface(onClick, Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(Modifier.padding(start = 20.dp, end = if (trail != null) 8.dp else 20.dp, top = 16.dp, bottom = 16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        lead?.invoke()
        Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp)); Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        trail?.invoke()
    }
}

@Composable
fun HomeScreen(m: AppModel) = Page(stringResource(R.string.app_name)) {
    val s = MaterialTheme.colorScheme; val d = m.data
    var remove by remember { mutableStateOf<SavedGame?>(null) }
    d.games.firstOrNull()?.let { g ->
        Surface({ m.resume(g) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = s.primaryContainer, contentColor = s.onPrimaryContainer) {
            Row(Modifier.padding(20.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.resume_title), style = MaterialTheme.typography.headlineSmall, maxLines = 1, softWrap = false, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(9.sp, 24.sp, .5.sp))
                    Spacer(Modifier.height(4.dp))
                    Text(gameName(g), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp))
                    Text(progress(g, m.settings.noTimer), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp))
                    Spacer(Modifier.height(16.dp))
                    Button({ m.resume(g) }, ButtonDefaults.shapes(), Modifier.height(48.dp), contentPadding = PaddingValues(start = 20.dp, end = 24.dp)) { Icon(Icons.Play, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.resume), maxLines = 1, softWrap = false, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(9.sp, 16.sp, .5.sp)) }
                }
                MiniBoard(g, Modifier.size(124.dp))
            }
        }
    }
    val result = d.dailies.lastOrNull { it.date == m.today }
    Line(stringResource(R.string.daily), when {
        result != null -> result.time?.let { stringResource(R.string.daily_done, clock(it)) } ?: stringResource(R.string.daily_done_plain)
        d.games.any { it.daily == m.today } -> stringResource(R.string.daily_started)
        else -> stringResource(R.string.daily_sub)
    }, m::daily, lead = {
        Box(Modifier.size(48.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(s.tertiaryContainer), Alignment.Center) {
            if (result != null) Icon(Icons.Check, null, tint = s.onTertiaryContainer) else Text(LocalDate.parse(m.today).dayOfMonth.toString(), color = s.onTertiaryContainer, fontFamily = Fonts.heavy, fontSize = 18.sp)
        }
    })
    Surface(shape = RoundedCornerShape(28.dp), color = s.surfaceContainer) {
        Column(Modifier.padding(20.dp), Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.new_game), style = MaterialTheme.typography.titleMedium)
            Choice(sizes, d.size) { m.choose(size = it) }
            Choice(GameDifficulty.playable.map { it.name to difficultyName(it) }, d.difficulty) { m.choose(difficulty = it) }
            Button(m::newGame, ButtonDefaults.shapes(), Modifier.fillMaxWidth().height(72.dp)) { Text(stringResource(R.string.go), fontSize = 22.sp, fontFamily = Fonts.strong) }
        }
    }
    Line(stringResource(R.string.own), stringResource(R.string.own_sub), { m.create() }, lead = {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(s.secondaryContainer), Alignment.Center) { Icon(Icons.Add, null, tint = s.onSecondaryContainer) }
    })
    if (d.games.size > 1) {
        Text(stringResource(R.string.saved), Modifier.padding(start = 4.dp, top = 8.dp), style = MaterialTheme.typography.titleMedium)
        d.games.drop(1).forEach { g ->
            key(g.id) { Line(gameName(g), progress(g, m.settings.noTimer), { m.resume(g) }, lead = { MiniBoard(g, Modifier.size(48.dp)) }) { IconButton({ remove = g }, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Bin, stringResource(R.string.delete)) } } }
        }
    }
    remove?.let { g -> Ask(R.string.delete_game_t, R.string.delete_game, R.string.delete, { remove = null }) { m.deleteGame(g) } }
}

@Composable
private fun gameName(g: SavedGame) = (if (g.daily != null) stringResource(R.string.daily) + ", " + LocalDate.parse(g.daily).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT))
    else (if (g.custom) stringResource(R.string.own) + ", " else "") + sizeName(g.size) + ", " + difficultyName(GameDifficulty.valueOf(g.difficulty)))

@Composable
private fun progress(g: SavedGame, noTimer: Boolean): String { val left = g.values.count { it == 0 }; return pluralStringResource(R.plurals.n_left, left, left) + if (noTimer) "" else ", " + clock(g.time) }

/** Kleines Abbild des Spielstands: vorgegeben, eingetragen, leer. */
@Composable
private fun MiniBoard(g: SavedGame, modifier: Modifier) {
    val c = MaterialTheme.colorScheme.primary; val t = GameType.ofSize(g.size)!!
    Canvas(modifier) {
        val gap = size.width * .012f; val n = g.size; val cell = (size.width - (n - 1) * gap * .8f - gap * 2) / n
        for (i in 0 until n * n) {
            val x = i % n; val y = i / n
            val p = Offset(x * (cell + gap * .8f) + x / t.sectionWidth * (gap * 2 / (n / t.sectionWidth - 1)), y * (cell + gap * .8f) + y / t.sectionHeight * (gap * 2 / (n / t.sectionHeight - 1)))
            drawRoundRect(c, p, Size(cell, cell), CornerRadius(cell * .24f), alpha = if (g.level[i] > 0) 1f else if (g.values[i] > 0) .6f else .16f)
        }
    }
}

@Composable
fun StatsScreen(m: AppModel) = Page(stringResource(R.string.stats)) {
    val s = MaterialTheme.colorScheme
    var size by rememberSaveableSize(m.data.size); var ask by remember { mutableStateOf(false) }
    Choice(sizes, size) { size = it }
    for (d in GameDifficulty.playable) {
        val t = m.data.stats["$size/${d.name}"] ?: Stat()
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.surfaceContainer) {
            Row(Modifier.padding(20.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
                Column {
                    Text(difficultyName(d), style = MaterialTheme.typography.titleMedium)
                    Text(t.best?.let(::clock) ?: "–", fontFamily = Fonts.big, fontSize = 36.sp, lineHeight = 44.sp)
                    Text(stringResource(R.string.best), style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (line in listOf(pluralStringResource(R.plurals.n_games, t.games, t.games), pluralStringResource(R.plurals.n_hints, t.hints, t.hints),
                        stringResource(R.string.average, if (t.gamesNoHints > 0) clock(t.timeNoHints / t.gamesNoHints) else "–"), stringResource(R.string.total, clock(t.totalTime))))
                        Text(line, style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant)
                }
            }
        }
    }
    if (m.data.dailies.isNotEmpty()) {
        val done = m.data.dailies; val hints = done.sumOf { it.hints }
        Head(R.string.daily)
        Text(pluralStringResource(R.plurals.n_games, done.size, done.size) + ", " + pluralStringResource(R.plurals.n_hints, hints, hints) + ", " + stringResource(R.string.total, clock(done.sumOf { it.time ?: 0 })),
            Modifier.padding(start = 4.dp), style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant)
        Group {
            done.asReversed().forEach { d ->
                Surface(shape = RoundedCornerShape(6.dp), color = s.surfaceContainer) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 20.dp, vertical = 10.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(LocalDate.parse(d.date).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)), fontFamily = Fonts.medium, fontSize = 16.sp)
                            Text(if (d.hints > 0) pluralStringResource(R.plurals.n_hints, d.hints, d.hints) else stringResource(R.string.no_hints), style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant)
                        }
                        Text(d.time?.let(::clock) ?: "–", fontFamily = Fonts.clock, fontSize = 20.sp)
                    }
                }
            }
        }
    }
    FilledTonalButton({ ask = true }, ButtonDefaults.shapes(), Modifier.align(Alignment.CenterHorizontally).height(48.dp), enabled = m.data.stats.isNotEmpty()) { Text(stringResource(R.string.reset_stats)) }
    if (ask) Ask(R.string.reset_stats_t, R.string.reset_stats_q, R.string.reset, { ask = false }, m::resetStats)
}

@Composable private fun rememberSaveableSize(initial: Int) = androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(initial) }

@Composable
fun SettingsScreen(m: AppModel) = Page(stringResource(R.string.settings)) {
    val s = m.settings; val context = LocalContext.current
    var info by remember { mutableStateOf<Int?>(null) }
    Head(R.string.s_game)
    Group {
        Toggle(R.string.s_autonotes, R.string.s_autonotes_d, s.autoNotes) { v -> m.set { it.copy(autoNotes = v) } }
        Toggle(R.string.s_remaining, R.string.s_remaining_d, s.remaining) { v -> m.set { it.copy(remaining = v) } }
        Toggle(R.string.s_notimer, R.string.s_notimer_d, s.noTimer) { v -> m.set { it.copy(noTimer = v) } }
        Toggle(R.string.s_timerreset, R.string.s_timerreset_d, s.timerReset && !s.noTimer, !s.noTimer) { v -> m.set { it.copy(timerReset = v) } }
        Toggle(R.string.s_screen, null, s.keepScreenOn) { v -> m.set { it.copy(keepScreenOn = v) } }
    }
    Head(R.string.s_highlight)
    Group {
        Toggle(R.string.s_connected, null, s.connected) { v -> m.set { it.copy(connected = v) } }
        Toggle(R.string.s_vals, null, s.sameValues) { v -> m.set { it.copy(sameValues = v) } }
        Toggle(R.string.s_notes, null, s.sameNotes) { v -> m.set { it.copy(sameNotes = v) } }
        Toggle(R.string.s_errors, null, s.inputError) { v -> m.set { it.copy(inputError = v) } }
    }
    Head(R.string.s_look)
    Choice(listOf(ThemeMode.System to stringResource(R.string.t_system), ThemeMode.Light to stringResource(R.string.t_light), ThemeMode.Dark to stringResource(R.string.t_dark)), s.theme) { v -> m.set { it.copy(theme = v) } }
    Head(R.string.s_symbols)
    SymbolSet.entries.chunked(3).forEach { row -> Choice(row.map { it to it.list.take(3).joinToString(" ") }, s.symbols) { v -> m.set { it.copy(symbols = v) } } }
    Head(R.string.s_more)
    Group { Tap(R.string.help) { info = R.string.help }; Tap(R.string.about) { info = R.string.about }; Freiversum() }
    info?.let { which ->
        val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
        AlertDialog({ info = null }, { Button({ info = null }, ButtonDefaults.shapes()) { Text(stringResource(R.string.close)) } }, title = { Text(stringResource(if (which == R.string.help) which else R.string.app_name)) }, text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (which == R.string.help) Text(buildHelp(context.getText(R.string.help_text))) else Text(stringResource(R.string.about_text, version ?: ""))
            }
        })
    }
}

private fun buildHelp(t: CharSequence) = AnnotatedString.fromHtml(android.text.Html.toHtml(android.text.SpannedString(t), android.text.Html.TO_HTML_PARAGRAPH_LINES_CONSECUTIVE))

@Composable private fun Head(text: Int) = Text(stringResource(text), Modifier.padding(start = 4.dp, top = 8.dp), style = MaterialTheme.typography.titleMedium)
@Composable private fun Group(content: @Composable ColumnScope.() -> Unit) = Column(Modifier.clip(RoundedCornerShape(24.dp)), Arrangement.spacedBy(3.dp), content = content)

@Composable
private fun Toggle(title: Int, sub: Int?, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) = Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(Modifier.fillMaxWidth().toggleable(value, enabled = enabled, role = Role.Switch, onValueChange = onChange).heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), fontFamily = Fonts.medium, fontSize = 16.sp, lineHeight = 22.sp)
            if (sub != null) Text(stringResource(sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(value, null, enabled = enabled)
    }
}

@Composable
private fun Tap(title: Int, onClick: () -> Unit) = Surface(onClick, Modifier.fillMaxWidth(), shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
    Box(Modifier.heightIn(min = 60.dp).padding(horizontal = 20.dp), Alignment.CenterStart) { Text(stringResource(title), fontFamily = Fonts.medium, fontSize = 16.sp) }
}

/** Link zur Dachmarke. Öffnet den Browser, die App selbst braucht dafür keinen Netzzugriff. */
@Composable
private fun Freiversum() {
    val browser = LocalUriHandler.current; val url = stringResource(R.string.freiversum_url); val s = MaterialTheme.colorScheme
    Surface({ runCatching { browser.openUri(url) } }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(6.dp), color = s.surfaceContainer) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_freiversum), null, Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.freiversum_title), fontFamily = Fonts.medium, fontSize = 16.sp, lineHeight = 22.sp)
                Text(stringResource(R.string.freiversum_text), style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant)
            }
            Icon(Icons.Open, stringResource(R.string.opens_browser), Modifier.size(20.dp), tint = s.onSurfaceVariant)
        }
    }
}

@Composable
fun CreateScreen(m: AppModel) {
    val ui = m.draft ?: return
    var import by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        TopBar(stringResource(R.string.own), null, { m.go(Screen.Home) }) {
            TextButton({ import = true }, ButtonDefaults.shapes()) { Icon(Icons.Import, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.import_)) }
        }
        PlayArea(ui, m.settings.symbols, { i -> m.edit { selectCell(i) } }, { v -> m.edit { selectValue(v) } }, status = { Choice(sizes, ui.type.size) { if (it != ui.type.size) m.create(it) } }) {
            Tool(Icons.Undo, stringResource(R.string.undo), enabled = ui.canUndo) { m.edit { undo() } }
            Tool(Icons.Redo, stringResource(R.string.redo), enabled = ui.canRedo) { m.edit { redo() } }
            Tool(Icons.Reset, stringResource(R.string.reset)) { m.create(ui.type.size) }
            Tool(Icons.Backspace, stringResource(R.string.delete)) { m.edit { deleteSelected() } }
            Tool(Icons.Check, stringResource(R.string.finish), wide = true) { m.finishDraft() }
        }
    }
    if (import) {
        var text by remember { mutableStateOf("") }
        AlertDialog({ import = false }, { Button({ import = false; m.importDraft(text) }, ButtonDefaults.shapes(), enabled = text.isNotBlank()) { Text(stringResource(R.string.import_)) } },
            dismissButton = { TextButton({ import = false }, ButtonDefaults.shapes()) { Text(stringResource(R.string.cancel)) } }, title = { Text(stringResource(R.string.import_t)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { Text(stringResource(R.string.import_q)); OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), maxLines = 4, shape = RoundedCornerShape(16.dp), placeholder = { Text("sudoku://") }) } })
    }
}

@Composable
fun NavBar(m: AppModel) = ShortNavigationBar {
    for ((screen, icon, label) in listOf<Triple<Screen, ImageVector, Int>>(Triple(Screen.Home, Icons.Grid, R.string.play), Triple(Screen.Stats, Icons.Bars, R.string.stats), Triple(Screen.Settings, Icons.Tune, R.string.settings)))
        ShortNavigationBarItem(m.screen == screen, { m.go(screen) }, { Icon(icon, null) }, { Text(stringResource(label), maxLines = 1, softWrap = false, autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(9.sp, 12.sp, .5.sp)) })
}
