// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package de.linuxundich.neunerlei.core

enum class UnitKind { Block, Row, Column }
class BoardUnit(val kind: UnitKind, val cells: IntArray)

/** [LastFree], [OnlyPlace] und [OnlyDigit] führen zu einer Zahl, die übrigen schließen nur Kandidaten aus. */
enum class Reason { LastFree, OnlyPlace, OnlyDigit, Locked, Pair, HiddenPair }

/**
 * Ein Denkschritt. [target] ist das lösbare Feld (-1 bei Ausschlüssen), [evidence] sind die Felder, aus denen der Schluss folgt,
 * [removed] die entfallenden Kandidaten je Feld als Bitmaske.
 */
class Step(val reason: Reason, val digits: List<Int>, val unit: BoardUnit?, val evidence: List<Int>, val target: Int = -1, val removed: Map<Int, Int> = emptyMap())

/** Sucht den nächsten Schritt mit den einfachsten Mitteln, allein aus den Zahlen auf dem Brett. Eigene Notizen zählen nicht. */
class Hints(private val type: GameType) {
    private val n = type.size
    private val units: List<BoardUnit> = buildList {
        val h = type.sectionHeight; val w = type.sectionWidth
        for (r in 0 until n step h) for (c in 0 until n step w) add(BoardUnit(UnitKind.Block, IntArray(n) { (r + it / w) * n + c + it % w }))
        for (k in 0 until n) { add(BoardUnit(UnitKind.Row, IntArray(n) { k * n + it })); add(BoardUnit(UnitKind.Column, IntArray(n) { it * n + k })) }
    }
    private val peers = Array(type.cells) { i -> units.filter { i in it.cells }.flatMap { it.cells.asList() }.filter { it != i }.distinct().toIntArray() }

    fun candidates(values: IntArray) = IntArray(values.size) { i ->
        if (values[i] > 0) 0 else peers[i].fold((1 shl n) - 1) { m, j -> if (values[j] > 0) m and bit(values[j]).inv() else m }
    }

    /** Weg zur nächsten sicheren Zahl: nötige Ausschlüsse, dann das Feld. null, wenn diese Mittel nicht reichen. */
    fun next(values: IntArray): List<Step>? {
        val c = candidates(values); val chain = mutableListOf<Step>()
        var goal = single(values, c)
        while (goal == null) {
            val s = elimination(c) ?: return null
            chain += s; s.applyTo(c); goal = single(values, c)
        }
        var q = 0
        while (q < chain.size) { // Überflüssige Ausschlüsse weglassen
            val rest = chain.filterIndexed { k, _ -> k != q }; val cc = candidates(values)
            val valid = rest.all { s -> s.holds(cc).also { if (it) s.applyTo(cc) } }
            val g = if (valid) single(values, cc) else null
            if (g != null) { chain.removeAt(q); goal = g } else q++
        }
        return chain + goal!!
    }

    private fun bit(v: Int) = 1 shl (v - 1)
    private fun digits(mask: Int) = (1..n).filter { mask and bit(it) != 0 }
    private fun Step.applyTo(c: IntArray) { for ((i, m) in removed) c[i] = c[i] and m.inv() }

    private fun single(values: IntArray, c: IntArray): Step? {
        for (u in units) for (v in 1..n) {
            val place = u.cells.singleOrNull { c[it] and bit(v) != 0 } ?: continue
            if (u.cells.any { values[it] == v }) continue
            val empty = u.cells.filter { values[it] == 0 && it != place }
            val why = empty.flatMap { i -> peers[i].filter { values[it] == v } }.distinct()
            return Step(if (empty.isEmpty()) Reason.LastFree else Reason.OnlyPlace, listOf(v), u, why, place)
        }
        val i = c.indices.firstOrNull { c[it].countOneBits() == 1 } ?: return null
        return Step(Reason.OnlyDigit, digits(c[i]), null, peers[i].filter { values[it] > 0 }.distinctBy { values[it] }, i)
    }

    private fun gone(cells: List<Int>, c: IntArray, mask: Int) = cells.filter { c[it] and mask != 0 }.associateWith { c[it] and mask }

    private fun elimination(c: IntArray): Step? {
        // Eine Zahl liegt in der Schnittmenge von Block und Reihe
        for (u in units) for (v in 1..n) {
            val f = u.cells.filter { c[it] and bit(v) != 0 }
            if (f.size < 2) continue
            for (w in units) if ((u.kind == UnitKind.Block) != (w.kind == UnitKind.Block) && f.all { it in w.cells }) {
                val x = gone(w.cells.filter { it !in u.cells }, c, bit(v))
                if (x.isNotEmpty()) return Step(Reason.Locked, listOf(v), u, f, removed = x)
            }
        }
        for (u in units) {
            val empty = u.cells.filter { c[it] != 0 }
            for (a in empty.indices) for (b in a + 1 until empty.size) {
                val i = empty[a]; val j = empty[b]
                if (c[i] == c[j] && c[i].countOneBits() == 2) {
                    val x = gone(empty.filter { it != i && it != j }, c, c[i])
                    if (x.isNotEmpty()) return Step(Reason.Pair, digits(c[i]), u, listOf(i, j), removed = x)
                }
                val only = digits(c[i] and c[j]).filter { v -> empty.count { c[it] and bit(v) != 0 } == 2 }
                if (only.size == 2) {
                    val x = gone(listOf(i, j), c, (bit(only[0]) or bit(only[1])).inv())
                    if (x.isNotEmpty()) return Step(Reason.HiddenPair, only, u, listOf(i, j), removed = x)
                }
            }
        }
        return null
    }

    /** Gilt der Schluss auch noch, wenn vorher andere Ausschlüsse fehlen? */
    private fun Step.holds(c: IntArray): Boolean {
        val pair = digits.fold(0) { m, v -> m or bit(v) }
        return if (reason == Reason.Pair) evidence.all { c[it] != 0 && c[it] and pair.inv() == 0 }
        else unit!!.cells.all { c[it] and pair == 0 || it in evidence }
    }
}
