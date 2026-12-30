// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-FileCopyrightText: 2016-2021 Christopher Beckmann, Timm Lippert (Privacy Friendly Sudoku)
// SPDX-License-Identifier: GPL-3.0-or-later

package de.linuxundich.neunerlei.core

/** Einstellungen, die das Verhalten des Spiels ändern. */
data class Rules(
    val autoNotes: Boolean = true, val inputError: Boolean = true, val timerReset: Boolean = true,
    /** Nur für den Vergleichstest: Konflikte wie im Original führen (fehlen nach Rückgängig, erscheinen auf vollem Brett immer). */
    val originalConflicts: Boolean = false,
)

enum class CellState { Default, Connected, Value, Selected, SelectedFixed }

/**
 * Spielkern. Verhält sich wie GameController, GameCell, GameBoard, UndoRedoManager und SudokuFieldLayout aus
 * Privacy Friendly Sudoku (SECUSO, GPL-3.0). Die Reihenfolge der Schritte entspricht dem Original;
 * [EngineReplayTest] vergleicht sie mit aufgezeichneten Läufen des Java-Codes.
 */
class Engine(val type: GameType, level: IntArray, val solution: IntArray, rules: Rules = Rules()) {
    val size = type.size
    private val fixed = BooleanArray(level.size) { level[it] > 0 }
    private val values = level.copyOf()
    private val notes = IntArray(level.size) // Bitmaske, Bit 0 = Zahl 1

    private class Snapshot(val values: IntArray, val notes: IntArray, val changes: String = "") {
        fun changesFrom(v: IntArray, n: IntArray) = values.indices.filter { values[it] != v[it] || notes[it] != n[it] }.joinToString(" ") { "$it:${values[it]}:${notes[it]}" }
    }
    private val history = mutableListOf(snapshot())
    private var active = 0
    private val conflicts = mutableListOf<Pair<Int, Int>>()

    var selectedCell = -1
        private set
    /** Zahl, die im Weg „Zahl zuerst“ fest gewählt ist. */
    var selectedValue = 0
        private set
    var highlight = 0
        private set
    var noteMode = false
    var usedHints = 0
        private set
    var time = 0
    var solved = false
        private set

    var rules = rules
        set(r) { field = r; if (!r.originalConflicts) showConflicts() }
    /** Alle Felder gefüllt, aber nicht gelöst. */
    val fullButWrong get() = !solved && values.all { it > 0 }
    val errors: List<Pair<Int, Int>> get() = conflicts.toList()
    val canUndo get() = active > 0
    val canRedo get() = active < history.size - 1

    fun value(i: Int) = values[i]
    fun notes(i: Int) = notes[i]
    fun isFixed(i: Int) = fixed[i]
    fun hasNote(i: Int, v: Int) = notes[i] shr (v - 1) and 1 == 1
    fun count(v: Int) = values.count { it == v }
    fun level() = IntArray(values.size) { if (fixed[it]) values[it] else 0 }
    fun currentValues() = values.copyOf()
    fun currentNotes() = notes.copyOf()

    /** Alle Felder in Zeile, Spalte und Block, einschließlich des Felds selbst. */
    private val peers = Array(values.size) { i ->
        val r = i / size; val c = i % size
        val r0 = r - r % type.sectionHeight; val c0 = c - c % type.sectionWidth
        val s = sortedSetOf<Int>()
        for (k in 0 until size) { s += r * size + k; s += k * size + c }
        for (a in 0 until type.sectionHeight) for (b in 0 until type.sectionWidth) s += (r0 + a) * size + c0 + b
        s.toIntArray()
    }

    /** Ein freies Feld ist gewählt; nur dann wirken Zahl, Löschen und Hinweis auf das Feld. */
    val validCellSelected get() = selectedCell != -1 && !fixed[selectedCell]

    // --- Eingaben ---

    fun selectCell(i: Int) {
        if (selectedValue != 0) { // Zahl zuerst: Feld direkt füllen
            if (noteMode) toggleNote(i, selectedValue) else setValue(i, selectedValue)
            addState()
        } else if (selectedCell == i) {
            selectedCell = -1
            highlight = 0
        } else {
            selectedCell = i
            if (values[i] != 0) highlight = values[i] // leeres Feld lässt die alte Hervorhebung stehen
        }
    }

    fun selectValue(v: Int) {
        if (validCellSelected) { // Feld zuerst
            if (noteMode) {
                toggleNote(selectedCell, v)
                addState()
                highlight = v
            } else if (values[selectedCell] != v) {
                setValue(selectedCell, v)
                addState()
                highlight = v
            }
        } else if (selectedCell == -1) {
            if (v == selectedValue) { selectedValue = 0; highlight = 0 } else { selectedValue = v; highlight = v }
        } // vorgegebenes Feld gewählt: ohne Wirkung
    }

    fun deleteSelected() {
        if (!validCellSelected) return
        cellSet(selectedCell, 0)
        addState()
    }

    /** Löst das gewählte Feld auf. Liefert false, wenn kein freies Feld gewählt ist. */
    fun hint(): Boolean {
        if (!validCellSelected) return false
        val v = solution[selectedCell]
        setValue(selectedCell, v)
        addState()
        highlight = v
        usedHints++
        return true
    }

    fun undo() { if (canUndo) apply(history[--active]) }
    fun redo() { if (canRedo) apply(history[++active]) }

    fun reset() {
        for (i in values.indices) cellSet(i, 0)
        if (rules.timerReset) {
            time = 0
            history.clear(); history += snapshot(); active = 0
        } else addState()
    }

