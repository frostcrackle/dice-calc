package io.github.frostcrackle.dicecalc.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class DiceRepository(context: Context) {
    private val prefs = context.getSharedPreferences("dice_calc", Context.MODE_PRIVATE)

    fun loadDice(): List<CustomDie> {
        val raw = prefs.getString(KEY_DICE, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val name = item.optString("name").trim()
                    val facesArray = item.optJSONArray("faces") ?: JSONArray()
                    val faces = buildList {
                        for (j in 0 until facesArray.length()) {
                            val face = facesArray.optJSONObject(j) ?: continue
                            add(
                                DieFace(
                                    value = face.optInt("value", 0),
                                    weight = face.optInt("weight", 1).coerceAtLeast(1)
                                )
                            )
                        }
                    }
                    if (name.isNotEmpty() && faces.isNotEmpty()) {
                        add(
                            CustomDie(
                                id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                                name = name,
                                faces = faces,
                                pinned = item.optBoolean("pinned", false)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveDice(dice: List<CustomDie>) {
        val array = JSONArray()
        dice.forEach { die ->
            val faces = JSONArray()
            die.faces.forEach { face ->
                faces.put(
                    JSONObject()
                        .put("value", face.value)
                        .put("weight", face.weight)
                )
            }
            array.put(
                JSONObject()
                    .put("id", die.id)
                    .put("name", die.name)
                    .put("pinned", die.pinned)
                    .put("faces", faces)
            )
        }
        prefs.edit().putString(KEY_DICE, array.toString()).apply()
    }

    fun loadHistory(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val expression = item.optString("expression")
                    if (expression.isNotBlank()) {
                        add(
                            HistoryEntry(
                                expression = expression,
                                total = item.optDouble("total", 0.0),
                                timestamp = item.optLong("timestamp", 0L),
                                isBoolean = item.optBoolean("isBoolean", false)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(history: List<HistoryEntry>) {
        val array = JSONArray()
        history.forEach { entry ->
            array.put(
                JSONObject()
                    .put("expression", entry.expression)
                    .put("total", entry.total)
                    .put("timestamp", entry.timestamp)
                    .put("isBoolean", entry.isBoolean)
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun loadStats(): List<StatsEntry> {
        val raw = prefs.getString(KEY_STATS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    val name = item.optString("name")
                    if (id.isBlank() || name.isBlank()) continue
                    val countsObject = item.optJSONObject("counts") ?: JSONObject()
                    val counts = mutableMapOf<Int, Long>()
                    val keys = countsObject.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val value = key.toIntOrNull() ?: continue
                        counts[value] = countsObject.optLong(key, 0L)
                    }
                    if (counts.isNotEmpty()) {
                        add(StatsEntry(id, name, counts.toSortedMap()))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveStats(stats: List<StatsEntry>) {
        val array = JSONArray()
        stats.forEach { entry ->
            val counts = JSONObject()
            entry.counts.forEach { (value, count) ->
                counts.put(value.toString(), count)
            }
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("name", entry.name)
                    .put("counts", counts)
            )
        }
        prefs.edit().putString(KEY_STATS, array.toString()).apply()
    }

    fun clearStats() {
        prefs.edit().remove(KEY_STATS).apply()
    }

    private companion object {
        const val KEY_DICE = "custom_dice"
        const val KEY_HISTORY = "history"
        const val KEY_STATS = "roll_stats"
    }
}
