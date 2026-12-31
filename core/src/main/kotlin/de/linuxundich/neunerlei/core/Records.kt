// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package de.linuxundich.neunerlei.core

import java.time.LocalDate

/** Ein gelöstes, gezähltes Spiel. Bestzeiten zählen nur ohne Hinweise. */
interface Solved {
    val size: Int
    val difficulty: String
    val time: Int
    val hints: Int
    /** Tag der Lösung, ISO. */
    val date: String
    /** Bestzeit vor diesem Spiel; null, wenn es noch keine gab. */
    val previous: Int?

    val clean get() = hints == 0
    val record get() = clean && previous.let { it == null || time < it }
}

/** Eintrag der Bestenliste. [date] fehlt bei Bestzeiten aus Versionen, die einzelne Spiele noch nicht gespeichert haben. */
data class Ranked(val time: Int, val date: String?)

/** [current]: laufende Serie, [best]: längste. */
data class Streak(val current: Int, val best: Int)

/** Auswertung der gelösten Spiele, ältestes zuerst. */
object Records {
    fun latest(log: List<Solved>): Solved? = log.lastOrNull { it.record }

    /** Spiele ohne Hinweise einer Größe und Stufe. */
    fun clean(log: List<Solved>, size: Int, difficulty: String) = log.filter { it.clean && it.size == size && it.difficulty == difficulty }

    /** Schnellste zuerst, bei gleicher Zeit die ältere. [best]: gespeicherte Bestzeit, falls noch kein Spiel einzeln vorliegt. */
    fun ranking(clean: List<Solved>, best: Int?): List<Ranked> {
        val old = if (clean.isEmpty()) best else clean.first().previous
        return (listOfNotNull(old?.let { Ranked(it, null) }) + clean.map { Ranked(it.time, it.date) }).sortedBy { it.time }
    }

    /** Tage mit mindestens einem gelösten Spiel. [dailies]: Tagessudokus von vor dem ersten einzeln gespeicherten Spiel. */
    fun days(log: List<Solved>, dailies: List<String>): Set<LocalDate> {
        val first = log.minOfOrNull { it.date }
        return (log.map { it.date } + dailies.filter { first == null || it < first }).mapTo(sortedSetOf()) { LocalDate.parse(it) }
    }

    /** Eine Serie läuft weiter, solange heute oder gestern gespielt wurde. */
    fun dayStreak(days: Set<LocalDate>, today: LocalDate): Streak {
        var best = 0; var run = 0; var last: LocalDate? = null
        for (d in days.sorted()) { run = if (last?.plusDays(1) == d) run + 1 else 1; best = maxOf(best, run); last = d }
        return Streak(if (last != null && last >= today.minusDays(1)) run else 0, best)
    }

    fun cleanStreak(log: List<Solved>): Streak {
        var best = 0; var run = 0
        for (g in log) { run = if (g.clean) run + 1 else 0; best = maxOf(best, run) }
        return Streak(run, best)
    }

    /** Tag mit den meisten Spielen, bei Gleichstand der jüngste. */
    fun busiest(log: List<Solved>): Pair<String, Int>? = log.groupingBy { it.date }.eachCount().entries.maxWithOrNull(compareBy({ it.value }, { it.key }))?.toPair()
}