    /** Trägt in leere Felder ohne eigene Notizen alle Zahlen ein, die nach den Regeln möglich sind. Ein Schritt für Rückgängig. */
    fun fillNotes(): Int {
        var filled = 0
        for (i in values.indices) if (values[i] == 0 && notes[i] == 0) {
            notes[i] = peers[i].fold((1 shl size) - 1) { m, j -> if (values[j] > 0) m and (1 shl (values[j] - 1)).inv() else m }
            if (notes[i] != 0) filled++
        }
        addState()
        return filled
    }

    /** Eine Zahl auf dem Brett widerspricht der Lösung. */
    val hasMistake get() = values.indices.any { values[it] != 0 && values[it] != solution[it] }

    /** Zählt einen erklärten Hinweis; das Brett bleibt unverändert. */
    fun countHint() { usedHints++ }

    /**
     * Verlauf zum Speichern: je Schritt die geänderten Felder als „Feld:Zahl:Notizen“, der erste gegenüber dem leeren Brett.
     * Dazu die Stelle, an der das Spiel gerade steht.
     */
    fun exportHistory(limit: Int = 500): Pair<List<String>, Int> {
        val from = (active - limit).coerceAtLeast(0)
        val steps = history.subList(from, minOf(history.size, from + 2 * limit))
        return steps.mapIndexed { k, s -> if (k == 0) s.changesFrom(IntArray(values.size), IntArray(values.size)) else s.changes } to active - from
    }

    /** Übernimmt einen gespeicherten Verlauf, wenn er zum aktuellen Stand passt; sonst bleibt der Verlauf leer. */
    fun importHistory(steps: List<String>, position: Int) {
        val v = IntArray(values.size); val n = IntArray(values.size)
        val list = runCatching {
            steps.map { step ->
                if (step.isNotEmpty()) for (c in step.split(' ')) { val (i, x, m) = c.split(':').map(String::toInt); v[i] = x; n[i] = m }
                Snapshot(v.copyOf(), n.copyOf(), step)
            }
        }.getOrNull() ?: return
        val now = list.getOrNull(position) ?: return
        if (!now.values.contentEquals(values) || !now.notes.contentEquals(notes)) return
        history.clear(); history += list; active = position
    }

    /** Setzt einen gespeicherten Stand; Rückgängig beginnt wie im Original von vorn, bis [importHistory] den Verlauf bringt. */
    fun restore(savedValues: IntArray, savedNotes: IntArray, time: Int, hints: Int) {
        for (i in values.indices) if (savedValues[i] != 0) setValue(i, savedValues[i])
        for (i in values.indices) if (!fixed[i] && values[i] == 0) notes[i] = savedNotes[i]
        this.time = time
        usedHints = hints
        history.clear(); history += snapshot(); active = 0
    }

    // --- Darstellung ---

    fun cellState(i: Int, connected: Boolean = true, sameValues: Boolean = true, sameNotes: Boolean = true): CellState = when {
        i == selectedCell -> if (fixed[i]) CellState.SelectedFixed else CellState.Selected
        highlight != 0 && (sameValues && values[i] == highlight || sameNotes && hasNote(i, highlight)) -> CellState.Value
        connected && validCellSelected && peers[selectedCell].contains(i) -> CellState.Connected
        else -> CellState.Default
    }

    // --- intern ---

    private fun setValue(i: Int, v: Int) {
        if (fixed[i] || v !in 1..size) return
        cellSet(i, v)
        if (rules.autoNotes) for (j in peers[i]) if (!fixed[j]) notes[j] = notes[j] and (1 shl (v - 1)).inv()
        if (rules.originalConflicts && rules.inputError) for (j in peers[i]) {
            if (j != i && values[i] != 0 && values[i] == values[j]) {
                val pair = minOf(i, j) to maxOf(i, j)
                if (pair !in conflicts) conflicts += pair
            }
        }
    }

    private fun toggleNote(i: Int, v: Int) {
        if (fixed[i]) return
        if (values[i] > 0) cellSet(i, 0) // Notiz auf gefülltem Feld entfernt die Zahl
        notes[i] = notes[i] xor (1 shl (v - 1))
        changed()
    }

    private fun cellSet(i: Int, v: Int) {
        if (fixed[i]) return
        notes[i] = 0
        values[i] = v
        changed()
    }

    private fun duplicates() = buildList { for (i in values.indices) if (values[i] != 0) for (j in peers[i]) if (j > i && values[i] == values[j]) add(i to j) }

    private fun showConflicts() { conflicts.clear(); if (rules.inputError) conflicts += duplicates() }

    private fun changed() {
        if (rules.originalConflicts) conflicts.removeAll { (a, b) -> values[a] != values[b] } else showConflicts()
        if (values.all { it > 0 }) {
            val wrong = duplicates()
            if (rules.originalConflicts) { conflicts.clear(); conflicts += wrong }
            if (wrong.isEmpty() && !solved) {
                solved = true
                selectedCell = -1; selectedValue = 0; highlight = 0
            }
        } else solved = false
    }

    private fun snapshot() = Snapshot(values.copyOf(), notes.copyOf())

    private fun addState() {
        val a = history[active]
        if (values.contentEquals(a.values) && notes.contentEquals(a.notes)) return
        while (history.size > active + 1) history.removeAt(history.size - 1)
        history += snapshot().let { Snapshot(it.values, it.notes, it.changesFrom(a.values, a.notes)) }
        active++
    }

    private fun apply(s: Snapshot) {
        for (i in values.indices) if (!fixed[i]) {
            cellSet(i, s.values[i])
            if (s.values[i] == 0) notes[i] = s.notes[i]
        }
    }
}
