package io.github.frostcrackle.dicecalc.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class RandomOrgException(
    message: String,
    val networkProblem: Boolean = false
) : Exception(message)

class RandomOrgClient {
    suspend fun generate(apiKey: String, specs: List<DiceSpec>): List<IntArray> {
        if (apiKey.isBlank()) throw RandomOrgException("No Random.org API key is configured.")
        if (specs.isEmpty()) return emptyList()
        if (specs.size > 1000) {
            throw RandomOrgException("This expression has too many dice groups for Random.org (max 1000).")
        }
        val totalValues = specs.sumOf { it.count.toLong() }
        if (totalValues > 10_000L) {
            throw RandomOrgException("This expression has too many dice for Random.org (max 10,000).")
        }

        return withContext(Dispatchers.IO) {
            val body = post(buildRequest(apiKey, specs))
            parseResponse(body, specs)
        }
    }

    internal fun buildRequest(apiKey: String, specs: List<DiceSpec>): String {
        val lengths = JSONArray()
        val minimums = JSONArray()
        val maximums = JSONArray()
        specs.forEach { spec ->
            lengths.put(spec.count)
            minimums.put(spec.minValue)
            maximums.put(spec.maxValue)
        }

        val params = JSONObject()
            .put("apiKey", apiKey.trim())
            .put("n", specs.size)
            .put("length", lengths)
            .put("min", minimums)
            .put("max", maximums)
            .put("replacement", true)
            .put("base", 10)

        return JSONObject()
            .put("jsonrpc", "2.0")
            .put("method", "generateIntegerSequences")
            .put("params", params)
            .put("id", 1)
            .toString()
    }

    private fun post(payload: String): String {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "DiceCalc/0.2")
            }
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val message = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()
                throw RandomOrgException(message?.takeIf { it.isNotBlank() } ?: "Random.org returned HTTP $code.")
            }
            return body
        } catch (e: RandomOrgException) {
            throw e
        } catch (e: IOException) {
            throw RandomOrgException(
                "Could not reach Random.org: ${e.message ?: "network error"}.",
                networkProblem = true
            )
        } catch (e: SecurityException) {
            throw RandomOrgException(
                "Network access is disabled for Dice Calc.",
                networkProblem = true
            )
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parseResponse(body: String, specs: List<DiceSpec>): List<IntArray> {
        val root = try {
            JSONObject(body)
        } catch (e: Exception) {
            throw RandomOrgException("Random.org returned an unreadable response.")
        }

        root.optJSONObject("error")?.let { error ->
            val message = error.optString("message").ifBlank { "Random.org rejected the request." }
            throw RandomOrgException(message)
        }

        val data = root.optJSONObject("result")
            ?.optJSONObject("random")
            ?.optJSONArray("data")
            ?: throw RandomOrgException("Random.org returned no random values.")

        if (data.length() != specs.size) {
            throw RandomOrgException("Random.org returned the wrong number of dice groups.")
        }

        return List(specs.size) { index ->
            val sequence = data.optJSONArray(index)
                ?: throw RandomOrgException("Random.org returned an incomplete response.")
            if (sequence.length() != specs[index].count) {
                throw RandomOrgException("Random.org returned the wrong number of dice.")
            }
            IntArray(sequence.length()) { item -> sequence.getInt(item) }
        }
    }

    private companion object {
        const val ENDPOINT = "https://api.random.org/json-rpc/4/invoke"
    }
}
