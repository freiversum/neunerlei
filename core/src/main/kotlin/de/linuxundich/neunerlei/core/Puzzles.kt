// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-FileCopyrightText: 2016-2021 Christopher Beckmann, Timm Lippert (Privacy Friendly Sudoku)
// SPDX-License-Identifier: GPL-3.0-or-later

package de.linuxundich.neunerlei.core

import de.linuxundich.neunerlei.qqwing.QQWing
import de.linuxundich.neunerlei.qqwing.Symmetry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Random

class Puzzle(val type: GameType, val difficulty: GameDifficulty, val level: IntArray, val solution: IntArray)

/** Rätsel erzeugen, lösen und einstufen. QQWing hält seine Maße in statischen Feldern, daher läuft alles hinter einem Schloss. */
object Puzzles {
    private val lock = Any()

    /** Sucht ein Rätsel der gewünschten Stufe. [cancelled] erlaubt den Abbruch zwischen zwei Versuchen. */
    fun generate(type: GameType, difficulty: GameDifficulty, cancelled: () -> Boolean = { false }): Puzzle? {
        val large = type.size > 9
        while (!cancelled()) {
            val found = synchronized(lock) {
                val q = QQWing(type, difficulty)
                q.setRecordHistory(true)
                // Das Original dreht leichte Rätsel um 90 Grad, dabei entstehen Hakenkreuze (dort Issue 164): hier gespiegelt
                val mirrored = type == GameType.Default_9x9 && difficulty == GameDifficulty.Easy
                val symmetry = if (!mirrored) Symmetry.NONE else if (Math.random() < 0.5) Symmetry.MIRROR else Symmetry.FLIP
                q.generatePuzzleSymmetry(symmetry)
                val level = q.puzzle.copyOf()
                q.solve()
                val solution = q.solution.copyOf()
                if (mirrored) fillUp(level, solution, symmetry)
                when {
                    // Mehr Vorgaben ändern den Lösungsweg und damit manchmal die Einstufung
                    mirrored && rate(type, level) != difficulty -> null
                    q.difficulty == difficulty -> Puzzle(type, difficulty, level, solution)
                    // Große Bretter landen fast immer bei „Profi“: Vorgaben ergänzen, bis die Einstufung passt
                    large && difficulty != GameDifficulty.Challenge -> relax(type, difficulty, level, solution)
                    else -> null
                }
            }
            if (found != null && Patterns.acceptable(type, found.level)) return found
        }
        return null
    }

    /** Gespiegelte Rätsel haben weniger Vorgaben als gedrehte: paarweise ergänzen, damit „Leicht“ so leicht bleibt. */
    private fun fillUp(level: IntArray, solution: IntArray, symmetry: Symmetry) {
        val target = (30..33).random()
        for (i in level.indices.filter { level[it] == 0 }.shuffled()) {
            if (level.count { it > 0 } >= target) return
            val r = i / 9; val c = i % 9
            for (k in listOf(i, if (symmetry == Symmetry.MIRROR) r * 9 + 8 - c else (8 - r) * 9 + c)) level[k] = solution[k]
        }
    }

    private fun relax(type: GameType, target: GameDifficulty, start: IntArray, solution: IntArray): Puzzle? {
        val level = start.copyOf()
        val open = level.indices.filter { level[it] == 0 }.shuffled().toMutableList()
        val step = type.size / 4
        while (open.size > type.cells / 4) {
            repeat(step) { open.removeAt(open.size - 1).let { i -> level[i] = solution[i] } }
            val d = rate(type, level)
            if (d == target) return Puzzle(type, target, level, solution)
            if (d < target) return null
        }
        return null
    }

    private fun rate(type: GameType, level: IntArray): GameDifficulty {
        val q = QQWing(type, GameDifficulty.Unspecified)
        q.setRecordHistory(true)
        q.setPuzzle(level.copyOf())
        q.solve()
        return q.difficulty
    }

    /** Prüft ein eigenes Rätsel: null, wenn es nicht genau eine Lösung hat. */
    fun check(type: GameType, level: IntArray): Puzzle? = synchronized(lock) {
        if (level.all { it == 0 }) return null
        val q = QQWing(type, GameDifficulty.Unspecified)
        q.setRecordHistory(true)
        if (!q.setPuzzle(level.copyOf()) || !q.hasUniqueSolution()) return null
        val s = QQWing(type, GameDifficulty.Unspecified)
        s.setRecordHistory(true)
        s.setPuzzle(level.copyOf())
        if (!s.solve()) return null
        Puzzle(type, s.difficulty, level.copyOf(), s.solution.copyOf())
    }

    /** Sudoku des Tages: gleicher Startwert und gleiche Auswahl wie im Original, also dasselbe Rätsel. */
    fun daily(date: LocalDate): Puzzle = synchronized(lock) {
        var seed = ("Sudoku/.PrivacyFriendly/." + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", java.util.Locale.ROOT))).hashCode()
        val random = Random(seed.toLong())
        val generator = QQWing(GameType.Default_9x9, GameDifficulty.Unspecified)
        var rejectsLeft = 4
        while (rejectsLeft > 0) {
            seed *= 2
            generator.setRandom(seed)
            generator.setRecordHistory(true)
            generator.generatePuzzle()
            if (generator.difficulty != GameDifficulty.Challenge || random.nextDouble() < 0.25) break
            rejectsLeft--
        }
        val level = generator.puzzle.copyOf()
        checkNotNull(check(GameType.Default_9x9, level))
    }
}

/** Austauschformat des Originals: ein Zeichen je Feld, 0 = leer. */
object BoardCode {
    private const val SYMBOLS = "0123456789ABCDEFG"
    private val PREFIXES = listOf("https://sudoku.secuso.org/", "http://sudoku.secuso.org/", "sudoku://")

    fun encode(level: IntArray) = String(CharArray(level.size) { SYMBOLS[level[it]] })
    fun link(level: IntArray) = PREFIXES[0] + encode(level)

    fun parse(text: String): Pair<GameType, IntArray>? {
        val t = text.trim()
        val code = PREFIXES.firstOrNull { t.startsWith(it, ignoreCase = true) }?.let { t.substring(it.length) } ?: t
        val clean = code.trim('/').uppercase()
        val type = GameType.playable.firstOrNull { it.cells == clean.length } ?: return null
        val level = IntArray(clean.length) { SYMBOLS.indexOf(clean[it]) }
        return if (level.all { it in 0..type.size }) type to level else null
    }
}
