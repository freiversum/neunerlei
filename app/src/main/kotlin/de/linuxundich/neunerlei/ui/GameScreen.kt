// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package de.linuxundich.neunerlei.ui

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import de.linuxundich.neunerlei.*
import de.linuxundich.neunerlei.R
import de.linuxundich.neunerlei.core.GameDifficulty
import de.linuxundich.neunerlei.core.Reason
import de.linuxundich.neunerlei.core.UnitKind
import kotlinx.coroutines.delay

@Composable
fun GameScreen(m: AppModel) {
    val ui = m.board ?: return; val meta = m.meta ?: return
    val context = LocalContext.current; val view = LocalView.current; val owner = LocalLifecycleOwner.current
    var menu by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf<String?>(null) }
    DisposableEffect(m.settings.keepScreenOn) { view.keepScreenOn = m.settings.keepScreenOn; onDispose { view.keepScreenOn = false } }
    LaunchedEffect(m.notice) { if (m.notice != null) { delay(7000); m.notice = null } }
    LaunchedEffect(owner) { owner.repeatOnLifecycle(Lifecycle.State.RESUMED) { while (true) { delay(1000); m.tick() } } }

    Box {
        // Unter dem Gewinnbildschirm soll der Screenreader das Spielfeld nicht mehr vorlesen
        Column((if (m.win != null) Modifier.clearAndSetSemantics {} else Modifier).fillMaxSize().safeDrawingPadding()) {
            TopBar(
                if (meta.daily != null) stringResource(R.string.daily) else sizeName(ui.type.size), difficultyName(meta.difficulty), { m.go(Screen.Home) },
            ) {
                if (!m.settings.noTimer) Text(clock(m.time), fontFamily = Fonts.clock, fontSize = 24.sp)
                Box {
                    IconButton({ menu = true }, shapes = IconButtonDefaults.shapes()) { Icon(Icons.More, stringResource(R.string.menu)) }
                    DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(20.dp)) {
                        DropdownMenuItem({ Text(stringResource(R.string.fill_notes)) }, { menu = false; m.fillNotes() }, leadingIcon = { Icon(Icons.Magic, null) }, enabled = !ui.solved)
                        DropdownMenuItem({ Text(stringResource(R.string.reset)) }, { menu = false; ask = "reset" }, leadingIcon = { Icon(Icons.Reset, null) }, enabled = !ui.solved)
                        DropdownMenuItem({ Text(stringResource(R.string.share)) }, {
                            menu = false
                            m.shareLink()?.let { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, it), null)) }
                        }, leadingIcon = { Icon(Icons.Share, null) })
                        DropdownMenuItem({ Text(stringResource(R.string.settings)) }, { menu = false; m.go(Screen.Settings) }, leadingIcon = { Icon(Icons.Tune, null) })
                    }
                }
            }
            PlayArea(ui, m.settings.symbols, m::tapCell, m::tapValue, status = { Mode(ui, m.settings.symbols, m.notice) }) {
                Tool(Icons.Undo, stringResource(R.string.undo), enabled = ui.canUndo, onClick = m::undo)
                Tool(Icons.Redo, stringResource(R.string.redo), enabled = ui.canRedo, onClick = m::redo)
                Tool(Icons.Hint, stringResource(R.string.hint)) { if (m.requestHint()) ask = "hint" }
                Tool(Icons.Backspace, stringResource(R.string.delete), onClick = m::delete)
                Tool(Icons.Note, stringResource(R.string.notes), wide = true, checked = ui.noteMode, onClick = m::toggleNotes)
            }
        }
        WinScreen(m)
    }
    when (ask) {
        "hint" -> Ask(R.string.hint_t, R.string.hint_q, R.string.use, { ask = null }) { m.hint() }
        "reset" -> Ask(R.string.reset_t, R.string.reset_q, R.string.reset, { ask = null }) { m.reset() }
    }
}

@Composable
fun TopBar(title: String, sub: String?, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        IconButton(onBack, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Back, stringResource(R.string.back)) }
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 24.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        actions()
    }
}

/** Spielfeld, Statuszeile und Eingabe (Anordnung B). Im Querformat und auf Tablets nebeneinander. */
@Composable
fun PlayArea(ui: BoardUi, symbols: SymbolSet, onCell: (Int) -> Unit, onValue: (Int) -> Unit, status: @Composable () -> Unit, tools: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp)) {
        if (maxWidth > maxHeight * .8f) {
            val board = minOf(maxHeight, maxWidth * .56f)
            Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                Board(ui, symbols, onCell, Modifier.size(board))
                Column(Modifier.widthIn(max = 440.dp).weight(1f, fill = false).height(board), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
                    status()
                    Controls(ui, symbols, onValue, Modifier.weight(1f, fill = false), tools)
                }
            }
        } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Board(ui, symbols, onCell, Modifier.fillMaxWidth())
            status()
            Box(Modifier.weight(1f), Alignment.BottomCenter) { Controls(ui, symbols, onValue, Modifier, tools) }
        }
    }
}

