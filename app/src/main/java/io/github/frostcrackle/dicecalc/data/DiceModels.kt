package io.github.frostcrackle.dicecalc.data

import java.util.UUID

data class DieFace(
    val value: Int,
    val weight: Int = 1
)

data class CustomDie(
    val id: String,
    val name: String,
    val faces: List<DieFace>,
    val pinned: Boolean = false
)

data class RollDetail(
    val label: String,
    val values: List<Int>,
    val statsId: String? = null,
    val statsName: String = label
) {
    val subtotal: Long get() = values.sumOf { it.toLong() }
}

data class RollResult(
    val expression: String,
    val total: Long,
    val details: List<RollDetail>,
    val isBoolean: Boolean = false
)

data class HistoryEntry(
    val expression: String,
    val total: Long,
    val timestamp: Long,
    val isBoolean: Boolean = false
)

fun newCustomDie(): CustomDie = CustomDie(
    id = UUID.randomUUID().toString(),
    name = "",
    faces = (1..6).map { DieFace(it, 1) }
)

fun validateCustomDie(die: CustomDie, allDice: List<CustomDie>): String? {
    val name = die.name.trim()
    if (name.isEmpty()) return "Give the die a name."
    if (name.length > 40) return "Keep the name under 40 characters."
    if (name.contains('{') || name.contains('}')) return "A name cannot contain { or }."
    if (looksLikeFaceList(name)) return "A name cannot be a list of numbers."
    if (allDice.any { it.id != die.id && it.name.equals(name, ignoreCase = true) }) {
        return "Another die already uses that name."
    }
    if (die.faces.isEmpty()) return "Add at least one face."
    if (die.faces.size > 1000) return "A die can have at most 1000 faces."
    if (die.faces.any { it.weight < 1 }) return "Every weight must be at least 1."
    if (die.faces.sumOf { it.weight.toLong() } > 1_000_000L) {
        return "The total weight is too large."
    }
    return null
}

private fun looksLikeFaceList(text: String): Boolean {
    val parts = text.split(',')
    return parts.isNotEmpty() && parts.all { it.trim().toIntOrNull() != null }
}
