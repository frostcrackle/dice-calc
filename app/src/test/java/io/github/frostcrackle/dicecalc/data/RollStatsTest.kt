package io.github.frostcrackle.dicecalc.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RollStatsTest {
    @Test
    fun recordsStandardCustomAndInlineFaces() {
        val details = listOf(
            RollDetail("d6", listOf(6, 6, 2), "std:6", "d6"),
            RollDetail("2× Loaded", listOf(6, 1), "custom:loaded", "Loaded"),
            RollDetail("d{1,1,2}", listOf(1), "faces:1x1,1x1,2x1", "d{1,1,2}")
        )

        val stats = recordStats(emptyList(), details)
        assertEquals(3, stats.size)

        val d6 = stats.first { it.id == "std:6" }
        assertEquals(3L, d6.total)
        assertEquals(2L, d6.counts[6])
        assertEquals(1L, d6.counts[2])

        val loaded = stats.first { it.id == "custom:loaded" }
        assertEquals(2L, loaded.total)
        assertEquals(1L, loaded.counts[6])

        val inline = stats.first { it.id == "faces:1x1,1x1,2x1" }
        assertEquals(1L, inline.total)
    }

    @Test
    fun accumulatesAcrossRolls() {
        val first = recordStats(
            emptyList(),
            listOf(RollDetail("d6", listOf(6), "std:6", "d6"))
        )
        val second = recordStats(
            first,
            listOf(RollDetail("d6", listOf(6, 1), "std:6", "d6"))
        )
        assertEquals(3L, second.single().total)
        assertEquals(2L, second.single().counts[6])
    }
}
