package dev.dan.dicecalc

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import dev.dan.dicecalc.data.CustomDie
import dev.dan.dicecalc.data.DiceRepository
import dev.dan.dicecalc.data.HistoryEntry
import dev.dan.dicecalc.data.RollResult
import dev.dan.dicecalc.data.validateCustomDie
import dev.dan.dicecalc.engine.DiceEngine
import dev.dan.dicecalc.engine.DiceParseException

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DiceRepository(application)

    var expression by mutableStateOf("")
        private set

    var customDice by mutableStateOf(repository.loadDice())
        private set

    var history by mutableStateOf(repository.loadHistory())
        private set

    var result by mutableStateOf<RollResult?>(null)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    fun updateExpression(value: String) {
        expression = value
    }

    fun roll() {
        val input = expression.trim()
        if (input.isEmpty()) {
            result = null
            error = "Enter a dice expression."
            return
        }
        try {
            val rolled = DiceEngine.roll(input, customDice)
            result = rolled
            error = null
            val entry = HistoryEntry(
                expression = input,
                total = rolled.total,
                timestamp = System.currentTimeMillis()
            )
            history = (listOf(entry) + history).take(50)
            repository.saveHistory(history)
        } catch (e: DiceParseException) {
            result = null
            error = e.message ?: "That expression could not be rolled."
        } catch (e: Exception) {
            result = null
            error = e.message ?: "That expression could not be rolled."
        }
    }

    fun clear() {
        expression = ""
        result = null
        error = null
    }

    fun saveDie(die: CustomDie): String? {
        val clean = die.copy(name = die.name.trim())
        val problem = validateCustomDie(clean, customDice)
        if (problem != null) return problem

        customDice = if (customDice.any { it.id == clean.id }) {
            customDice.map { if (it.id == clean.id) clean else it }
        } else {
            customDice + clean
        }
        repository.saveDice(customDice)
        return null
    }

    fun deleteDie(id: String) {
        customDice = customDice.filterNot { it.id == id }
        repository.saveDice(customDice)
    }

    fun clearHistory() {
        history = emptyList()
        repository.clearHistory()
    }
}
