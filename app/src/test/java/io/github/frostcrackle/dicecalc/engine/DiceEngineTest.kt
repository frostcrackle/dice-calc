package io.github.frostcrackle.dicecalc.engine

import io.github.frostcrackle.dicecalc.data.CustomDie
import io.github.frostcrackle.dicecalc.data.DieFace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class DiceEngineTest {

    private fun assertClose(expected: Double, actual: Double) {
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun standardExpressionStaysInRange() {
        repeat(200) {
            val result = DiceEngine.roll("d6 + d4 + d100", emptyList(), Random(it.toLong()))
            assertTrue("total was ${result.total}", result.total in 3.0..110.0)
            assertEquals(3, result.details.size)
        }
    }

    @Test
    fun percentDieIsOneToOneHundred() {
        repeat(100) {
            val result = DiceEngine.roll("d%", emptyList(), Random(it.toLong()))
            assertTrue(result.total in 1.0..100.0)
        }
    }

    @Test
    fun arithmeticPrecedenceAndParentheses() {
        assertClose(20.0, DiceEngine.roll("(2+3)*4", emptyList()).total)

        val result = DiceEngine.roll("2d6 + 3 * 2", emptyList(), Random(7L))
        assertClose(result.details.first().subtotal.toDouble() + 6, result.total)
    }

    @Test
    fun divisionKeepsDecimals() {
        val parsed = DiceEngine.parse("d100 / 5", emptyList())
        val result = parsed.rollWithRaw(listOf(intArrayOf(42)))
        assertClose(8.4, result.total)
    }

    @Test
    fun decimalLiteralsWork() {
        assertClose(6.0, DiceEngine.roll("1.5 * 4", emptyList()).total)
        assertClose(2.75, DiceEngine.roll("2.5 + 0.25", emptyList()).total)
    }

    @Test
    fun inlineCustomFaces() {
        repeat(50) {
            val result = DiceEngine.roll("d{1,1,2}", emptyList(), Random(it.toLong()))
            assertTrue(result.total == 1.0 || result.total == 2.0)
        }
    }

    @Test
    fun namedDieAndWeights() {
        val loaded = CustomDie(
            id = "loaded",
            name = "Loaded",
            faces = listOf(DieFace(1, 9), DieFace(6, 1))
        )
        var ones = 0
        var sixes = 0
        repeat(1_000) {
            val total = DiceEngine.roll("1{Loaded}", listOf(loaded), Random(it.toLong())).total
            if (total == 1.0) ones++
            if (total == 6.0) sixes++
        }
        assertTrue("expected more ones than sixes", ones > sixes * 3)
    }

    @Test
    fun namedDieCanBeRolledMultipleTimes() {
        val coin = CustomDie(
            id = "coin",
            name = "Coin",
            faces = listOf(DieFace(-1, 1), DieFace(1, 1))
        )
        val result = DiceEngine.roll("10{Coin}", listOf(coin), Random(3L))
        assertEquals(10, result.details.single().values.size)
        assertClose(result.details.single().values.sumOf { it.toLong() }.toDouble(), result.total)
    }

    @Test
    fun unknownDieIsRejected() {
        assertThrows(DiceParseException::class.java) {
            DiceEngine.roll("1{Missing}", emptyList())
        }
    }

    @Test
    fun divisionByZeroIsRejected() {
        assertThrows(DiceParseException::class.java) {
            DiceEngine.roll("4 / 0", emptyList())
        }
    }

    @Test
    fun malformedExpressionIsRejected() {
        assertThrows(DiceParseException::class.java) {
            DiceEngine.roll("d6 +", emptyList())
        }
        assertThrows(DiceParseException::class.java) {
            DiceEngine.roll("", emptyList())
        }
    }

    @Test
    fun tooManyDiceAreRejected() {
        assertThrows(DiceParseException::class.java) {
            DiceEngine.roll("1001d6", emptyList())
        }
    }

    @Test
    fun parserRecordsSpecsForMixedDice() {
        val parsed = DiceEngine.parse("d6 + d4 + d100", emptyList())
        assertEquals(3, parsed.specs.size)
        assertEquals(1, parsed.specs[0].minValue)
        assertEquals(6, parsed.specs[0].maxValue)
        assertEquals(4, parsed.specs[1].maxValue)
        assertEquals(100, parsed.specs[2].maxValue)
    }

    @Test
    fun rawValuesAreUsedWithoutRerolling() {
        val parsed = DiceEngine.parse("d6 + d4 + d100", emptyList())
        val result = parsed.rollWithRaw(
            listOf(
                intArrayOf(6),
                intArrayOf(4),
                intArrayOf(100)
            )
        )
        assertClose(110.0, result.total)
        assertEquals(listOf(6, 4, 100), result.details.map { it.values.single() })
    }

    @Test
    fun rawValuesMapToWeightedFaces() {
        val loaded = CustomDie(
            id = "loaded",
            name = "Loaded",
            faces = listOf(DieFace(1, 3), DieFace(6, 1))
        )
        val parsed = DiceEngine.parse("1{Loaded}", listOf(loaded))
        assertClose(1.0, parsed.rollWithRaw(listOf(intArrayOf(1))).total)
        assertClose(1.0, parsed.rollWithRaw(listOf(intArrayOf(3))).total)
        assertClose(6.0, parsed.rollWithRaw(listOf(intArrayOf(4))).total)
    }

    @Test
    fun exponentiationWorksWithBothOperators() {
        assertClose(8.0, DiceEngine.roll("2^3", emptyList()).total)
        assertClose(8.0, DiceEngine.roll("2**3", emptyList()).total)
        assertClose(512.0, DiceEngine.roll("2^3^2", emptyList()).total)
        assertClose(-4.0, DiceEngine.roll("-2^2", emptyList()).total)
        assertClose(0.5, DiceEngine.roll("2^-1", emptyList()).total)

        val parsed = DiceEngine.parse("d4 ^ 2", emptyList())
        val result = parsed.rollWithRaw(listOf(intArrayOf(4)))
        assertClose(16.0, result.total)
    }

    @Test
    fun comparisonsReturnBooleans() {
        val gt = DiceEngine.parse("d6 > 3", emptyList())
        val trueResult = gt.rollWithRaw(listOf(intArrayOf(4)))
        assertTrue(trueResult.isBoolean)
        assertClose(1.0, trueResult.total)
        assertClose(0.0, gt.rollWithRaw(listOf(intArrayOf(3))).total)

        assertClose(
            1.0,
            DiceEngine.parse("d6 >= 3", emptyList())
                .rollWithRaw(listOf(intArrayOf(3))).total
        )
        assertClose(
            1.0,
            DiceEngine.parse("d6 <= 3", emptyList())
                .rollWithRaw(listOf(intArrayOf(3))).total
        )
        assertClose(
            1.0,
            DiceEngine.parse("d6 = 3", emptyList())
                .rollWithRaw(listOf(intArrayOf(3))).total
        )
        assertClose(
            1.0,
            DiceEngine.parse("d6 == 3", emptyList())
                .rollWithRaw(listOf(intArrayOf(3))).total
        )
        assertClose(
            1.0,
            DiceEngine.parse("d6 < 3", emptyList())
                .rollWithRaw(listOf(intArrayOf(2))).total
        )
        assertClose(
            1.0,
            DiceEngine.parse("d6 != 3", emptyList())
                .rollWithRaw(listOf(intArrayOf(2))).total
        )
    }
}
