// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package de.linuxundich.neunerlei

import de.linuxundich.neunerlei.core.Solved
import android.content.Context
import android.util.AtomicFile
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable enum class ThemeMode { System, Light, Dark }

@Serializable
data class Settings(
    val autoNotes: Boolean = true, val noTimer: Boolean = false, val timerReset: Boolean = true, val keepScreenOn: Boolean = true,
    val connected: Boolean = true, val sameValues: Boolean = true, val sameNotes: Boolean = true, val inputError: Boolean = true,
    val remaining: Boolean = true,
    val theme: ThemeMode = ThemeMode.System, val symbols: SymbolSet = SymbolSet.Digits,
)

@Serializable
data class SavedGame(
    val id: Long, val size: Int, val difficulty: String, val level: List<Int>, val solution: List<Int>,
    val values: List<Int>, val notes: List<Int>, val time: Int = 0, val hints: Int = 0,
    val custom: Boolean = false, val daily: String? = null, val lastPlayed: Long = 0,
    val history: List<String> = emptyList(), val step: Int = 0,
)

@Serializable data class Stat(val games: Int = 0, val best: Int? = null, val totalTime: Int = 0, val hints: Int = 0, val gamesNoHints: Int = 0, val timeNoHints: Int = 0)
/** Ein gelöstes Spiel, seit 0.3.0 einzeln gespeichert. Ältere Spiele stecken nur in den Summen von [Stat]. */
@Serializable data class Result(
    override val size: Int, override val difficulty: String, override val time: Int, override val hints: Int = 0, override val date: String, override val previous: Int? = null,
) : Solved
@Serializable data class DailyResult(val date: String, val time: Int?, val hints: Int)
@Serializable data class PoolPuzzle(val size: Int, val difficulty: String, val level: List<Int>, val solution: List<Int>)

@Serializable
data class AppData(
    val settings: Settings = Settings(), val size: Int = 9, val difficulty: String = "Moderate",
    val games: List<SavedGame> = emptyList(), val stats: Map<String, Stat> = emptyMap(),
    val dailies: List<DailyResult> = emptyList(), val pool: List<PoolPuzzle> = emptyList(),
    val log: List<Result> = emptyList(),
    /** Statistik wurde zurückgesetzt: ältere Tagessudokus zählen nicht mehr für Serien. */
    val statsReset: Boolean = false,
)

/** Alles in einer JSON-Datei, atomar geschrieben. */
class Store(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "neunerlei.json"))
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    fun load(): AppData = if (!file.baseFile.exists()) AppData() else runCatching { json.decodeFromString<AppData>(file.readFully().decodeToString()) }
        .getOrElse { file.baseFile.copyTo(File(file.baseFile.path + ".defekt"), overwrite = true); AppData() }

    @Synchronized fun save(data: AppData) {
        val out = file.startWrite()
        try { out.write(json.encodeToString(AppData.serializer(), data).encodeToByteArray()); file.finishWrite(out) } catch (e: Exception) { file.failWrite(out); throw e }
    }
}

@Serializable
enum class SymbolSet(private val s: String) {
    Digits("1 2 3 4 5 6 7 8 9 A B C D E F G"),
    Roman("I II III IV V VI VII VIII IX X XI XII XIII XIV XV XVI"),
    Signs("♪ ♫ ☼ ♥ ♦ ♣ ♠ • ○ A B C D E F G"),
    Chinese("一 二 三 四 五 六 七 八 九 十 十一 十二 十三 十四 十五 十六"),
    Greek("α β γ δ ε ϛ ζ η θ ι ια ιβ ιγ ιδ ιε ιϛ"),
    Indian("१ २ ३ ४ ५ ६ ७ ८ ९ १० ११ १२ १३ १४ १५ १६");

    val list = s.split(' ')
    operator fun get(v: Int) = list[v - 1]
}
