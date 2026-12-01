package dev.dan.dicecalc.data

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
                                faces = faces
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
                                total = item.optLong("total", 0L),
                                timestamp = item.optLong("timestamp", 0L)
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
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private companion object {
        const val KEY_DICE = "custom_dice"
        const val KEY_HISTORY = "history"
    }
}
