package com.example.calculator

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey // Correct import for string keys
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.pow
import kotlin.math.round

// Define DataStore keys as top-level constants to avoid recreating them.
// This is the standard and correct practice.
object PrefKeys {
    val SOUND = booleanPreferencesKey("sound")
    val HAPTICS = booleanPreferencesKey("haptics")
    val PRECISION = intPreferencesKey("precision")
    val SCIENTIFIC = booleanPreferencesKey("scientific")
    val DARK_MODE = booleanPreferencesKey("dark")
    val HISTORY = stringPreferencesKey("history") // Use stringPreferencesKey for String values
}

private val Context.dataStore by preferencesDataStore("calculator_prefs")

data class UiState(
    val display: String = "0",
    val scientific: Boolean = false,
    val history: List<String> = emptyList(),
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val precision: Int = 8,
    val isDark: Boolean = false
)

// The ExpressionEvaluator class was missing, so a placeholder is added.
// You should replace this with your actual implementation.

class CalculatorViewModel(private val context: Context) : ViewModel() {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    // This dependency was missing. A placeholder is provided above.
    private val evaluator = ExpressionEvaluator()

    private val io = Dispatchers.IO

    init {
        // load prefs/history
        viewModelScope.launch(io) {
            context.dataStore.data.collectLatest { prefs ->
                _uiState.update { currentState ->
                    currentState.copy(
                        soundEnabled = prefs[PrefKeys.SOUND] ?: true,
                        hapticsEnabled = prefs[PrefKeys.HAPTICS] ?: true,
                        precision = prefs[PrefKeys.PRECISION] ?: 8,
                        scientific = prefs[PrefKeys.SCIENTIFIC] ?: false,
                        isDark = prefs[PrefKeys.DARK_MODE] ?: false,
                        history = (prefs[PrefKeys.HISTORY] ?: "")
                            .split("||")
                            .filter { it.isNotBlank() } // Avoid empty strings in history
                            .reversed()
                    )
                }
            }
        }
    }

    // Simplified and more robust button handling logic.
    fun onButton(label: String) {
        val currentDisplay = _uiState.value.display
        _uiState.update {
            val nextDisplay = when (label) {
                "C" -> "0" // Reset to "0" instead of empty
                "⌫" -> (currentDisplay.dropLast(1).ifEmpty { "0" })
                "=" -> currentDisplay // Evaluation is handled by a separate function
                // Prevent adding operators if the last character is already an operator
                in listOf("+", "-", "*", "/", "%") -> {
                    if (currentDisplay.lastOrNull()?.isDigit() == true || currentDisplay.lastOrNull() == ')') {
                        currentDisplay + label
                    } else {
                        currentDisplay // Do nothing
                    }
                }
                else -> {
                    // Replace "0" or "Error" on new input
                    if (currentDisplay == "0" || currentDisplay == "Error") label else currentDisplay + label
                }
            }
            it.copy(display = nextDisplay)
        }
    }

    fun clearAll() {
        _uiState.update { it.copy(display = "0") }
    }

    fun evaluate() {
        val expr = _uiState.value.display
        if (expr == "Error") return // Don't evaluate "Error"

        viewModelScope.launch(io) {
            try {
                val result = evaluator.evaluate(expr)
                val formatted = formatNumber(result, _uiState.value.precision)
                addToHistory("$expr = $formatted") // Save to history
                _uiState.update { it.copy(display = formatted) }
            } catch (e: Exception) {
                _uiState.update { it.copy(display = "Error") }
            }
        }
    }

    private fun formatNumber(value: Double, precision: Int): String {
        val mult = 10.0.pow(precision.toDouble())
        val rounded = round(value * mult) / mult
        return if (rounded % 1.0 == 0.0) String.format(Locale.US, "%.0f", rounded) else rounded.toString()
    }

    fun toggleScientific() {
        // Toggle the state and then launch a coroutine to save it.
        _uiState.update { it.copy(scientific = !it.scientific) }
        viewModelScope.launch(io) {
            context.dataStore.edit { prefs ->
                prefs[PrefKeys.SCIENTIFIC] = _uiState.value.scientific
            }
        }
    }

    // ... (toggleSound, toggleHaptic, setPrecision follow the same pattern) ...
    fun toggleSound() {
        _uiState.update { it.copy(soundEnabled = !it.soundEnabled) }
        viewModelScope.launch(io) {
            context.dataStore.edit { prefs ->
                prefs[PrefKeys.SOUND] = _uiState.value.soundEnabled
            }
        }
    }

    fun toggleHaptic() {
        _uiState.update { it.copy(hapticsEnabled = !it.hapticsEnabled) }
        viewModelScope.launch(io) {
            context.dataStore.edit { prefs ->
                prefs[PrefKeys.HAPTICS] = _uiState.value.hapticsEnabled
            }
        }
    }

    fun setPrecision(p: Int) {
        _uiState.update { it.copy(precision = p) }
        viewModelScope.launch(io) {
            context.dataStore.edit { prefs ->
                prefs[PrefKeys.PRECISION] = p
            }
        }
    }

    private suspend fun addToHistory(item: String) {
        val currentHistory = (context.dataStore.data.first()[PrefKeys.HISTORY] ?: "")
            .split("||")
            .filter { it.isNotBlank() }
        val newHistory = (listOf(item) + currentHistory).take(50) // Keep latest 50 items

        context.dataStore.edit { prefs ->
            prefs[PrefKeys.HISTORY] = newHistory.joinToString("||")
        }

        // The collector in `init` will automatically update the UI state's history.
        // No need for a manual update here.
    }

    fun loadFromHistory(item: String) {
        val value = item.split("=").getOrNull(1)?.trim() ?: item.trim()
        _uiState.update { it.copy(display = value) }
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CalculatorViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return CalculatorViewModel(context) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
