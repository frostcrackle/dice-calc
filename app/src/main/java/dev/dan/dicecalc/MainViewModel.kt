package dev.dan.dicecalc

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.dan.dicecalc.data.ApiKeyStore
import dev.dan.dicecalc.data.CustomDie
import dev.dan.dicecalc.data.DiceRepository
import dev.dan.dicecalc.data.HistoryEntry
import dev.dan.dicecalc.data.RollResult
import dev.dan.dicecalc.data.validateCustomDie
import dev.dan.dicecalc.engine.DiceEngine
import dev.dan.dicecalc.engine.DiceParseException
import dev.dan.dicecalc.engine.RandomOrgClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.SecureRandom

enum class RandomSource {
    LOCAL,
    RANDOM_ORG
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DiceRepository(application)
    private val apiKeyStore = ApiKeyStore(application)
    private val randomOrgClient = RandomOrgClient()
    private val secureRandom = SecureRandom()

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

    var isRolling by mutableStateOf(false)
        private set

    var apiKey by mutableStateOf(apiKeyStore.load().orEmpty())
        private set

    var settingsMessage by mutableStateOf<String?>(null)
        private set

    var lastSource by mutableStateOf<RandomSource?>(null)
        private set

    var fallbackMessage by mutableStateOf<String?>(null)
        private set

    val hasApiKey: Boolean
        get() = apiKey.isNotBlank()

    fun updateExpression(value: String) {
        expression = value
    }

    fun roll() {
        if (isRolling) return
        val input = expression.trim()
        if (input.isEmpty()) {
            result = null
            error = "Enter a dice expression."
            return
        }

        val parsed = try {
            DiceEngine.parse(input, customDice)
        } catch (e: DiceParseException) {
            result = null
            error = e.message ?: "That expression could not be rolled."
            return
        } catch (e: Exception) {
            result = null
            error = e.message ?: "That expression could not be rolled."
            return
        }

        result = null
        error = null
        fallbackMessage = null
        isRolling = true
        val key = apiKey.trim()

        viewModelScope.launch {
            var source = RandomSource.LOCAL
            var fallback: String? = null
            try {
                val rolled = if (key.isNotEmpty() && parsed.specs.isNotEmpty()) {
                    try {
                        val raw = withContext(Dispatchers.IO) {
                            randomOrgClient.generate(key, parsed.specs)
                        }
                        source = RandomSource.RANDOM_ORG
                        parsed.rollWithRaw(raw)
                    } catch (e: Exception) {
                        fallback = e.message ?: "Random.org is unavailable."
                        parsed.rollLocal(secureRandom)
                    }
                } else {
                    parsed.rollLocal(secureRandom)
                }

                result = rolled
                lastSource = source
                fallbackMessage = fallback
                val entry = HistoryEntry(
                    expression = input,
                    total = rolled.total,
                    timestamp = System.currentTimeMillis()
                )
                history = (listOf(entry) + history).take(50)
                repository.saveHistory(history)
            } catch (e: Exception) {
                result = null
                error = e.message ?: "That expression could not be rolled."
            } finally {
                isRolling = false
            }
        }
    }

    fun clear() {
        expression = ""
        result = null
        error = null
        lastSource = null
        fallbackMessage = null
    }

    fun saveApiKey(value: String) {
        val clean = value.trim()
        if (clean.isEmpty()) {
            clearApiKey()
            return
        }
        if (apiKeyStore.save(clean)) {
            apiKey = clean
            settingsMessage = "Random.org key saved."
        } else {
            settingsMessage = "Could not save the key on this device."
        }
    }

    fun clearApiKey() {
        apiKeyStore.clear()
        apiKey = ""
        settingsMessage = "Random.org key removed."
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
