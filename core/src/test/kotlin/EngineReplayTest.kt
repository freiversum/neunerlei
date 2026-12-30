// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

import de.linuxundich.neunerlei.core.*
import org.junit.Assert.*
import org.junit.Test
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/**
 * Spielt 400 aufgezeichnete Partien (101000 Eingaben) nach. Die Prüfsummen stammen aus Läufen des unveränderten
 * Java-Codes von Privacy Friendly Sudoku, erzeugt mit mockups/test/run.sh.
 */
class EngineReplayTest {
    @Test fun matchesOriginal() {
        val lines = GZIPInputStream(javaClass.getResourceAsStream("/replay.txt.gz")!!).bufferedReader().readLines()
        assertEquals(400, lines.size)
        lines.parallelStream().forEach { line ->
            val (n, lev, prefs, sol, ops, sha) = line.split(";")
            fun ints(s: String) = s.split(",").map(String::toInt).toIntArray()
            val e = Engine(GameType.ofSize(n.toInt())!!, ints(lev), ints(sol), Rules(prefs[0] == '1', prefs[1] == '1', prefs[2] == '1', originalConflicts = true))
            val own = Engine(e.type, ints(lev), ints(sol), e.rules.copy(originalConflicts = false))
            val md = MessageDigest.getInstance("SHA-256")
            for (op in ops.split(",")) {
                val v = op.drop(1).toIntOrNull() ?: 0
                for (x in listOf(e, own)) when (op[0]) {
                    'c' -> x.selectCell(v); 'v' -> x.selectValue(v); 'n' -> x.noteMode = !x.noteMode
                    'd' -> x.deleteSelected(); 'u' -> x.undo(); 'r' -> x.redo(); 'h' -> x.hint(); 'x' -> x.reset()
                }
                // Die App weicht nur bei den Konflikten ab: immer genau die doppelten Zahlen, ausgeschaltet nie welche
                assertEquals(state(e).substringBeforeLast('|'), state(own).substringBeforeLast('|'))
                assertEquals(e.solved, own.solved)
                assertEquals(if (own.rules.inputError) duplicates(own) else emptySet<Pair<Int, Int>>(), own.errors.toSet())
                md.update((state(e) + "\n").toByteArray())
            }
            assertEquals(line.take(80), sha, md.digest().joinToString("") { "%02x".format(it) })
        }
    }

    private fun duplicates(e: Engine) = buildSet {
        val t = e.type
        for (a in 0 until t.cells) for (b in a + 1 until t.cells) if (e.value(a) != 0 && e.value(a) == e.value(b)) {
            val (r, c) = a / t.size to a % t.size; val (s, d) = b / t.size to b % t.size
            if (r == s || c == d || r / t.sectionHeight == s / t.sectionHeight && c / t.sectionWidth == d / t.sectionWidth) add(a to b)
        }
    }

    @Test fun conflictReturnsAfterUndoAndFollowsSetting() {
        val p = Puzzles.generate(GameType.ofSize(6)!!, GameDifficulty.Easy)!!
        val e = Engine(p.type, p.level, p.solution)
        val free = p.level.indices.first { i -> p.level[i] == 0 && (0 until 6).any { p.level[i / 6 * 6 + it] > 0 } }
        e.selectCell(free); e.selectValue(p.level[(0 until 6).map { free / 6 * 6 + it }.first { p.level[it] > 0 }])
        val shown = e.errors
        assertTrue(shown.isNotEmpty())
        e.deleteSelected(); assertTrue(e.errors.isEmpty())
        e.undo(); assertEquals(shown, e.errors)
        e.redo(); assertTrue(e.errors.isEmpty())
        e.undo(); e.rules = e.rules.copy(inputError = false); assertTrue(e.errors.isEmpty())
        e.rules = e.rules.copy(inputError = true); assertEquals(shown, e.errors)
    }

    @Test fun fullWrongBoardStaysUnmarkedWhenOff() {
        val p = Puzzles.generate(GameType.ofSize(6)!!, GameDifficulty.Easy)!!
        val e = Engine(p.type, p.level, p.solution, Rules(inputError = false))
        val free = p.level.indices.filter { p.level[it] == 0 }
        for (i in free) { e.selectCell(i); e.selectValue(if (i == free.last()) p.solution[i] % 6 + 1 else p.solution[i]) }
        assertTrue(e.fullButWrong); assertTrue(e.errors.isEmpty())
        e.selectValue(p.solution[free.last()]); assertTrue(e.solved); assertFalse(e.fullButWrong)
    }

    private operator fun <T> List<T>.component6() = this[5]

    private fun state(e: Engine) = buildString {
        for (i in 0 until e.size * e.size) append(e.value(i)).append('.').append(e.notes(i)).append(' ')
        val r = if (e.selectedCell < 0) -1 else e.selectedCell / e.size
        val c = if (e.selectedCell < 0) -1 else e.selectedCell % e.size
        append('|').append(listOf(r, c, e.selectedValue, e.highlight, e.noteMode, e.canUndo, e.canRedo, e.usedHints).joinToString(","))
        append('|').append(e.errors.map { "${it.first}-${it.second}" }.toSortedSet().joinToString(" "))
    }
}
