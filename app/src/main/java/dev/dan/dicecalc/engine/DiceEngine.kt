package dev.dan.dicecalc.engine

import dev.dan.dicecalc.data.CustomDie
import dev.dan.dicecalc.data.DieFace
import dev.dan.dicecalc.data.RollDetail
import dev.dan.dicecalc.data.RollResult
import kotlin.random.Random

class DiceParseException(
    message: String,
    val position: Int = -1
) : Exception(if (position >= 0) "$message (at character ${position + 1})" else message)

object DiceEngine {
    fun roll(
        expression: String,
        customDice: List<CustomDie>,
        random: Random = Random.Default
    ): RollResult {
        if (expression.length > 1000) throw DiceParseException("Expression is too long.")
        val byName = customDice.associateBy { it.name.trim().lowercase() }
        return Parser(expression, byName, random).parse()
    }
}

private class Parser(
    private val source: String,
    private val diceByName: Map<String, CustomDie>,
    private val random: Random
) {
    private var pos = 0
    private var rollCount = 0
    private val details = mutableListOf<RollDetail>()

    fun parse(): RollResult {
        val total = parseExpression()
        skipWhitespace()
        if (pos < source.length) {
            fail("Unexpected character '${source[pos]}'")
        }
        return RollResult(source.trim(), total, details.toList())
    }

    private fun parseExpression(): Long {
        var value = parseTerm()
        while (true) {
            skipWhitespace()
            when (peek()) {
                '+' -> {
                    pos++
                    value = add(value, parseTerm())
                }
                '-' -> {
                    pos++
                    value = subtract(value, parseTerm())
                }
                else -> return value
            }
        }
    }

    private fun parseTerm(): Long {
        var value = parseFactor()
        while (true) {
            skipWhitespace()
            when (peek()) {
                '*' -> {
                    pos++
                    value = multiply(value, parseFactor())
                }
                '/' -> {
                    pos++
                    val divisor = parseFactor()
                    if (divisor == 0L) fail("Division by zero.")
                    value /= divisor
                }
                else -> return value
            }
        }
    }

    private fun parseFactor(): Long {
        skipWhitespace()
        val c = peek() ?: fail("Expected a number or a die.")
        return when {
            c == '+' -> {
                pos++
                parseFactor()
            }
            c == '-' -> {
                pos++
                -parseFactor()
            }
            c == '(' -> {
                pos++
                val value = parseExpression()
                skipWhitespace()
                expect(')')
                value
            }
            c.isDigit() -> parseNumberOrDie()
            c == 'd' || c == 'D' -> parseDice(count = 1)
            c == '{' -> parseBracedDie(count = 1)
            else -> fail("Unexpected character '$c'")
        }
    }

    private fun parseNumberOrDie(): Long {
        val count = parseUnsignedInt()
        skipWhitespace()
        return when (peek()) {
            'd', 'D' -> parseDice(count)
            '{' -> parseBracedDie(count)
            else -> count.toLong()
        }
    }

    private fun parseDice(count: Int): Long {
        expectD()
        skipWhitespace()
        val c = peek() ?: fail("Expected sides after 'd'.")
        return when {
            c == '%' -> {
                pos++
                rollUniform(count, 100, percentLabel(count))
            }
            c == '{' -> {
                val content = readBracedContent()
                val faces = parseFaceList(content)
                if (faces == null) {
                    rollNamed(count, content)
                } else {
                    rollFaces(count, faces, diceLabel(count, content))
                }
            }
            c.isDigit() -> {
                val sides = parseUnsignedInt()
                if (sides < 1) fail("A die needs at least one side.")
                if (sides > 1_000_000) fail("A die can have at most 1,000,000 sides.")
                rollUniform(count, sides, diceLabel(count, sides.toString()))
            }
            else -> fail("Expected sides after 'd'.")
        }
    }

    private fun parseBracedDie(count: Int): Long {
        val content = readBracedContent()
        val faces = parseFaceList(content)
        return if (faces == null) {
            rollNamed(count, content)
        } else {
            rollFaces(count, faces, diceLabel(count, content))
        }
    }

    private fun parseFaceList(content: String): List<DieFace>? {
        val parts = content.split(',')
        if (parts.isEmpty()) return null
        val faces = mutableListOf<DieFace>()
        for (part in parts) {
            val value = part.trim().toIntOrNull() ?: return null
            faces.add(DieFace(value, 1))
        }
        return faces
    }

    private fun rollUniform(count: Int, sides: Int, label: String): Long {
        checkRollCount(count)
        val values = ArrayList<Int>(count)
        repeat(count) {
            values.add(random.nextInt(1, sides + 1))
        }
        details.add(RollDetail(label, values))
        return values.sumOf { it.toLong() }
    }

    private fun rollFaces(count: Int, faces: List<DieFace>, label: String): Long {
        checkRollCount(count)
        val values = ArrayList<Int>(count)
        repeat(count) {
            values.add(rollFace(faces))
        }
        details.add(RollDetail(label, values))
        return values.sumOf { it.toLong() }
    }

    private fun rollNamed(count: Int, name: String): Long {
        val cleanName = name.trim()
        val die = diceByName[cleanName.lowercase()]
            ?: fail("Unknown die \"$cleanName\".")
        val label = if (count == 1) die.name else "$count× ${die.name}"
        return rollFaces(count, die.faces, label)
    }

    private fun rollFace(faces: List<DieFace>): Int {
        if (faces.isEmpty()) fail("A die has no faces.")
        val totalWeight = faces.sumOf { it.weight.toLong() }
        if (totalWeight <= 0L) fail("A die has no weight.")
        var pick = random.nextLong(totalWeight)
        for (face in faces) {
            if (pick < face.weight) return face.value
            pick -= face.weight
        }
        return faces.last().value
    }

    private fun checkRollCount(count: Int) {
        if (count < 1) fail("The number of dice must be at least 1.")
        if (count > 1000) fail("At most 1000 dice can be rolled at once.")
        rollCount += count
        if (rollCount > 10_000) fail("At most 10,000 dice can be rolled in one expression.")
    }

    private fun parseUnsignedInt(): Int {
        skipWhitespace()
        val start = pos
        while (pos < source.length && source[pos].isDigit()) pos++
        if (start == pos) fail("Expected a number.")
        val value = source.substring(start, pos).toLongOrNull() ?: fail("That number is too large.")
        if (value > Int.MAX_VALUE) fail("That number is too large.")
        return value.toInt()
    }

    private fun readBracedContent(): String {
        skipWhitespace()
        expect('{')
        val start = pos
        while (pos < source.length && source[pos] != '}') pos++
        if (pos >= source.length) fail("Missing '}'.")
        val content = source.substring(start, pos).trim()
        pos++
        if (content.isEmpty()) fail("A die needs a name or faces.")
        return content
    }

    private fun diceLabel(count: Int, sides: String): String {
        return if (count == 1) "d$sides" else "${count}d$sides"
    }

    private fun percentLabel(count: Int): String {
        return if (count == 1) "d%" else "${count}d%"
    }

    private fun expectD() {
        val c = peek()
        if (c != 'd' && c != 'D') fail("Expected 'd'.")
        pos++
    }

    private fun expect(c: Char) {
        skipWhitespace()
        if (peek() != c) fail("Expected '$c'.")
        pos++
    }

    private fun peek(): Char? = if (pos < source.length) source[pos] else null

    private fun skipWhitespace() {
        while (pos < source.length && source[pos].isWhitespace()) pos++
    }

    private fun add(a: Long, b: Long): Long = try {
        Math.addExact(a, b)
    } catch (e: ArithmeticException) {
        fail("The result is too large.")
    }

    private fun subtract(a: Long, b: Long): Long = try {
        Math.subtractExact(a, b)
    } catch (e: ArithmeticException) {
        fail("The result is too large.")
    }

    private fun multiply(a: Long, b: Long): Long = try {
        Math.multiplyExact(a, b)
    } catch (e: ArithmeticException) {
        fail("The result is too large.")
    }

    private fun fail(message: String): Nothing {
        throw DiceParseException(message, pos)
    }
}
