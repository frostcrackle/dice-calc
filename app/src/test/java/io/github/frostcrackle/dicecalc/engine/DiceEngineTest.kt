package io.github.frostcrackle.dicecalc.engine

import io.github.frostcrackle.dicecalc.data.CustomDie
import io.github.frostcrackle.dicecalc.data.DieFace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class DiceEngineTest {

    @Test
    fun standardExpressionStaysInRange() {
        repeat(200) {
            val result = DiceEngine.roll("d6 + d4 + d100", emptyList(), Random(it.toLong()))
            assertTrue("total was ${result.total}", result.total in 3L..110L)
            assertEquals(3, result.details.size)
        }
    }

    @Test
    fun percentDieIsOneToOneHundred() {
        repeat(100) {
            val result = DiceEngine.roll("d%", emptyList(), Random(it.toLong()))
            assertTrue(result.total in 1L..100L)
        }
    }

    @Test
    fun arithmeticPrecedenceAndParentheses() {
        assertEquals(20L, DiceEngine.roll("(2+3)*4", emptyList()).total)

        val result = DiceEngine.roll("2d6 + 3 * 2", emptyList(), Random(7L))
        assertEquals(result.details.first().subtotal + 6, result.total)
    }

    @Test
    fun inlineCustomFaces() {
        repeat(50) {
            val result = DiceEngine.roll("d{1,1,2}", emptyList(), Random(it.toLong()))
            assertTrue(result.total == 1L || result.total == 2L)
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
            if (total == 1L) ones++
            if (total == 6L) sixes++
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
        assertEquals(result.details.single().values.sumOf { it.toLong() }, result.total)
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
        assertEquals(110L, result.total)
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
        assertEquals(1L, parsed.rollWithRaw(listOf(intArrayOf(1))).total)
        assertEquals(1L, parsed.rollWithRaw(listOf(intArrayOf(3))).total)
        assertEquals(6L, parsed.rollWithRaw(listOf(intArrayOf(4))).total)
    }

    @Test
    fun exponentiationWorksWithBothOperators() {
        assertEquals(8L, DiceEngine.roll("2^3", emptyList()).total)
        assertEquals(8L, DiceEngine.roll("2**3", emptyList()).total)
        assertEquals(512L, DiceEngine.roll("2^3^2", emptyList()).total)
        assertEquals(-4L, DiceEngine.roll("-2^2", emptyList()).total)

        val parsed = DiceEngine.parse("d4 ^ 2", emptyList())
        val result = parsed.rollWithRaw(listOf(intArrayOf(4)))
        assertEquals(16L, result.total)
    }

    @Test
    fun comparisonsReturnBooleans() {
        val gt = DiceEngine.parse("d6 > 3", emptyList())
        val trueResult = gt.rollWithRaw(listOf(intArrayOf(4)))
        assertTrue(trueResult.isBoolean)
        assertEquals(1L, trueResult.total)
        assertEquals(0L, gt.rollWithRaw(listOf(intArrayOf(3))).total)

        assertTrue(DiceEngine.parse("d6 >= 3", emptyList())
            .rollWithRaw(listOf(intArrayOf(3))).total == 1L)
        assertTrue(DiceEngine.parse("d6 <= 3", emptyList())
            .rollWithRaw(listOf(intArrayOf(3))).total == 1L)
        assertTrue(DiceEngine.parse("d6 = 3", emptyList())
            .rollWithRaw(listOf(intArrayOf(3))).total == 1L)
        assertTrue(DiceEngine.parse("d6 == 3", emptyList())
            .rollWithRaw(listOf(intArrayOf(3))).total == 1L)
        assertTrue(DiceEngine.parse("d6 < 3", emptyList())
            .rollWithRaw(listOf(intArrayOf(2))).total == 1L)
        assertTrue(DiceEngine.parse("d6 != 3", emptyList())
            .rollWithRaw(listOf(intArrayOf(2))).total == 1L)
    }

    @Test
    fun negativeExponentIsRejected() {
        assertThrows(DiceParseException::class.java) {
            DiceEngine.roll("2^-1", emptyList())
        }
    }
}
