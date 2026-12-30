// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-FileCopyrightText: 2016-2021 Christopher Beckmann, Timm Lippert (Privacy Friendly Sudoku)
// SPDX-License-Identifier: GPL-3.0-or-later

package de.linuxundich.neunerlei.core

/** Brettgrößen. Namen wie im Original, weil QQWing sie verwendet. */
enum class GameType(val size: Int, val sectionHeight: Int, val sectionWidth: Int) {
    Unspecified(1, 1, 1),
    Default_6x6(6, 2, 3),
    Default_9x9(9, 3, 3),
    Default_12x12(12, 3, 4),
    Default_16x16(16, 4, 4);

    val cells: Int get() = size * size

    companion object {
        val playable = listOf(Default_6x6, Default_9x9, Default_12x12, Default_16x16)
        fun ofSize(size: Int) = playable.firstOrNull { it.size == size }
    }
}

enum class GameDifficulty {
    Unspecified, Easy, Moderate, Hard, Challenge;

    companion object {
        val playable = listOf(Easy, Moderate, Hard, Challenge)
    }
}