/** Zahlenblock links, Werkzeuge rechts. Die Werkzeuge ordnen sich nach der Zahl der Zahlenreihen. */
@Composable
private fun Controls(ui: BoardUi, symbols: SymbolSet, onValue: (Int) -> Unit, modifier: Modifier, tools: @Composable () -> Unit) {
    val n = ui.type.size
    val columns = if (n == 16) 4 else 3; val rows = n / columns
    val gap = 8.dp
    BoxWithConstraints(modifier) {
        val keyHeight = minOf((maxHeight - gap * (rows - 1)) / rows, if (rows <= 3) 92.dp else 76.dp)
        Row(Modifier.fillMaxWidth().height(keyHeight * rows + gap * (rows - 1)), Arrangement.spacedBy(gap)) {
            Column(Modifier.weight(if (n == 6) 1.1f else 1.5f), Arrangement.spacedBy(gap)) {
                for (r in 0 until rows) Row(Modifier.weight(1f), Arrangement.spacedBy(gap)) {
                    for (c in 0 until columns) { val v = r * columns + c + 1; Key(symbols[v], v == ui.selectedValue, v in ui.complete, ui.noteMode, ui.remaining?.get(v - 1), Modifier.weight(1f).fillMaxHeight()) { onValue(v) } }
                }
            }
            ToolGrid(if (n == 6) 3 else 2, rows, gap, Modifier.weight(1f), tools)
        }
    }
}

/** Fünf Werkzeuge im Raster; das letzte füllt den Rest. */
@Composable
private fun ToolGrid(columns: Int, rows: Int, gap: Dp, modifier: Modifier, tools: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(tools, modifier.fillMaxHeight()) { items, cs ->
        val g = gap.roundToPx(); val w = (cs.maxWidth - g * (columns - 1)) / columns; val h = (cs.maxHeight - g * (rows - 1)) / rows
        val placed = items.mapIndexed { i, item ->
            val c = i % columns; val r = i / columns; val x = c * (w + g); val y = r * (h + g)
            val last = i == items.size - 1
            Triple(item.measure(androidx.compose.ui.unit.Constraints.fixed(if (last) cs.maxWidth - x else w, if (last) cs.maxHeight - y else h)), x, y)
        }
        layout(cs.maxWidth, cs.maxHeight) { placed.forEach { (p, x, y) -> p.place(x, y) } }
    }
}

@Composable
private fun Key(text: String, locked: Boolean, complete: Boolean, notes: Boolean, remaining: Int?, modifier: Modifier, onClick: () -> Unit) {
    val s = MaterialTheme.colorScheme; val motion = MaterialTheme.motionScheme
    val source = remember { MutableInteractionSource() }; val pressed by source.collectIsPressedAsState()
    val corner by animateDpAsState(if (pressed) 10.dp else 20.dp, motion.fastSpatialSpec(), label = "Ecke")
    val base = if (complete) s.tertiaryContainer else s.secondaryContainer
    val background by animateColorAsState(if (locked) base.copy(alpha = 0f) else base, motion.fastEffectsSpec(), label = "Taste")
    val ink by animateColorAsState(if (locked) s.onPrimary else if (complete) s.onTertiaryContainer else s.onSecondaryContainer, motion.fastEffectsSpec(), label = "Schrift")
    val shape by animateFloatAsState(if (locked) 1f else 0f, motion.defaultSpatialSpec(), label = "Wellenform")
    val scale by animateFloatAsState(if (notes) .58f else 1f, motion.fastSpatialSpec(), label = "Notizgröße")
    val done = stringResource(R.string.complete)
    val left = if (remaining != null && !complete) ", " + stringResource(R.string.remaining, remaining) else ""
    BoxWithConstraints(
        modifier.clip(RoundedCornerShape(corner.coerceAtLeast(0.dp))).background(background).clickable(source, ripple(), onClick = onClick)
            .semantics { role = Role.Button; selected = locked; contentDescription = text + (if (complete) ", $done" else "") + left },
        Alignment.Center,
    ) {
        // Fest gewählte Zahl: die Taste wird zur Wellenform
        if (shape > .01f) Box(Modifier.size(minOf(maxWidth, maxHeight)).graphicsLayer { scaleX = .5f + .5f * shape; scaleY = scaleX; rotationZ = -60f * (1 - shape); alpha = shape.coerceIn(0f, 1f) }
            .clip(MaterialShapes.Cookie9Sided.toShape()).background(s.primary))
        Text(text, Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.clearAndSetSemantics {}, color = ink, fontFamily = Fonts.strong, maxLines = 1, softWrap = false,
            fontSize = (minOf(maxWidth, maxHeight) * when (text.length) { 1 -> .44f; 2 -> .36f; 3 -> .28f; else -> .24f }).value.coerceAtMost(32f).nonScaled())
        // Restzahl in der Ecke; auf der Wellenform unter der Zahl, weil die Ecke dort fehlt
        if (left.isNotEmpty()) {
            val small = minOf(maxWidth, maxHeight) < 68.dp
            Text("$remaining", (if (locked) Modifier.align(Alignment.Center).offset(y = minOf(maxWidth, maxHeight) * .31f) else Modifier.align(Alignment.TopEnd).padding(top = if (small) 4.dp else 7.dp, end = if (small) 8.dp else 10.dp)).clearAndSetSemantics {},
                color = ink.copy(alpha = ink.alpha * .85f), fontFamily = Fonts.medium, fontSize = (if (small || locked) 12f else 14f).nonScaled(), lineHeight = 16f.nonScaled(), maxLines = 1)
        }
        if (complete && !locked) Icon(Icons.Check, null, Modifier.align(Alignment.TopEnd).padding(8.dp).size(14.dp), tint = ink)
    }
}

