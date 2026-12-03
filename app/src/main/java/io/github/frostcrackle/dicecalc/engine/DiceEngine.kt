package io.github.frostcrackle.dicecalc.engine

import io.github.frostcrackle.dicecalc.data.CustomDie
import io.github.frostcrackle.dicecalc.data.DieFace
import io.github.frostcrackle.dicecalc.data.RollDetail
import io.github.frostcrackle.dicecalc.data.RollResult
import java.util.Random

class DiceParseException(
    message: String,
    val position: Int = -1
) : Exception(if (position >= 0) "$message (at character ${position + 1})" else message)

data class DiceSpec(
    val count: Int,
    val minValue: Int,
    val maxValue: Int,
    val faces: List<DieFace>?,
    val label: String
) {
    fun materialize(raw: IntArray): IntArray {
        if (raw.size != count) {
            throw DiceParseException("The random source returned ${raw.size} values for $count dice.")
        }
        if (raw.any { it < minValue || it > maxValue }) {
            throw DiceParseException("The random source returned a value outside $minValue..$maxValue.")
        }
        if (faces == null) return raw.copyOf()
        return IntArray(count) { index -> faceFor(raw[index]) }
    }

    private fun faceFor(pick: Int): Int {
        var remaining = pick
        for (face in faces.orEmpty()) {
            if (remaining <= face.weight) return face.value
            remaining -= face.weight
        }
        return faces.orEmpty().last().value
    }
}

class ParsedExpression internal constructor(
    val expression: String,
    val specs: List<DiceSpec>,
    private val root: Expr
) {
    fun rollLocal(random: Random): RollResult {
        val raw = specs.map { spec ->
            IntArray(spec.count) {
                random.nextInt(spec.maxValue - spec.minValue + 1) + spec.minValue
            }
        }
        return rollWithRaw(raw)
    }

    fun rollWithRaw(raw: List<IntArray>): RollResult {
        if (raw.size != specs.size) {
            throw DiceParseException("The random source returned the wrong number of dice groups.")
        }
        val actual = specs.mapIndexed { index, spec -> spec.materialize(raw[index]) }
        val context = EvalContext(actual)
        val total = root.eval(context)
        return RollResult(
            expression = expression,
            total = total,
            details = context.details.toList(),
            isBoolean = root.isBoolean
        )
    }
}

object DiceEngine {
    fun parse(expression: String, customDice: List<CustomDie>): ParsedExpression {
        if (expression.length > 1000) throw DiceParseException("Expression is too long.")
        val byName = customDice.associateBy { it.name.trim().lowercase() }
        return Parser(expression, byName).parse()
    }

    fun roll(
        expression: String,
        customDice: List<CustomDie>,
        random: Random = Random()
    ): RollResult = parse(expression, customDice).rollLocal(random)
}

internal sealed interface Expr {
    fun eval(context: EvalContext): Double
    val isBoolean: Boolean get() = false
}

internal class EvalContext(val values: List<IntArray>) {
    val details = mutableListOf<RollDetail>()
}

private class Literal(private val value: Double) : Expr {
    override fun eval(context: EvalContext): Double = value
}

private class Negate(private val child: Expr) : Expr {
    override fun eval(context: EvalContext): Double = -child.eval(context)
}

private enum class Op {
    ADD, SUB, MUL, DIV, POW,
    GT, GE, LT, LE, EQ, NE
}

private class Binary(
    private val op: Op,
    private val left: Expr,
    private val right: Expr
) : Expr {
    override val isBoolean: Boolean
        get() = op == Op.GT || op == Op.GE || op == Op.LT || op == Op.LE || op == Op.EQ || op == Op.NE

    override fun eval(context: EvalContext): Double {
        val a = left.eval(context)
        val b = right.eval(context)
        return when (op) {
            Op.ADD -> finite(a + b)
            Op.SUB -> finite(a - b)
            Op.MUL -> finite(a * b)
            Op.DIV -> {
                if (b == 0.0) throw DiceParseException("Division by zero.")
                finite(a / b)
            }
            Op.POW -> {
                val result = Math.pow(a, b)
                if (result.isNaN()) {
                    throw DiceParseException("The result is not a number.")
                }
                finite(result)
            }
            Op.GT -> if (a > b) 1.0 else 0.0
            Op.GE -> if (a >= b) 1.0 else 0.0
            Op.LT -> if (a < b) 1.0 else 0.0
            Op.LE -> if (a <= b) 1.0 else 0.0
            Op.EQ -> if (a == b) 1.0 else 0.0
            Op.NE -> if (a != b) 1.0 else 0.0
        }
    }

    private fun finite(value: Double): Double {
        if (!value.isFinite()) throw DiceParseException("The result is too large.")
        return value
    }
}

