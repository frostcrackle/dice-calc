package dev.dan.dicecalc

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.dan.dicecalc.data.ApiKeyStore
import dev.dan.dicecalc.data.AppPalette
import dev.dan.dicecalc.data.AppSettingsStore
import dev.dan.dicecalc.data.CustomDie
import dev.dan.dicecalc.data.DiceRepository
import dev.dan.dicecalc.data.HistoryEntry
import dev.dan.dicecalc.data.RollResult
import dev.dan.dicecalc.data.StatsEntry
import dev.dan.dicecalc.data.ThemeMode
import dev.dan.dicecalc.data.recordStats
import dev.dan.dicecalc.data.validateCustomDie
import dev.dan.dicecalc.engine.DiceEngine
import dev.dan.dicecalc.engine.DiceParseException
import dev.dan.dicecalc.engine.RandomOrgClient
import dev.dan.dicecalc.engine.RandomOrgException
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
    private val appSettingsStore = AppSettingsStore(application)
    private val randomOrgClient = RandomOrgClient()
    private val secureRandom = SecureRandom()

    var themeMode by mutableStateOf(appSettingsStore.getThemeMode())
        private set

    var palette by mutableStateOf(appSettingsStore.getPalette())
        private set

    var expression by mutableStateOf("")
        private set

    var customDice by mutableStateOf(repository.loadDice())
        private set

    var history by mutableStateOf(repository.loadHistory())
        private set

    var stats by mutableStateOf(repository.loadStats())
        private set

    var result by mutableStateOf<RollResult?>(null)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var isRolling by mutableStateOf(false)
        private set

    var apiKey by mutableStateOf(apiKeyStore.load().orEmpty())
        private set

    var useRandomOrg by mutableStateOf(apiKeyStore.isRandomOrgEnabled())
        private set

    var settingsMessage by mutableStateOf<String?>(null)
        private set

    var lastSource by mutableStateOf<RandomSource?>(null)
        private set

    var fallbackMessage by mutableStateOf<String?>(null)
        private set

    val hasApiKey: Boolean
        get() = apiKey.isNotBlank()

    var networkPermissionGranted by mutableStateOf(hasInternetPermission())
        private set

    var networkPermissionPrompt by mutableStateOf(false)
        private set

    var networkHelpVisible by mutableStateOf(false)
        private set

    val needsNetworkSettings: Boolean
        get() = hasApiKey && useRandomOrg && (!networkPermissionGranted || networkHelpVisible)

    private fun hasInternetPermission(): Boolean {
        return getApplication<Application>().checkSelfPermission(Manifest.permission.INTERNET) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun refreshNetworkPermission() {
        networkPermissionGranted = hasInternetPermission()
        if (networkPermissionGranted) {
            networkPermissionPrompt = false
        }
    }

    fun dismissNetworkPermissionPrompt() {
        networkPermissionPrompt = false
    }

    fun updateUseRandomOrg(enabled: Boolean) {
        useRandomOrg = enabled
        apiKeyStore.setRandomOrgEnabled(enabled)
        if (!enabled) {
            networkPermissionPrompt = false
            networkHelpVisible = false
        } else {
            refreshNetworkPermission()
            if (hasApiKey && !networkPermissionGranted) {
                networkPermissionPrompt = true
            }
        }
    }

    fun updateExpression(value: String) {
        if (value != expression) {
            result = null
            error = null
            fallbackMessage = null
            lastSource = null
        }
        expression = value
    }

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        appSettingsStore.setThemeMode(mode)
    }

    fun updatePalette(value: AppPalette) {
        palette = value
        appSettingsStore.setPalette(value)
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
        refreshNetworkPermission()
        val key = apiKey.trim()

        viewModelScope.launch {
            networkHelpVisible = false
            var source = RandomSource.LOCAL
            var fallback: String? = null
            try {
                val rolled = if (key.isNotEmpty() && useRandomOrg && parsed.specs.isNotEmpty()) {
                    if (!networkPermissionGranted) {
                        networkHelpVisible = true
                        fallback = "Network access is disabled for Dice Calc. " +
                            "Enable it in App info → Permissions → Network."
                        parsed.rollLocal(secureRandom)
                    } else {
                        try {
                            val raw = withContext(Dispatchers.IO) {
                                randomOrgClient.generate(key, parsed.specs)
                            }
                            val rolledByApi = parsed.rollWithRaw(raw)
                            source = RandomSource.RANDOM_ORG
                            rolledByApi
                        } catch (e: Exception) {
                            if (e is RandomOrgException && e.networkProblem) {
                                networkHelpVisible = true
                            }
                            fallback = e.message ?: "Random.org is unavailable."
                            parsed.rollLocal(secureRandom)
                        }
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
                    timestamp = System.currentTimeMillis(),
                    isBoolean = rolled.isBoolean
                )
                history = (listOf(entry) + history).take(50)
                repository.saveHistory(history)
                stats = recordStats(stats, rolled.details)
                repository.saveStats(stats)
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
        networkHelpVisible = false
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
            refreshNetworkPermission()
            networkPermissionPrompt = useRandomOrg && !networkPermissionGranted
        } else {
            settingsMessage = "Could not save the key on this device."
        }
    }

    fun clearApiKey() {
        apiKeyStore.clear()
        apiKey = ""
        settingsMessage = "Random.org key removed."
        networkPermissionPrompt = false
        networkHelpVisible = false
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

    fun clearStats() {
        stats = emptyList()
        repository.clearStats()
    }
}
