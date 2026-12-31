// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package de.linuxundich.neunerlei

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.linuxundich.neunerlei.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import java.time.LocalDate

enum class Screen { Home, Stats, Settings, Game, Create, Level }

/** Rolle eines Felds im gezeigten Hinweis. */
enum class Mark { None, Unit, Evidence, Gone }

/** [highlight]: Bitmaske der hervorgehobenen Notizen. */
data class CellUi(val value: Int, val notes: Int, val fixed: Boolean, val state: CellState, val highlight: Int, val mark: Mark = Mark.None, val target: Boolean = false)

/** Gezeigter Hinweis: erst nur das Feld ([whereOnly]), dann die Begründung. [number] von [count] Schritten. */
data class TipUi(val step: Step, val whereOnly: Boolean, val number: Int, val count: Int)
data class BoardUi(
    val type: GameType, val cells: List<CellUi>, val errors: List<Pair<Int, Int>>, val selectedCell: Int, val validCell: Boolean,
    val selectedValue: Int, val noteMode: Boolean, val canUndo: Boolean, val canRedo: Boolean, val complete: Set<Int>, val solved: Boolean, val fullButWrong: Boolean, val hints: Int,
    /** Wie oft jede Zahl noch fehlt; null, wenn nicht gewünscht. */
    val remaining: List<Int>?, val tip: TipUi?,
)
data class GameMeta(val id: Long, val difficulty: GameDifficulty, val custom: Boolean, val daily: String?)
/** Kurze Meldung in der Statuszeile. */
data class Notice(val text: Int, val count: Int? = null)
/**
 * [result] fehlt bei Spielen, die nicht zählen. [rank]: Platz in der Bestenliste, wenn alle Spiele einzeln vorliegen.
 * [days]: Tage in Folge, nur beim ersten Spiel eines Tages.
 */
data class Win(val time: Int?, val hints: Int, val result: Result? = null, val rank: Int? = null, val days: Int = 0) { val best get() = result?.record == true }

class AppModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    // Vorräte aus 0.1.0 können noch unerwünschte Muster enthalten
    var data by mutableStateOf(store.load().let { d ->
        d.copy(pool = d.pool.filter { Patterns.acceptable(GameType.ofSize(it.size)!!, it.level.toIntArray()) })
    })
        private set
    val settings get() = data.settings

    var screen by mutableStateOf(Screen.Home)
        private set
    var loading by mutableStateOf(false)
        private set
    var board by mutableStateOf<BoardUi?>(null)
        private set
    var meta by mutableStateOf<GameMeta?>(null)
        private set
    var time by mutableIntStateOf(0)
        private set
    /** Auf der Statistikseite gewählte Größe und die geöffnete Stufe. */
    var statsSize by mutableIntStateOf(data.size)
    var statsLevel by mutableStateOf(GameDifficulty.Easy)
        private set
    var win by mutableStateOf<Win?>(null)
    var notice by mutableStateOf<Notice?>(null)
    /** Brett von *Eigenes Sudoku*. */
    var draft by mutableStateOf<BoardUi?>(null)
        private set

    private val messageChannel = Channel<Int>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()

    private var engine: Engine? = null
    private var draftEngine: Engine? = null
    /** Hinweis zum Brett [board]; [at] ist die Stelle in den Stufen, -1 = ausgeblendet. */
    private class Tip(val board: IntArray, val steps: List<Step>, var at: Int = 0) {
        val stages = if (steps.size == 1) 2 else steps.size
        fun show() = if (at < 0) null else if (steps.size == 1) TipUi(steps[0], at == 0, 1, 1) else TipUi(steps[at], false, at + 1, steps.size)
    }
    private var tip: Tip? = null
    private val saves = Channel<AppData>(Channel.CONFLATED)
    private var restocking: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) { for (d in saves) store.save(d) }
        restock()
    }

    private fun change(f: (AppData) -> AppData) { data = f(data); saves.trySend(data) }
    private fun say(message: Int) { messageChannel.trySend(message) }

    fun go(to: Screen) {
        if (screen == Screen.Game) keep()
        if (to == Screen.Stats && screen != Screen.Level) statsSize = data.size
        screen = to
    }

    fun openLevel(size: Int, d: GameDifficulty) { statsSize = size; statsLevel = d; go(Screen.Level) }

    fun set(f: (Settings) -> Settings) { change { it.copy(settings = f(it.settings)) }; engine?.rules = rules(); refresh() }
    fun choose(size: Int = data.size, difficulty: String = data.difficulty) = change { it.copy(size = size, difficulty = difficulty) }
    private fun rules() = settings.run { Rules(autoNotes, inputError, timerReset) }

    // --- Spiele starten ---

    fun newGame() {
        val type = GameType.ofSize(data.size)!!; val difficulty = GameDifficulty.valueOf(data.difficulty)
        val ready = data.pool.firstOrNull { it.size == type.size && it.difficulty == difficulty.name }
        if (ready != null) {
            change { it.copy(pool = it.pool - ready) }
            startNow(Puzzle(type, difficulty, ready.level.toIntArray(), ready.solution.toIntArray()), null, false)
            restock()
        } else build { Puzzles.generate(type, difficulty)?.let { start(it) } }
    }

    val today: String get() = LocalDate.now().toString()

    fun daily() {
        val date = today
        if (data.dailies.any { it.date == date }) return say(R.string.daily_done_msg)
        data.games.firstOrNull { it.daily == date }?.let { return resume(it) }
        build { start(Puzzles.daily(LocalDate.parse(date)), daily = date) }
    }

    private fun build(block: suspend () -> Unit) {
        if (loading) return
        loading = true
        viewModelScope.launch {
            // Die Vorratserzeugung hält sonst die Sperre des Generators
            restocking?.cancelAndJoin()
            try { withContext(Dispatchers.Default) { block() } } finally { loading = false; restock() }
        }
    }

    private suspend fun start(p: Puzzle, daily: String? = null, custom: Boolean = false) = withContext(Dispatchers.Main) { startNow(p, daily, custom) }

    private fun startNow(p: Puzzle, daily: String?, custom: Boolean) {
        keep()
        open(Engine(p.type, p.level, p.solution, rules()), GameMeta(System.currentTimeMillis(), p.difficulty, custom, daily))
        keep()
    }

    fun resume(g: SavedGame) {
        val e = Engine(GameType.ofSize(g.size)!!, g.level.toIntArray(), g.solution.toIntArray(), rules())
        e.restore(g.values.toIntArray(), g.notes.toIntArray(), g.time, g.hints)
        e.importHistory(g.history, g.step)
        open(e, GameMeta(g.id, GameDifficulty.valueOf(g.difficulty), g.custom, g.daily))
    }

    private fun open(e: Engine, m: GameMeta) { engine = e; meta = m; time = e.time; win = null; tip = null; notice = null; refresh(); screen = Screen.Game }
    fun deleteGame(g: SavedGame) = change { d -> d.copy(games = d.games.filter { it.id != g.id }) }

    /** Legt im Hintergrund je Größe und Stufe zwei Rätsel auf Vorrat. */
    private fun restock() {
        if (restocking?.isActive == true) return
        restocking = viewModelScope.launch(Dispatchers.Default) {
            for (type in GameType.playable) for (d in GameDifficulty.playable) {
                while (isActive && data.pool.count { it.size == type.size && it.difficulty == d.name } < 2) {
                    val p = Puzzles.generate(type, d) { !isActive } ?: return@launch
                    withContext(Dispatchers.Main) { change { it.copy(pool = it.pool + PoolPuzzle(type.size, d.name, p.level.toList(), p.solution.toList())) } }
                }
            }
        }
    }

    // --- Spielen ---

    private fun play(action: Engine.() -> Unit) {
        val e = engine ?: return
        if (e.solved) return
        e.action()
        notice = null
        if (tip?.board?.contentEquals(e.currentValues()) == false) tip = null
        refresh()
        time = e.time
        if (e.solved) finish(e) else keep()
    }

    fun tapCell(i: Int) = play { selectCell(i) }
    fun tapValue(v: Int) = play { selectValue(v) }
    fun undo() = play { undo() }
    fun redo() = play { redo() }
    fun delete() = play { deleteSelected() }
    fun toggleNotes() = play { noteMode = !noteMode }
    fun reset() = play { reset() }

    fun fillNotes() {
        var n = 0
        tip?.at = -1
        play { n = fillNotes() }
        notice = if (n > 0) Notice(R.plurals.notes_filled, n) else Notice(R.string.notes_none)
    }

    /** Liefert true, wenn vorher gefragt werden muss (erster Hinweis in einem gezählten Spiel). */
    fun requestHint(): Boolean {
        val e = engine ?: return false
        if (e.solved) return false
        if (!e.validCellSelected) {
            // Schon gezeigter Hinweis: weiterblättern, ohne neu zu zählen
            tip?.let { it.at = if (it.at + 1 < it.stages) it.at + 1 else -1; notice = null; refresh(); return false }
            if (e.hasMistake) { notice = Notice(R.string.tip_wrong); return false }
        }
        if (e.usedHints == 0 && meta?.custom == false) return true
        hint()
        return false
    }

    fun hint() {
        val e = engine ?: return
        if (!e.validCellSelected) {
            val values = e.currentValues()
            val steps = Hints(e.type).next(values)
            if (steps == null) { notice = Notice(R.string.tip_none); return }
            play { countHint() }
            tip = Tip(values, steps)
            refresh()
        } else play { hint() }
        if (meta?.custom == false) stat { it.copy(hints = it.hints + 1) }
    }

    fun tick() {
        val e = engine ?: return
        if (e.solved || settings.noTimer) return
        time = ++e.time
        if (meta?.custom == false) data = withStat(data) { it.copy(totalTime = it.totalTime + 1) }
        if (time % 10 == 0) keep()
    }

    private fun statKey() = engine!!.size.toString() + "/" + meta!!.difficulty.name
    private fun withStat(d: AppData, f: (Stat) -> Stat) = d.copy(stats = d.stats + (statKey() to f(d.stats[statKey()] ?: Stat())))
    private fun stat(f: (Stat) -> Stat) = change { withStat(it, f) }
    fun resetStats() = change { it.copy(stats = emptyMap(), log = emptyList(), statsReset = true) }
    fun stat(size: Int, d: GameDifficulty) = data.stats["$size/${d.name}"] ?: Stat()
    fun playedDays() = Records.days(data.log, if (data.statsReset) emptyList() else data.dailies.filter { it.time != null }.map { it.date })
    /** Spiele ohne Hinweise, die nur in den Summen stecken. Die alte Bestzeit ist einzeln bekannt. */
    fun unlisted(size: Int, d: GameDifficulty) = stat(size, d).run { gamesNoHints - Records.ranking(Records.clean(data.log, size, d.name), best).size }

    private fun finish(e: Engine) {
        val m = meta ?: return
        val timed = !settings.noTimer; val clean = e.usedHints == 0
        var result: Result? = null; var days = 0
        if (!m.custom && timed) {
            val before = playedDays(); val now = LocalDate.now()
            result = Result(e.size, m.difficulty.name, e.time, e.usedHints, now.toString(), data.stats[statKey()]?.best)
            stat {
                it.copy(
                    games = it.games + 1, best = if (clean) minOf(it.best ?: Int.MAX_VALUE, e.time) else it.best,
                    gamesNoHints = it.gamesNoHints + if (clean) 1 else 0, timeNoHints = it.timeNoHints + if (clean) e.time else 0,
                )
            }
            change { it.copy(log = it.log + result) }
            if (now !in before) days = Records.dayStreak(playedDays(), now).current
        }
        val rank = result?.takeIf { it.clean && unlisted(e.size, m.difficulty) <= 0 }?.let { r -> 1 + Records.ranking(Records.clean(data.log, e.size, m.difficulty.name), null).count { it.time < r.time } }
        change { d ->
            d.copy(games = d.games.filter { it.id != m.id }, dailies = if (m.daily == null) d.dailies else d.dailies + DailyResult(m.daily, e.time.takeIf { timed }, e.usedHints))
        }
        win = Win(e.time.takeIf { timed }, e.usedHints, result, rank, days)
    }

    /** Sichert den laufenden Stand. */
    fun keep() {
        val e = engine ?: return; val m = meta ?: return
        if (e.solved) return
        val (history, step) = e.exportHistory()
        val g = SavedGame(m.id, e.size, m.difficulty.name, e.level().toList(), e.solution.toList(), e.currentValues().toList(), e.currentNotes().toList(), e.time, e.usedHints, m.custom, m.daily, System.currentTimeMillis(), history, step)
        change { d -> d.copy(games = listOf(g) + d.games.filter { it.id != m.id }) }
    }

    private fun refresh() { board = engine?.let(::snapshot); draft = draftEngine?.let(::snapshot) }

    private fun snapshot(e: Engine): BoardUi {
        val s = settings; val t = if (e === engine) tip?.show() else null
        val target = t?.step?.target ?: -1; val digits = t?.step?.digits.orEmpty().fold(0) { m, v -> m or (1 shl (v - 1)) }
        val marks = Array(e.size * e.size) { Mark.None }
        if (t != null) {
            t.step.unit?.cells?.forEach { marks[it] = Mark.Unit }
            if (!t.whereOnly) { t.step.removed.keys.forEach { marks[it] = Mark.Gone }; t.step.evidence.forEach { marks[it] = Mark.Evidence } }
        }
        return BoardUi(
            e.type,
            List(e.size * e.size) { i -> CellUi(e.value(i), e.notes(i), e.isFixed(i), e.cellState(i, s.connected, s.sameValues, s.sameNotes), 
                (if (s.sameNotes && e.highlight > 0) 1 shl (e.highlight - 1) else 0) or (if (marks[i] == Mark.Evidence || marks[i] == Mark.Gone) digits else 0), marks[i], i == target) },
            e.errors, e.selectedCell, e.validCellSelected, e.selectedValue, e.noteMode, e.canUndo, e.canRedo,
            (1..e.size).filterTo(mutableSetOf()) { e.count(it) == e.size }, e.solved, e.fullButWrong, e.usedHints,
            if (s.remaining && e === engine) List(e.size) { (e.size - e.count(it + 1)).coerceAtLeast(0) } else null, t,
        )
    }

    fun shareLink(): String? = engine?.let { BoardCode.link(it.level()) }

    // --- Eigenes Sudoku ---

    fun create(size: Int = data.size) { draftFrom(GameType.ofSize(size)!!, null); screen = Screen.Create }

    private fun draftFrom(type: GameType, values: IntArray?) {
        draftEngine = Engine(type, IntArray(type.cells), IntArray(type.cells)).apply { if (values != null) restore(values, IntArray(type.cells), 0, 0) }
        refresh()
    }

    fun edit(action: Engine.() -> Unit) { draftEngine?.action(); refresh() }

    fun importDraft(text: String) {
        val (type, level) = BoardCode.parse(text) ?: return say(R.string.import_bad)
        verified(type, level) { draftFrom(type, level) }
    }

    fun finishDraft() { val e = draftEngine ?: return; verified(e.type, e.currentValues()) { startNow(it, null, true) } }
    fun openLink(text: String) { val (type, level) = BoardCode.parse(text) ?: return say(R.string.import_bad); verified(type, level) { startNow(it, null, true) } }

    private fun verified(type: GameType, level: IntArray, use: (Puzzle) -> Unit) = build {
        // Weit unter den bekannten Mindestvorgaben: sicher mehrdeutig, und die Suche würde sehr lange laufen
        val enough = level.count { it > 0 } >= when (type.size) { 6 -> 8; 9 -> 17; 12 -> 28; else -> 50 }
        val p = if (enough) Puzzles.check(type, level) else null
        withContext(Dispatchers.Main) { if (p == null) say(R.string.not_solvable) else use(p) }
    }
}
