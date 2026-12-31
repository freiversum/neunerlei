// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package de.linuxundich.neunerlei.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.linuxundich.neunerlei.*
import de.linuxundich.neunerlei.R
import de.linuxundich.neunerlei.core.GameDifficulty
import de.linuxundich.neunerlei.core.Records
import de.linuxundich.neunerlei.core.Solved
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Abstand zweier Zeiten, ohne führende Null. */
fun span(t: Int) = if (t >= 3600) clock(t) else "%d:%02d".format(t / 60, t % 60)
private fun hours(t: Int) = if (t >= 3600) "%d:%02d h".format(t / 3600, t / 60 % 60) else "${t / 60} min"

/** Tag und Monat, das Jahr nur, wenn es nicht das laufende ist. */
@Composable
private fun day(iso: String): String {
    val locale = LocalConfiguration.current.locales[0]; val d = LocalDate.parse(iso)
    return d.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, if (d.year == LocalDate.now().year) "dMMMM" else "dMMMMy"), locale))
}

/** Große Zahl. Wächst nicht mit der Systemschrift, sie ist schon groß; so bleiben die Kacheln gleich hoch. */
@Composable
private fun Big(text: String, dp: Int) {
    val size = dp.toFloat().nonScaled()
    Text(text, fontFamily = Fonts.big, maxLines = 1, softWrap = false, lineHeight = size * 1.15f, autoSize = TextAutoSize.StepBased(minOf(12, dp).toFloat().nonScaled(), size, 1f.nonScaled()))
}

@Composable
private fun Small(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) = Text(text, style = MaterialTheme.typography.bodyMedium, color = color)

/** Rekordkarte in der Primärfarbe mit Pokal. */
@Composable
private fun RecordCard(title: String, time: Int, lines: List<String>, onClick: (() -> Unit)?) {
    val s = MaterialTheme.colorScheme; val shape = RoundedCornerShape(32.dp)
    val content = @Composable {
        Row(Modifier.padding(24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Big(clock(time), if (time >= 3600) 48 else 60)
                for (l in lines) Text(l, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.sp))
            }
            Box(Modifier.size(104.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(s.primaryContainer), Alignment.Center) { Icon(Icons.Trophy, null, Modifier.size(48.dp), tint = s.onPrimaryContainer) }
        }
    }
    if (onClick != null) Surface(onClick, Modifier.fillMaxWidth(), shape = shape, color = s.primary, contentColor = s.onPrimary, content = content)
    else Surface(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, shape = shape, color = s.primary, contentColor = s.onPrimary, content = content)
}

@Composable
private fun Entry(title: String, sub: String, value: String, size: TextUnit) = Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.heightIn(min = 68.dp).padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontFamily = Fonts.medium, fontSize = 16.sp, lineHeight = 22.sp); Small(sub) }
        Text(value, fontFamily = if (size > 24.sp) Fonts.big else Fonts.clock, fontSize = size, lineHeight = size * 1.2f)
    }
}

/** Drei Kennzahlen nebeneinander. */
@Composable
private fun Totals(items: List<Pair<String, String>>) = Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), Arrangement.spacedBy(12.dp)) {
        for ((value, label) in items) Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) { Big(value, 26); Small(label) }
    }
}

@Composable
fun StatsScreen(m: AppModel) = Page(stringResource(R.string.stats)) {
    val s = MaterialTheme.colorScheme; val d = m.data; val size = m.statsSize
    var ask by remember { mutableStateOf(false) }; var all by remember { mutableStateOf(false) }
    val latest = Records.latest(d.log)
    if (latest != null) {
        val level = GameDifficulty.valueOf(latest.difficulty)
        RecordCard(stringResource(R.string.latest_record), latest.time, listOf(sizeName(latest.size) + ", " + difficultyName(level),
            latest.previous?.let { stringResource(R.string.faster, span(it - latest.time)) } ?: stringResource(R.string.first_time))) { m.openLevel(latest.size, level) }
    }
    Head(R.string.best_times)
    Choice(sizes, size) { m.statsSize = it }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in GameDifficulty.playable.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (level in row) {
                val t = m.stat(size, level); val new = latest != null && latest.size == size && latest.difficulty == level.name
                val date = t.best?.let { b -> Records.ranking(Records.clean(d.log, size, level.name), b).firstOrNull()?.date }
                Surface({ m.openLevel(size, level) }, Modifier.weight(1f), enabled = t.games > 0, shape = RoundedCornerShape(24.dp),
                    color = if (new) s.primaryContainer else s.surfaceContainer, contentColor = if (new) s.onPrimaryContainer else s.onSurface) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Text(difficultyName(level), style = MaterialTheme.typography.titleMedium)
                        Big(t.best?.let(::clock) ?: "–", 38)
                        Small(if (t.games == 0) stringResource(R.string.no_game) else date?.let { day(it) } ?: pluralStringResource(R.plurals.n_games, t.games, t.games), if (new) s.onPrimaryContainer else s.onSurfaceVariant)
                    }
                }
            }
        }
    }
    Head(R.string.streaks)
    val days = Records.dayStreak(m.playedDays(), LocalDate.now()); val clean = Records.cleanStreak(d.log); val busiest = Records.busiest(d.log)
    val later = stringResource(R.string.starts_next)
    Group {
        Entry(stringResource(R.string.day_streak), if (days.best == 0) later else pluralStringResource(R.plurals.now_days, days.current, days.current), if (days.best == 0) "–" else "${days.best}", 30.sp)
        Entry(stringResource(R.string.clean_streak), if (d.log.isEmpty()) later else pluralStringResource(R.plurals.now_games, clean.current, clean.current), if (d.log.isEmpty()) "–" else "${clean.best}", 30.sp)
        Entry(stringResource(R.string.busiest), busiest?.let { day(it.first) } ?: later, busiest?.second?.toString() ?: "–", 30.sp)
    }
    Head(R.string.overall)
    val stats = d.stats.values
    Totals(listOf("${stats.sumOf { it.games }}" to stringResource(R.string.solved_n), hours(stats.sumOf { it.totalTime }) to stringResource(R.string.play_time), "${stats.sumOf { it.gamesNoHints }}" to stringResource(R.string.without_hint)))
    if (d.dailies.isNotEmpty()) {
        Head(R.string.daily)
        Group {
            for (r in d.dailies.asReversed().take(if (all) Int.MAX_VALUE else 3)) Entry(day(r.date), if (r.hints > 0) pluralStringResource(R.plurals.n_hints, r.hints, r.hints) else stringResource(R.string.no_hints), r.time?.let(::clock) ?: "–", 20.sp)
        }
        if (!all && d.dailies.size > 3) TextButton({ all = true }, ButtonDefaults.shapes(), Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) { Text(stringResource(R.string.show_all, d.dailies.size)) }
    }
    FilledTonalButton({ ask = true }, ButtonDefaults.shapes(), Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp), enabled = d.stats.isNotEmpty()) { Text(stringResource(R.string.reset_stats)) }
    if (ask) Ask(R.string.reset_stats_t, R.string.reset_stats_q, R.string.reset, { ask = false }, m::resetStats)
}

