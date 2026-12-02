package io.github.frostcrackle.dicecalc.engine

import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RandomOrgClientTest {
    private val client = RandomOrgClient()
    private val specs = listOf(
        DiceSpec(count = 1, minValue = 1, maxValue = 6, faces = null, label = "d6"),
        DiceSpec(count = 2, minValue = 1, maxValue = 4, faces = null, label = "2d4")
    )

    @Test
    fun requestUsesIntegerSequences() {
        val request = JSONObject(client.buildRequest("test-key", specs))
        assertEquals("2.0", request.getString("jsonrpc"))
        assertEquals("generateIntegerSequences", request.getString("method"))

        val params = request.getJSONObject("params")
        assertEquals("test-key", params.getString("apiKey"))
        assertEquals(2, params.getInt("n"))
        assertTrue(params.getBoolean("replacement"))

        val lengths = params.getJSONArray("length")
        assertEquals(1, lengths.getInt(0))
        assertEquals(2, lengths.getInt(1))

        val minimums = params.getJSONArray("min")
        assertEquals(1, minimums.getInt(0))
        assertEquals(1, minimums.getInt(1))

        val maximums = params.getJSONArray("max")
        assertEquals(6, maximums.getInt(0))
        assertEquals(4, maximums.getInt(1))
    }

    @Test
    fun parsesReturnedSequences() {
        val body = """
            {
              "jsonrpc": "2.0",
              "result": {
                "random": {
                  "data": [[3], [1, 4]],
                  "completionTime": "2026-01-01 00:00:00Z"
                },
                "bitsUsed": 10,
                "bitsLeft": 100,
                "requestsLeft": 10,
                "advisoryDelay": 0
              },
              "id": 1
            }
        """.trimIndent()

        val values = client.parseResponse(body, specs)
        assertArrayEquals(intArrayOf(3), values[0])
        assertArrayEquals(intArrayOf(1, 4), values[1])
    }

    @Test
    fun surfacesApiErrors() {
        val body = """
            {
              "jsonrpc": "2.0",
              "error": {"code": 300, "message": "The API key is not valid."},
              "id": 1
            }
        """.trimIndent()

        val error = assertThrows(RandomOrgException::class.java) {
            client.parseResponse(body, specs)
        }
        assertEquals("The API key is not valid.", error.message)
    }
}