private class DiceNode(
    private val specIndex: Int,
    private val label: String,
    private val statsId: String?,
    private val statsName: String
) : Expr {
    override fun eval(context: EvalContext): Double {
        val values = context.values[specIndex]
        context.details.add(RollDetail(label, values.toList(), statsId, statsName))
        return values.sumOf { it.toLong() }.toDouble()
    }
}

private class Parser(
    private val source: String,
    private val diceByName: Map<String, CustomDie>
) {
    private var pos = 0
    private var rollCount = 0
    private val specs = mutableListOf<DiceSpec>()

    fun parse(): ParsedExpression {
        val root = parseExpression()
        skipWhitespace()
        if (pos < source.length) {
            fail("Unexpected character '${source[pos]}'")
        }
        return ParsedExpression(source.trim(), specs.toList(), root)
    }

    private fun parseExpression(): Expr = parseComparison()

    private fun parseComparison(): Expr {
        val left = parseAdditive()
        val op = parseComparisonOperator() ?: return left
        return Binary(op, left, parseAdditive())
    }

    private fun parseComparisonOperator(): Op? {
        skipWhitespace()
        return when (peek()) {
            '>' -> {
                pos++
                if (peek() == '=') {
                    pos++
                    Op.GE
                } else {
                    Op.GT
                }
            }
            '<' -> {
                pos++
                if (peek() == '=') {
                    pos++
                    Op.LE
                } else {
                    Op.LT
                }
            }
            '=' -> {
                pos++
                if (peek() == '=') pos++
                Op.EQ
            }
            '!' -> {
                if (peekAt(1) == '=') {
                    pos += 2
                    Op.NE
                } else {
                    null
                }
            }
            else -> null
        }
    }

    private fun parseAdditive(): Expr {
        var left = parseTerm()
        while (true) {
            skipWhitespace()
            when (peek()) {
                '+' -> {
                    pos++
                    left = Binary(Op.ADD, left, parseTerm())
                }
                '-' -> {
                    pos++
                    left = Binary(Op.SUB, left, parseTerm())
                }
                else -> return left
            }
        }
    }

    private fun parseTerm(): Expr {
        var left = parseUnary()
        while (true) {
            skipWhitespace()
            when (peek()) {
                '*' -> {
                    pos++
                    left = Binary(Op.MUL, left, parseUnary())
                }
                '/' -> {
                    pos++
                    left = Binary(Op.DIV, left, parseUnary())
                }
                else -> return left
            }
        }
    }

    private fun parseUnary(): Expr {
        skipWhitespace()
        return when (peek()) {
            '+' -> {
                pos++
                parseUnary()
            }
            '-' -> {
                pos++
                Negate(parseUnary())
            }
            else -> parsePower()
        }
    }

    private fun parsePower(): Expr {
        val base = parsePrimary()
        skipWhitespace()
        if (peek() == '^') {
            pos++
            return Binary(Op.POW, base, parseUnary())
        }
        if (peek() == '*' && peekAt(1) == '*') {
            pos += 2
            return Binary(Op.POW, base, parseUnary())
        }
        return base
    }

    private fun parsePrimary(): Expr {
        skipWhitespace()
        val c = peek() ?: fail("Expected a number or a die.")
        return when {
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

    private fun parseNumberOrDie(): Expr {
        val rawNumber = parseNumberLiteral()
        skipWhitespace()
        return when (peek()) {
            'd', 'D' -> parseDice(wholeNumber(rawNumber, "Dice count"))
            '{' -> parseBracedDie(wholeNumber(rawNumber, "Dice count"))
            else -> {
                val value = rawNumber.toDoubleOrNull() ?: fail("Invalid number.")
                if (!value.isFinite()) fail("That number is too large.")
                Literal(value)
            }
        }
    }

    private fun parseNumberLiteral(): String {
        val start = pos
        while (pos < source.length && source[pos].isDigit()) pos++
        if (pos < source.length && source[pos] == '.') {
            pos++
            val decimalStart = pos
            while (pos < source.length && source[pos].isDigit()) pos++
            if (decimalStart == pos) fail("Expected digits after the decimal point.")
        }
        if (start == pos) fail("Expected a number.")
        return source.substring(start, pos)
    }

    private fun wholeNumber(text: String, label: String): Int {
        val value = text.toDoubleOrNull() ?: fail("Invalid number.")
        if (!value.isFinite() || value % 1.0 != 0.0) {
            fail("$label must be a whole number.")
        }
        if (value < 1.0 || value > Int.MAX_VALUE.toDouble()) {
            fail("$label is out of range.")
        }
        return value.toInt()
    }

    private fun parseDice(count: Int): Expr {
        expectD()
        skipWhitespace()
        val c = peek() ?: fail("Expected sides after 'd'.")
        return when {
            c == '%' -> {
                pos++
                makeStandard(count, 100, percentLabel(count))
            }
            c == '{' -> {
                val content = readBracedContent()
                val faces = parseFaceList(content)
                if (faces == null) {
                    namedDice(count, content)
                } else {
                    makeFaces(
                        count = count,
                        faces = faces,
                        label = diceLabel(count, content),
                        statsId = inlineStatsId(faces),
                        statsName = "d{$content}"
                    )
                }
            }
            c.isDigit() -> {
                val sides = parseUnsignedInt()
                if (sides < 1) fail("A die needs at least one side.")
                if (sides > 1_000_000) fail("A die can have at most 1,000,000 sides.")
                makeStandard(count, sides, diceLabel(count, sides.toString()))
            }
            else -> fail("Expected sides after 'd'.")
        }
    }

    private fun parseBracedDie(count: Int): Expr {
        val content = readBracedContent()
        val faces = parseFaceList(content)
        return if (faces == null) {
            namedDice(count, content)
        } else {
            makeFaces(
                count = count,
                faces = faces,
                label = diceLabel(count, content),
                statsId = inlineStatsId(faces),
                statsName = "d{$content}"
            )
        }
    }

    private fun namedDice(count: Int, name: String): Expr {
        val cleanName = name.trim()
        val die = diceByName[cleanName.lowercase()]
            ?: fail("Unknown die \"$cleanName\".")
        val label = if (count == 1) die.name else "$count× ${die.name}"
        return makeFaces(
            count = count,
            faces = die.faces,
            label = label,
            statsId = "custom:${die.id}",
            statsName = die.name
        )
    }

    private fun makeStandard(count: Int, sides: Int, label: String): Expr {
        checkRollCount(count)
        val index = specs.size
        specs.add(DiceSpec(count, 1, sides, null, label))
        return DiceNode(index, label, "std:$sides", "d$sides")
    }

    private fun makeFaces(
        count: Int,
        faces: List<DieFace>,
        label: String,
        statsId: String?,
        statsName: String
    ): Expr {
        checkRollCount(count)
        if (faces.isEmpty()) fail("A die needs at least one face.")
        val totalWeight = faces.sumOf { it.weight.toLong() }
        if (totalWeight <= 0L) fail("A die needs a positive weight.")
        if (totalWeight > 1_000_000_000L) fail("The face weights are too large.")
        val index = specs.size
        specs.add(DiceSpec(count, 1, totalWeight.toInt(), faces, label))
        return DiceNode(index, label, statsId, statsName)
    }

    private fun inlineStatsId(faces: List<DieFace>): String {
        return "faces:" + faces.joinToString(",") { "${it.value}x${it.weight}" }
    }

    private fun checkRollCount(count: Int) {
        if (count < 1) fail("The number of dice must be at least 1.")
        if (count > 1000) fail("At most 1000 dice can be rolled at once.")
        rollCount += count
        if (rollCount > 10_000) fail("At most 10,000 dice can be rolled in one expression.")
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

    private fun peekAt(offset: Int): Char? {
        val index = pos + offset
        return if (index < source.length) source[index] else null
    }

    private fun skipWhitespace() {
        while (pos < source.length && source[pos].isWhitespace()) pos++
    }

    private fun fail(message: String): Nothing {
        throw DiceParseException(message, pos)
    }
}
