// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

import de.linuxundich.neunerlei.core.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class RecordsTest {
    private data class G(override val time: Int, override val date: String, override val previous: Int? = null, override val hints: Int = 0, override val size: Int = 9, override val difficulty: String = "Hard") : Solved

    private val log = listOf(
        G(900, "2026-12-28", 1000), G(500, "2026-12-29", 900, hints = 1), G(950, "2026-12-30", 900), G(900, "2026-12-30", 900), G(800, "2026-12-31", 900), G(60, "2026-12-31", null, size = 6),
    )

    @Test fun records() {
        assertEquals(listOf(true, false, false, false, true, true), log.map { it.record })
        assertEquals(60, Records.latest(log)!!.time)
        assertNull(Records.latest(emptyList()))
    }

    @Test fun rankingKeepsOldBestTimeWithoutDate() {
        val r = Records.ranking(Records.clean(log, 9, "Hard"), 800)
        assertEquals(listOf(800, 900, 900, 950, 1000), r.map { it.time })
        assertEquals(listOf("2026-12-31", "2026-12-28", "2026-12-30", "2026-12-30", null), r.map { it.date })
        assertEquals(listOf(Ranked(700, null)), Records.ranking(emptyList(), 700))
        assertEquals(emptyList<Ranked>(), Records.ranking(emptyList(), null))
    }

    @Test fun dayStreaks() {
        fun s(today: String, vararg d: String) = Records.dayStreak(d.map(LocalDate::parse).toSet(), LocalDate.parse(today))
        assertEquals(Streak(0, 0), s("2026-12-31"))
        assertEquals(Streak(2, 3), s("2027-01-01", "2026-12-20", "2026-12-21", "2026-12-22", "2026-12-31", "2027-01-01"))
        assertEquals("gestern gespielt, heute noch nicht", Streak(2, 2), s("2027-01-01", "2026-12-30", "2026-12-31"))
        assertEquals(Streak(0, 2), s("2027-01-02", "2026-12-30", "2026-12-31"))
    }

    @Test fun daysUseDailiesOnlyBeforeTheLog() {
        val days = Records.days(log, listOf("2026-12-26", "2026-12-27", "2027-01-05"))
        assertEquals(6, days.size)
        assertEquals(LocalDate.parse("2026-12-26"), days.first())
        assertEquals(1, Records.days(emptyList(), listOf("2026-12-26")).size)
    }

    @Test fun cleanStreakAndBusiestDay() {
        assertEquals(Streak(4, 4), Records.cleanStreak(log))
        assertEquals(Streak(0, 1), Records.cleanStreak(log.take(2)))
        assertEquals("2026-12-31" to 2, Records.busiest(log))
        assertNull(Records.busiest(emptyList()))
    }
}
