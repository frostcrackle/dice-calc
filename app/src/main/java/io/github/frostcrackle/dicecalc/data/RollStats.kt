package io.github.frostcrackle.dicecalc.data

data class StatsEntry(
    val id: String,
    val name: String,
    val counts: Map<Int, Long>
) {
    val total: Long get() = counts.values.sum()
    val isStandard: Boolean get() = id.startsWith("std:")
    val isCustom: Boolean get() = id.startsWith("custom:")
    val isInline: Boolean get() = id.startsWith("faces:")

    fun percent(value: Int): Double {
        if (total == 0L) return 0.0
        return (counts[value] ?: 0L) * 100.0 / total
    }
}

fun recordStats(current: List<StatsEntry>, details: List<RollDetail>): List<StatsEntry> {
    if (details.none { it.statsId != null }) return current
    val byId = current.associateBy { it.id }.toMutableMap()

    details.forEach { detail ->
        val id = detail.statsId ?: return@forEach
        val existing = byId[id]
        val counts = existing?.counts?.toMutableMap() ?: mutableMapOf()
        detail.values.forEach { value ->
            counts[value] = (counts[value] ?: 0L) + 1L
        }
        byId[id] = StatsEntry(
            id = id,
            name = detail.statsName,
            counts = counts.toSortedMap()
        )
    }

    return byId.values.sortedWith(
        compareBy<StatsEntry>(
            { if (it.isStandard) 0 else if (it.isCustom) 1 else 2 },
            {
                if (it.isStandard) {
                    it.id.removePrefix("std:").toIntOrNull() ?: Int.MAX_VALUE
                } else {
                    0
                }
            },
            { it.name.lowercase() }
        )
    )
}
