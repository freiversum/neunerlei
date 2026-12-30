// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package de.linuxundich.neunerlei.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import de.linuxundich.neunerlei.*
import de.linuxundich.neunerlei.R
import de.linuxundich.neunerlei.core.CellState
import de.linuxundich.neunerlei.core.GameType
import kotlin.math.hypot

/** Lage der Felder in Pixeln: Blöcke mit Abstand, Felder mit schmaler Fuge. */
private class Grid(val type: GameType, width: Float, private val gap: Float, private val line: Float) {
    private val blocksX = type.size / type.sectionWidth; private val blocksY = type.size / type.sectionHeight
    val cellW = (width - (blocksX - 1) * gap - (type.size - blocksX) * line) / type.size
    val cellH = (width - (blocksY - 1) * gap - (type.size - blocksY) * line) / type.size
    fun x(c: Int) = c * cellW + c / type.sectionWidth * gap + (c - c / type.sectionWidth) * line
    fun y(r: Int) = r * cellH + r / type.sectionHeight * gap + (r - r / type.sectionHeight) * line
    fun center(i: Int) = Offset(x(i % type.size) + cellW / 2, y(i / type.size) + cellH / 2)
}

@Composable
fun Board(ui: BoardUi, symbols: SymbolSet, onTap: (Int) -> Unit, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer(cacheSize = 128)
    val tap by rememberUpdatedState(onTap)
    val small = ui.type.size > 9
    val error = MaterialTheme.colorScheme.error
    val conflicts = remember(ui.errors) { ui.errors.flatMapTo(mutableSetOf()) { listOf(it.first, it.second) } }
    Box(modifier) {
        Layout(content = { ui.cells.forEachIndexed { i, cell -> key(ui.type, i) { Cell(i, cell, i in conflicts, ui.type, symbols, measurer) { tap(i) } } } }) { items, constraints ->
            val w = constraints.maxWidth
            val g = Grid(ui.type, w.toFloat(), (if (small) 4.dp else 5.dp).toPx(), (if (small) 1.dp else 2.dp).toPx())
            val placed = items.mapIndexed { i, m ->
                val c = i % ui.type.size; val r = i / ui.type.size
                val x0 = Math.round(g.x(c)); val y0 = Math.round(g.y(r))
                Triple(m.measure(Constraints.fixed(Math.round(g.x(c) + g.cellW) - x0, Math.round(g.y(r) + g.cellH) - y0)), x0, y0)
            }
            layout(w, w) { placed.forEach { (p, x, y) -> p.place(x, y) } }
        }
        Canvas(Modifier.matchParentSize()) {
            if (ui.errors.isEmpty()) return@Canvas
            val g = Grid(ui.type, size.width, (if (small) 4.dp else 5.dp).toPx(), (if (small) 1.dp else 2.dp).toPx())
            val stroke = 2.5.dp.toPx(); val r = minOf(g.cellW, g.cellH) / 2 - stroke / 2
            for ((a, b) in ui.errors) {
                val p = g.center(a); val q = g.center(b); val d = hypot(q.x - p.x, q.y - p.y); val u = (q - p) / d * r
                drawCircle(error, r, p, style = Stroke(stroke)); drawCircle(error, r, q, style = Stroke(stroke))
                if (d > 2 * r) drawLine(error, p + u, q - u, stroke, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun Cell(i: Int, cell: CellUi, conflict: Boolean, type: GameType, symbols: SymbolSet, measurer: TextMeasurer, onTap: () -> Unit) {
    val s = MaterialTheme.colorScheme; val motion = MaterialTheme.motionScheme
    val linked = lerp(s.secondaryContainer, s.primary, .10f)
    val chosen = cell.state == CellState.Selected || cell.state == CellState.SelectedFixed
    // Ein gezeigter Hinweis geht vor den üblichen Hervorhebungen, nur das gewählte Feld bleibt
    val state = if (chosen) cell.state else when (cell.mark) { Mark.None -> cell.state; Mark.Unit -> CellState.Connected; Mark.Evidence -> CellState.Value; Mark.Gone -> CellState.Default }
    val background by animateColorAsState(when (state) {
        CellState.Default -> s.surfaceContainerHigh
        CellState.Connected -> linked
        CellState.Value -> s.tertiaryContainer
        CellState.Selected -> s.primary
        CellState.SelectedFixed -> s.inverseSurface
    }, motion.fastEffectsSpec(), label = "Feld")
    val ink = when (state) {
        CellState.Selected -> s.onPrimary
        CellState.SelectedFixed -> s.inverseOnSurface
        CellState.Value -> s.onTertiaryContainer
        else -> if (cell.fixed) s.onSurface else if (cell.value > 0) s.primary else s.onSurfaceVariant
    }
    val selected = chosen
    val round by animateFloatAsState(if (selected || cell.target) 1f else 0f, motion.fastSpatialSpec(), label = "Form")
    val ring by animateFloatAsState(if (cell.target) 1f else 0f, motion.fastSpatialSpec(), label = "Hinweis")
    val pop = remember { Animatable(1f) }
    var last by remember { mutableIntStateOf(cell.value) }
    LaunchedEffect(cell.value) {
        if (cell.value != last && cell.value > 0) { pop.snapTo(.4f); last = cell.value; pop.animateTo(1f, motion.fastSpatialSpec()) }
        last = cell.value
    }
    val r = i / type.size; val c = i % type.size
    val place = stringResource(R.string.row_col, r + 1, c + 1); val empty = stringResource(R.string.empty); val given = stringResource(R.string.given); val conflictText = stringResource(R.string.conflict)
    val role = if (cell.target) stringResource(R.string.mark_target) else when (cell.mark) { Mark.Evidence -> stringResource(R.string.mark_evidence); Mark.Gone -> stringResource(R.string.mark_gone); else -> null }
    val noted = if (cell.notes != 0) stringResource(R.string.noted, (1..type.size).filter { cell.notes shr (it - 1) and 1 == 1 }.joinToString(" ") { symbols[it] }) else null
    val tap by rememberUpdatedState(onTap)

    Spacer(Modifier.fillMaxSize()
        // Wie im Original: das Feld reagiert schon beim Aufsetzen des Fingers
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume(); tap() } }
        .semantics {
            contentDescription = place + ", " + (if (cell.value > 0) symbols[cell.value] else noted ?: empty) + (if (cell.fixed) ", $given" else "") + (if (conflict) ", $conflictText" else "") + if (role != null) ", $role" else ""
            this.selected = selected
            this.role = Role.Button
            onClick { tap(); true }
        }
        .drawBehind {
            val t = r % type.sectionHeight == 0; val b = r % type.sectionHeight == type.sectionHeight - 1
            val l = c % type.sectionWidth == 0; val e = c % type.sectionWidth == type.sectionWidth - 1
            val outer = (if (type.size > 9) 9.dp else 14.dp).toPx(); val full = size.minDimension * .32f
            fun corner(edge: Boolean) = CornerRadius(((if (edge) outer else 0f).let { it + (full - it) * round }).coerceAtLeast(0f))
            val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner(t && l), corner(t && e), corner(b && e), corner(b && l))) }
            drawPath(shape, background)
            if (cell.mark == Mark.Gone && !chosen) clipPath(shape) {
                var x = -size.height
                while (x < size.width) { drawLine(s.outlineVariant, Offset(x, size.height), Offset(x + size.height, 0f), 1.5.dp.toPx()); x += 6.dp.toPx() }
            }
            if (ring > .01f) {
                val k = 3.dp.toPx(); val grow = (1 - ring.coerceAtMost(1f)) * size.minDimension * .2f
                drawRoundRect(s.tertiary, Offset(k / 2 + grow, k / 2 + grow), Size(size.width - k - 2 * grow, size.height - k - 2 * grow), CornerRadius((full - k / 2).coerceAtLeast(0f)), Stroke(k), alpha = ring.coerceIn(0f, 1f))
            }
            if (cell.value > 0) {
                val text = symbols[cell.value]
                scale(pop.value) { glyph(measurer, text, size.minDimension * .62f * shrink(text), if (cell.fixed) Fonts.heavy else Fonts.body, ink, center) }
            } else if (cell.notes != 0) {
                val cols = if (type.size > 9) 4 else 3; val rows = (type.size + cols - 1) / cols
                val m = size.minDimension * .06f; val w = (size.width - 2 * m) / cols; val h = (size.height - 2 * m) / rows
                // Auf farbigen Feldern hebt sich tertiary kaum ab: dort umgekehrt zeichnen
                val onColour = state == CellState.Value || state == CellState.Selected
                for (v in 1..type.size) if (cell.notes shr (v - 1) and 1 == 1) {
                    val p = Offset(m + ((v - 1) % cols + .5f) * w, m + ((v - 1) / cols + .5f) * h); val hi = cell.highlight shr (v - 1) and 1 == 1; val text = symbols[v]
                    if (hi) { val k = minOf(w, h) * 1.04f; drawRoundRect(if (onColour) ink else s.tertiary, p - Offset(k / 2, k / 2), Size(k, k), CornerRadius(k * .3f)) }
                    glyph(measurer, text, minOf(w, h) * .92f * shrink(text), if (hi) Fonts.heavy else Fonts.medium, if (hi) (if (onColour) background else s.onTertiary) else ink, p)
                }
            }
        })
}

private fun shrink(t: String) = when (t.length) { 1 -> 1f; 2 -> .74f; 3 -> .56f; else -> .46f }

private fun DrawScope.glyph(m: TextMeasurer, text: String, px: Float, font: FontFamily, color: Color, at: Offset) {
    val t = m.measure(text, TextStyle(fontFamily = font, fontSize = px.toSp()), softWrap = false, maxLines = 1)
    drawText(t, color, at - Offset(t.size.width / 2f, t.size.height / 2f))
}
