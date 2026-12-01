package dev.dan.dicecalc.engine

import dev.dan.dicecalc.data.CustomDie
import dev.dan.dicecalc.data.DieFace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DiceEngineTest {

    @Test
    fun standardExpressionStaysInRange() {
        repeat(200) {
            val result = DiceEngine.roll("d6 + d4 + d100", emptyList(), Random(it))
            assertTrue("total was ${result.total}", result.total in 3L..110L)
            assertEquals(3, result.details.size)
        }
    }

    @Test
    fun percentDieIsOneToOneHundred() {
        repeat(100) {
            val result = DiceEngine.roll("d%", emptyList(), Random(it))
            assertTrue(result.total in 1L..100L)
        }
    }

    @Test
    fun arithmeticPrecedenceAndParentheses() {
        assertEquals(20L, DiceEngine.roll("(2+3)*4", emptyList()).total)

        val result = DiceEngine.roll("2d6 + 3 * 2", emptyList(), Random(7))
        assertEquals(result.details.first().subtotal + 6, result.total)
    }

    @Test
    fun inlineCustomFaces() {
        repeat(50) {
            val result = DiceEngine.roll("d{1,1,2}", emptyList(), Random(it))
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
            val total = DiceEngine.roll("1{Loaded}", listOf(loaded), Random(it)).total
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
        val result = DiceEngine.roll("10{Coin}", listOf(coin), Random(3))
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
}