/** Rekorde und Verlauf einer Größe und Stufe. */
@Composable
fun LevelScreen(m: AppModel) = Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    val level = m.statsLevel; val size = m.statsSize; val s = MaterialTheme.colorScheme
    val t = m.stat(size, level); val clean = Records.clean(m.data.log, size, level.name); val ranking = Records.ranking(clean, t.best)
    TopBar(difficultyName(level), sizeName(size), { m.go(Screen.Stats) }) {}
    Column(Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp), Arrangement.spacedBy(16.dp)) {
        val best = ranking.firstOrNull()
        if (best == null) Text(stringResource(R.string.only_clean), Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyLarge, color = s.onSurfaceVariant)
        else {
            RecordCard(stringResource(R.string.best), best.time, listOfNotNull(best.date?.let { day(it) }), null)
            Head(R.string.top_times)
            Group {
                ranking.take(5).forEachIndexed { i, r ->
                    Surface(shape = RoundedCornerShape(6.dp), color = s.surfaceContainer) {
                        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.heightIn(min = 60.dp).padding(start = 16.dp, end = 20.dp, top = 10.dp, bottom = 10.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).then(if (i == 0) Modifier.clip(MaterialShapes.Cookie9Sided.toShape()).background(s.primary) else Modifier), Alignment.Center) {
                                Text("${i + 1}", color = if (i == 0) s.onPrimary else s.onSurfaceVariant, fontFamily = Fonts.heavy, maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(9.sp, 16.sp, .5.sp))
                            }
                            Box(Modifier.weight(1f)) { Small(r.date?.let { day(it) } ?: stringResource(R.string.no_date)) }
                            Text(clock(r.time), fontFamily = Fonts.clock, fontSize = 22.sp)
                        }
                    }
                }
            }
            if (m.unlisted(size, level) > 0) Box(Modifier.padding(horizontal = 4.dp)) { Small(stringResource(R.string.older_games)) }
        }
        if (clean.size > 1) { Head(R.string.history); History(clean.takeLast(20), t.timeNoHints / t.gamesNoHints) }
        Totals(listOf("${t.games}" to stringResource(R.string.solved_n), "${t.hints}" to stringResource(if (t.hints == 1) R.string.hint_one else R.string.hints), hours(t.totalTime) to stringResource(R.string.play_time)))
    }
}

/** Balken der letzten Spiele; Antippen zeigt Tag und Zeit. */
@Composable
private fun History(games: List<Solved>, average: Int) {
    val s = MaterialTheme.colorScheme; var chosen by remember(games) { mutableStateOf<Int?>(null) }
    val top = games.maxOf { it.time }.coerceAtLeast(1); val best = games.minOf { it.time }
    Surface(shape = RoundedCornerShape(24.dp), color = s.surfaceContainer) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
                val g = chosen?.let(games::get)
                Box(Modifier.weight(1f)) { Small(g?.let { day(it.date) } ?: stringResource(R.string.last_games, games.size)) }
                Small(g?.let { clock(it.time) } ?: stringResource(R.string.average, clock(average)))
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth().height(120.dp), Arrangement.spacedBy(2.dp), Alignment.Bottom) {
                games.forEachIndexed { i, g ->
                    val label = day(g.date) + ", " + clock(g.time)
                    Box(Modifier.weight(1f).fillMaxHeight().clickable(null, null) { chosen = if (chosen == i) null else i }.semantics { contentDescription = label }, Alignment.BottomCenter) {
                        Box(Modifier.widthIn(max = 14.dp).fillMaxWidth().fillMaxHeight(g.time / top.toFloat()).clip(RoundedCornerShape(4.dp, 4.dp)).background(if (i == chosen) s.tertiary else if (g.time == best) s.primary else s.onSurfaceVariant.copy(alpha = .38f)))
                    }
                }
            }
            HorizontalDivider(color = s.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).clearAndSetSemantics {}, Arrangement.SpaceBetween) { Small(stringResource(R.string.older)); Small(stringResource(R.string.newer)) }
        }
    }
}
