// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package de.linuxundich.neunerlei.core

/** Hält Vorgabenmuster fern, die ein Hakenkreuz ergeben oder ihm nahekommen. */
object Patterns {
    /** Schablonen mit 5, 7 und 9 Feldern Kantenlänge, jeweils in beiden Drehrichtungen. */
    private val templates: List<Pair<Int, BooleanArray>> = listOf(5, 7, 9).flatMap { s ->
        val m = s / 2
        val right = BooleanArray(s * s) { i ->
            val r = i / s; val c = i % s
            r == m || c == m || (r == 0 && c > m) || (c == s - 1 && r > m) || (r == s - 1 && c < m) || (c == 0 && r < m)
        }
        listOf(s to right, s to BooleanArray(s * s) { right[it / s * s + s - 1 - it % s] })
    }

    fun acceptable(type: GameType, level: IntArray) = !quarterTurn(type.size, level) && !hookedCross(type.size, level)

    /** Vierteldrehung bildet das Muster auf sich selbst ab, der Nährboden für solche Figuren. */
    fun quarterTurn(n: Int, level: IntArray) =
        level.indices.all { (level[it] > 0) == (level[it % n * n + n - 1 - it / n] > 0) }

    /** Sucht die Figur überall auf dem Brett, aus Vorgaben wie aus Lücken; bis zu acht Prozent dürfen abweichen. */
    fun hookedCross(n: Int, level: IntArray): Boolean = templates.any { (s, shape) ->
        val allowed = s * s * 8 / 100
        s <= n && (0..n - s).any { top -> (0..n - s).any { left ->
            val hits = shape.indices.count { (level[(top + it / s) * n + left + it % s] > 0) == shape[it] }
            hits >= shape.size - allowed || hits <= allowed
        } }
    }
}
