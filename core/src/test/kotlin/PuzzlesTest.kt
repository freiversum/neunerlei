// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

import de.linuxundich.neunerlei.core.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class PuzzlesTest {
    private fun assertPlayable(p: Puzzle) {
        val e = Engine(p.type, p.level, p.solution)
        for (i in 0 until p.type.cells) if (!e.isFixed(i)) { e.selectCell(i); e.selectValue(p.solution[i]); if (!e.solved) e.selectCell(i) }
        assertTrue("${p.type} ${p.difficulty}", e.solved)
    }

    @Test fun everyCombinationIsGenerated() {
        for (t in GameType.playable) for (d in GameDifficulty.playable) {
            val start = System.currentTimeMillis()
            val p = Puzzles.generate(t, d)!!
            println("$t $d ${p.level.count { it > 0 }} Vorgaben, ${System.currentTimeMillis() - start} ms")
            assertEquals(d, p.difficulty)
            assertPlayable(p)
            if (t.size <= 12) assertArrayEquals(p.solution, Puzzles.check(t, p.level)!!.solution)
        }
    }

    private fun board(vararg rows: String) = rows.joinToString("").map { if (it == '#') 1 else 0 }.toIntArray()

    @Test fun recognisesHookedCrosses() {
        val cross = board("#...#####", "#...#....", "#...#....", "#...#....", "#########", "....#...#", "....#...#", "....#...#", "#####...#")
        val flipped = IntArray(81) { cross[it / 9 * 9 + 8 - it % 9] }
        val small = IntArray(81).also { b -> listOf("#.###", "#.#..", "#####", "..#.#", "###.#").forEachIndexed { r, s -> s.forEachIndexed { c, x -> if (x == '#') b[(r + 3) * 9 + c + 1] = 1 } } }
        for (b in listOf(cross, flipped, small)) {
            assertTrue(Patterns.hookedCross(9, b))
            assertTrue(Patterns.hookedCross(9, IntArray(81) { 1 - b[it] }))
        }
        val plus = IntArray(81) { if (it / 9 == 4 || it % 9 == 4) 1 else 0 }
        assertFalse(Patterns.hookedCross(9, plus))
        assertFalse(Patterns.acceptable(GameType.Default_9x9, plus))
    }

    @Test fun easyPuzzlesAreMirrored() {
        repeat(150) {
            val p = Puzzles.generate(GameType.Default_9x9, GameDifficulty.Easy)!!
            val given = { i: Int -> p.level[i] > 0 }
            assertTrue((0..80).all { given(it) == given(it / 9 * 9 + 8 - it % 9) } || (0..80).all { given(it) == given((8 - it / 9) * 9 + it % 9) })
            assertTrue(Patterns.acceptable(p.type, p.level))
            assertTrue(p.level.count { it > 0 } in 30..36)
            assertEquals(GameDifficulty.Easy, Puzzles.check(p.type, p.level)!!.difficulty)
        }
    }

    @Test fun dailyIsStable() {
        val a = Puzzles.daily(LocalDate.of(2026, 12, 30))
        Puzzles.generate(GameType.Default_6x6, GameDifficulty.Easy)
        assertArrayEquals(a.level, Puzzles.daily(LocalDate.of(2026, 12, 30)).level)
        assertEquals(DAILY_ORIGINAL, BoardCode.encode(a.level))
        assertPlayable(a)
    }

    @Test fun codes() {
        val level = IntArray(256) { it % 17 }
        val (t, l) = BoardCode.parse(BoardCode.link(level))!!
        assertEquals(GameType.Default_16x16, t); assertArrayEquals(level, l)
        assertNull(BoardCode.parse("sudoku://123"))
        assertNull(BoardCode.parse("9".repeat(36)))
        assertNotNull(BoardCode.parse("sudoku://" + "0".repeat(81)))
    }

    @Test fun rejectsBadBoards() {
        assertNull(Puzzles.check(GameType.Default_9x9, IntArray(81)))
        assertNull(Puzzles.check(GameType.Default_9x9, IntArray(81).also { it[0] = 5; it[1] = 5 }))
        assertNull(Puzzles.check(GameType.Default_9x9, IntArray(81).also { it[0] = 5 }))
    }

    @Test fun restoreKeepsBoard() {
        val p = Puzzles.generate(GameType.Default_9x9, GameDifficulty.Easy)!!
        val e = Engine(p.type, p.level, p.solution)
        val free = p.level.indices.filter { p.level[it] == 0 }
        e.selectCell(free[0]); e.selectValue(p.solution[free[0]]); e.selectCell(free[1]); e.noteMode = true; e.selectValue(3); e.selectValue(7)
        val r = Engine(p.type, e.level(), p.solution).apply { restore(e.currentValues(), e.currentNotes(), 42, 1) }
        assertArrayEquals(e.currentValues(), r.currentValues()); assertArrayEquals(e.currentNotes(), r.currentNotes())
        assertEquals(42, r.time); assertEquals(1, r.usedHints); assertFalse(r.canUndo)
    }

    private companion object {
        /** Mit dem unveränderten QQWingController des Originals für den 30.12.2026 erzeugt. */
        const val DAILY_ORIGINAL = "200009080000005000040000129510093700002050800000700090400000008000870000100000370"
    }
}