/** dp-Wert als Schriftgröße, unabhängig von der Schriftvergrößerung (Tasten sind schon groß). */
@Composable internal fun Float.nonScaled() = with(androidx.compose.ui.platform.LocalDensity.current) { dp.toSp() }

@Composable
fun Tool(icon: ImageVector, label: String, enabled: Boolean = true, wide: Boolean = false, checked: Boolean? = null, onClick: () -> Unit) {
    val s = MaterialTheme.colorScheme; val motion = MaterialTheme.motionScheme
    val source = remember { MutableInteractionSource() }; val pressed by source.collectIsPressedAsState()
    val on = checked == true
    val corner by animateDpAsState(if (pressed) 10.dp else if (on) 32.dp else 20.dp, motion.fastSpatialSpec(), label = "Ecke")
    val background by animateColorAsState(if (on) s.primary else if (wide) s.surfaceContainerHighest else s.surfaceContainerHigh, motion.fastEffectsSpec(), label = "Werkzeug")
    val turn by animateFloatAsState(if (on) -45f else 0f, motion.fastSpatialSpec(), label = "Stift")
    val m = Modifier.fillMaxSize().clip(RoundedCornerShape(corner.coerceAtLeast(0.dp))).background(background)
    Row(
        (if (checked != null) m.toggleable(on, source, ripple(), role = Role.Switch) { onClick() } else m.clickable(source, ripple(), enabled, role = Role.Button, onClick = onClick))
            .padding(horizontal = 8.dp).semantics { contentDescription = label },
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        val ink = if (on) s.onPrimary else if (enabled) s.onSurface else s.onSurface.copy(alpha = .35f)
        Icon(icon, null, Modifier.rotate(turn), tint = ink)
        if (wide) Text(label, Modifier.clearAndSetSemantics {}, color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Zeigt, was die nächste Eingabe bewirkt. */
@Composable
private fun Mode(ui: BoardUi, symbols: SymbolSet, notice: Notice?) {
    val s = MaterialTheme.colorScheme; val n = ui.noteMode
    // Mit gewähltem freien Feld zählt wieder die Eingabe; die Markierung auf dem Brett bleibt
    val tip = ui.tip?.takeIf { !ui.validCell && !ui.solved }
    if (tip != null || notice != null) return Status(
        s.tertiary, true,
        if (notice != null) notice.count?.let { pluralStringResource(notice.text, it, it) } ?: stringResource(notice.text) else tipText(tip!!, symbols), s.onSurface,
    ) {
        if (notice == null && tip!!.count > 1) Text("${tip.number}/${tip.count}", Modifier.padding(horizontal = 6.dp), color = s.onTertiary, fontFamily = Fonts.heavy, fontSize = 15f.nonScaled(), maxLines = 1)
        else Icon(if (notice?.count != null || notice?.text == R.string.notes_none) Icons.Note else Icons.Hint, null, Modifier.size(20.dp), tint = s.onTertiary)
    }
    val digit: String?; val text: Int; val color: Color; val ink: Color; val round: Boolean
    when {
        ui.solved -> { digit = null; text = R.string.m_solved; color = s.primary; ink = s.onPrimary; round = true }
        // Zeigt auch ohne Konfliktkreise, warum das volle Brett nicht zählt
        ui.fullButWrong -> { digit = null; text = R.string.full_wrong; color = s.errorContainer; ink = s.onErrorContainer; round = false }
        ui.selectedValue != 0 -> { digit = symbols[ui.selectedValue]; text = if (n) R.string.m_digit_n else R.string.m_digit; color = s.primary; ink = s.onPrimary; round = true }
        ui.validCell -> { digit = null; text = if (n) R.string.m_cell_n else R.string.m_cell; color = s.primary; ink = s.onPrimary; round = false }
        ui.selectedCell >= 0 -> { digit = symbols[ui.cells[ui.selectedCell].value]; text = R.string.m_fixed; color = s.inverseSurface; ink = s.inverseOnSurface; round = false }
        else -> { digit = null; text = if (n) R.string.m_idle_n else R.string.m_idle; color = s.surfaceContainerHighest; ink = s.onSurface; round = false }
    }
    Status(color, round, stringResource(text), s.onSurfaceVariant) {
        if (digit != null) Text(digit, Modifier.padding(horizontal = 8.dp), color = ink, fontFamily = Fonts.heavy, fontSize = 18.sp, maxLines = 1)
        else Icon(if (ui.solved) Icons.Check else if (n) Icons.Note else Icons.Touch, null, Modifier.size(20.dp), tint = ink)
    }
}

@Composable
private fun tipText(t: TipUi, symbols: SymbolSet): String {
    val a = symbols[t.step.digits[0]]; val b = t.step.digits.getOrNull(1)?.let { symbols[it] } ?: ""
    fun by(block: Int, row: Int, column: Int) = when (t.step.unit?.kind) { UnitKind.Row -> row; UnitKind.Column -> column; else -> block }
    return stringResource(when {
        t.whereOnly && t.step.unit == null -> R.string.tip_where
        t.whereOnly -> by(R.string.tip_where_block, R.string.tip_where_row, R.string.tip_where_column)
        else -> when (t.step.reason) {
            Reason.LastFree -> by(R.string.tip_last_block, R.string.tip_last_row, R.string.tip_last_column)
            Reason.OnlyPlace -> by(R.string.tip_place_block, R.string.tip_place_row, R.string.tip_place_column)
            Reason.OnlyDigit -> R.string.tip_digit
            Reason.Locked -> R.string.tip_locked
            Reason.Pair -> R.string.tip_pair
            Reason.HiddenPair -> R.string.tip_hidden_pair
        }
    }, a, b)
}

/** Statuszeile mit fester Höhe, damit das Brett nie springt; lange Texte werden kleiner statt abgeschnitten. */
@Composable
private fun Status(color: Color, round: Boolean, text: String, textColor: Color, badge: @Composable () -> Unit) {
    val corner by animateDpAsState(if (round) 18.dp else 12.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "Ecke")
    val background by animateColorAsState(color, MaterialTheme.motionScheme.fastEffectsSpec(), label = "Modus")
    Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.height(36.dp).widthIn(min = 36.dp).clip(RoundedCornerShape(corner.coerceAtLeast(0.dp))).background(background), Alignment.Center) { badge() }
        Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = textColor, fontFamily = Fonts.medium, letterSpacing = 0.sp, lineHeight = 1.3.em, maxLines = 2,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 15.sp))
    }
}

