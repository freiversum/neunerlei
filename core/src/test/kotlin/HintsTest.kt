// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

import de.linuxundich.neunerlei.core.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class HintsTest {
    /** Löst nur nach Hinweisen; liefert erklärte und offene Felder. Jeder Schritt muss zur Lösung passen. */
    private fun follow(p: Puzzle): Pair<Int, Int> {
        val h = Hints(p.type); val b = p.level.copyOf(); var explained = 0; var open = 0
        while (0 in b) {
            val steps = h.next(b)
            if (steps == null) { open++; val i = b.indexOf(0); b[i] = p.solution[i]; continue }
            for (s in steps.dropLast(1)) {
                assertEquals(-1, s.target); assertTrue(s.removed.isNotEmpty())
                for ((i, m) in s.removed) assertEquals("Ausschluss trifft die Lösung", 0, m shr (p.solution[i] - 1) and 1)
            }
            val s = steps.last()
            assertEquals(0, b[s.target]); assertEquals(p.solution[s.target], s.digits.single())
            b[s.target] = s.digits.single(); explained++
        }
        return explained to open
    }

    @Test fun explainsEverythingUpToHard() {
        for (n in listOf(6, 9, 12)) for (d in GameDifficulty.playable - GameDifficulty.Challenge) repeat(if (n == 9) 20 else 4) {
            assertEquals("$n $d", 0, follow(Puzzles.generate(GameType.ofSize(n)!!, d)!!).second)
        }
    }

    @Test fun expertAndLargeBoardsStayCorrect() {
        repeat(20) { follow(Puzzles.generate(GameType.Default_9x9, GameDifficulty.Challenge)!!) }
        val big = Puzzles.generate(GameType.Default_16x16, GameDifficulty.Hard)!!
        val t = System.nanoTime(); val (yes, no) = follow(big)
        println("16×16: $yes erklärt, $no offen, ${(System.nanoTime() - t) / 1_000_000 / (yes + no)} ms je Hinweis")
    }

    @Test fun fillNotesIsOneStepAndKeepsOwnNotes() {
        val p = Puzzles.generate(GameType.Default_9x9, GameDifficulty.Moderate)!!
        val e = Engine(p.type, p.level, p.solution); val free = p.level.indices.filter { p.level[it] == 0 }
        e.noteMode = true; e.selectCell(free[0]); e.selectValue(p.solution[free[0]]); val before = e.currentNotes()
        assertEquals(free.size - 1, e.fillNotes())
        assertEquals(before[free[0]], e.notes(free[0]))
        for (i in free) assertTrue(e.hasNote(i, p.solution[i]))
        assertEquals(free[0], e.selectedCell); assertTrue(e.noteMode)
        assertEquals(0, e.fillNotes())
        e.undo(); assertArrayEquals(before, e.currentNotes())
    }

    /** Verlassen und Fortsetzen darf an Rückgängig und Wiederherstellen nichts ändern. */
    @Test fun historySurvivesSaving() {
        val rnd = Random(4)
        repeat(60) {
            val p = Puzzles.generate(GameType.Default_6x6, GameDifficulty.Easy)!!
            val a = Engine(p.type, p.level, p.solution)
            fun step(e: Engine, x: Int, y: Int) = when (x) { in 0..5 -> e.selectCell(y % 36); in 6..11 -> e.selectValue(y % 6 + 1); 12 -> e.deleteSelected(); 13 -> e.undo(); 14 -> e.redo(); 15 -> e.noteMode = !e.noteMode; else -> { e.fillNotes(); Unit } }
            repeat(150) { step(a, rnd.nextInt(17), rnd.nextInt(1000)) }
            if (a.solved) return@repeat
            val b = Engine(p.type, a.level(), p.solution).apply { restore(a.currentValues(), a.currentNotes(), a.time, a.usedHints); a.exportHistory().let { (s, k) -> importHistory(s, k) } }
            fun same() { assertArrayEquals(a.currentValues(), b.currentValues()); assertArrayEquals(a.currentNotes(), b.currentNotes()); assertEquals(a.canUndo, b.canUndo); assertEquals(a.canRedo, b.canRedo) }
            same(); while (a.canRedo) { a.redo(); b.redo(); same() }; while (a.canUndo) { a.undo(); b.undo(); same() }
        }
    }

    @Test fun historyIsCappedAndRejectsNonsense() {
        val p = Puzzles.generate(GameType.Default_9x9, GameDifficulty.Easy)!!; val e = Engine(p.type, p.level, p.solution)
        val i = p.level.indexOf(0); e.selectCell(i); repeat(40) { e.selectValue(it % 9 + 1) }
        val (s, k) = e.exportHistory(10); assertEquals(11, s.size); assertEquals(10, k)
        val b = Engine(p.type, p.level, p.solution).apply { restore(e.currentValues(), e.currentNotes(), 0, 0); importHistory(s, k) }
        repeat(10) { b.undo(); e.undo(); assertArrayEquals(e.currentValues(), b.currentValues()) }; assertFalse(b.canUndo)
        val c = Engine(p.type, p.level, p.solution)
        for (bad in listOf(listOf("x"), listOf("999:1:0"), listOf(""), emptyList())) { c.importHistory(bad, 0); assertFalse(c.canUndo) }
    }
}