@Composable
private fun WinScreen(m: AppModel) {
    val s = MaterialTheme.colorScheme; val motion = MaterialTheme.motionScheme
    var last by remember { mutableStateOf<Win?>(null) }
    m.win?.let { last = it }
    AnimatedVisibility(m.win != null, enter = fadeIn(tween(350, 350)) + scaleIn(tween(350, 350), .92f), exit = fadeOut(motion.fastEffectsSpec())) {
        val w = last ?: return@AnimatedVisibility
        val grow = remember { Animatable(0f) }
        LaunchedEffect(Unit) { delay(450); grow.animateTo(1f, motion.slowSpatialSpec()) }
        Surface(Modifier.fillMaxSize(), color = s.primary, contentColor = s.onPrimary) {
            // Im Querformat stehen Zeit und Knöpfe nebeneinander
            BoxWithConstraints(Modifier.safeDrawingPadding().padding(24.dp)) {
                val wide = maxWidth > maxHeight
                val title = @Composable {
                    BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.Center) {
                        Text(stringResource(if (w.best) R.string.best_new else R.string.win), fontFamily = Fonts.display, fontSize = (maxWidth.value / 9.2f).coerceAtMost(56f).nonScaled(), maxLines = 1, softWrap = false)
                    }
                }
                val badge = @Composable { modifier: Modifier ->
                    BoxWithConstraints(modifier, Alignment.Center) {
                        Column(Modifier.size(minOf(maxWidth, maxHeight, 312.dp)).graphicsLayer { scaleX = .4f + .6f * grow.value; scaleY = scaleX; rotationZ = -90f * (1 - grow.value) }
                            .clip(MaterialShapes.Cookie9Sided.toShape()).background(s.primaryContainer), Arrangement.Center, Alignment.CenterHorizontally) {
                            CompositionLocalProvider(LocalContentColor provides s.onPrimaryContainer) {
                                if (w.time != null) { Text(w.result?.takeIf { it.record }?.let { sizeName(it.size) + ", " + difficultyName(GameDifficulty.valueOf(it.difficulty)) } ?: stringResource(R.string.time), fontFamily = Fonts.medium, fontSize = 17.sp); Text(clock(w.time), fontFamily = Fonts.big, fontSize = if (w.time >= 3600) 56.sp else 72.sp, lineHeight = 76.sp) }
                                Text(if (w.hints > 0) pluralStringResource(R.plurals.n_hints, w.hints, w.hints) else stringResource(R.string.no_hints), fontFamily = Fonts.medium, fontSize = 17.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                val rest = @Composable {
                    val lines = winLines(w)
                    if (lines.isNotEmpty()) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        for (line in lines) Text(line, fontFamily = Fonts.medium, fontSize = 18.sp, lineHeight = 26.sp, textAlign = TextAlign.Center)
                    }
                    Button({ m.win = null; m.go(Screen.Home) }, ButtonDefaults.shapes(), Modifier.fillMaxWidth().height(72.dp), colors = ButtonDefaults.buttonColors(s.primaryContainer, s.onPrimaryContainer)) { Text(stringResource(R.string.new_game), fontSize = 20.sp, fontFamily = Fonts.strong) }
                    TextButton({ m.win = null }, ButtonDefaults.shapes(), Modifier.fillMaxWidth().heightIn(min = 48.dp), colors = ButtonDefaults.textButtonColors(contentColor = s.onPrimary)) { Text(stringResource(R.string.show_board)) }
                }
                if (wide) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(32.dp), Alignment.CenterVertically) {
                    badge(Modifier.weight(.8f).fillMaxHeight())
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) { title(); rest() }
                } else Column(Modifier.fillMaxSize().padding(top = 24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) { title(); badge(Modifier.weight(1f).fillMaxWidth()); rest() }
            }
        }
    }
}

/** Vergleich mit der Bestzeit und Tage in Folge. */
@Composable
private fun winLines(w: Win): List<String> {
    val r = w.result ?: return emptyList(); val old = r.previous
    return listOfNotNull(
        when {
            !r.clean -> null
            old == null -> stringResource(R.string.first_time)
            r.record -> stringResource(R.string.faster, span(old - r.time))
            r.time == old -> stringResource(R.string.equal_best)
            w.rank != null -> stringResource(R.string.rank_behind, w.rank, span(r.time - old))
            else -> stringResource(R.string.behind, span(r.time - old))
        },
        if (w.days > 1) stringResource(R.string.days_row, w.days) else null,
    )
}

@Composable
fun Ask(title: Int, text: Int, ok: Int, close: () -> Unit, action: () -> Unit) = AlertDialog(
    close, { Button({ close(); action() }, ButtonDefaults.shapes()) { Text(stringResource(ok)) } },
    dismissButton = { TextButton(close, ButtonDefaults.shapes()) { Text(stringResource(R.string.cancel)) } },
    title = { Text(stringResource(title)) }, text = { Text(stringResource(text)) },
)

fun sizeName(n: Int) = "$n × $n"
fun clock(t: Int) = (if (t >= 3600) "${t / 3600}:" else "") + "%02d:%02d".format(t / 60 % 60, t % 60)
@Composable fun difficultyName(d: GameDifficulty) = stringResource(when (d) {
    GameDifficulty.Easy -> R.string.easy; GameDifficulty.Moderate -> R.string.moderate; GameDifficulty.Hard -> R.string.hard
    GameDifficulty.Challenge -> R.string.challenge; GameDifficulty.Unspecified -> R.string.unrated
})
