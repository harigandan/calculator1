package com.example.calculator

import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalAnimationApi::class)
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {

            // ViewModel
            val vm: CalculatorViewModel =
                viewModel(factory = CalculatorViewModel.Factory(applicationContext))

            // UI State
            val uiState by vm.uiState.collectAsState()

            // Settings screen flag
            var showSettings by remember { mutableStateOf(false) }

            // THEME WRAPPER
            CalculatorAppTheme(darkTheme = uiState.isDark) {

                Column {

                    // SIMPLE Animated Content (NO complex transitionSpec)
                    AnimatedContent(targetState = showSettings) { visible ->

                        if (visible) {
                            SettingsScreen(
                                uiState = uiState,
                                onToggleSound = { vm.toggleSound() },
                                onToggleHaptic = { vm.toggleHaptic() },
                                onPrecisionChange = { vm.setPrecision(it) },
                                onClose = { showSettings = false }
                            )
                        } else {
                            CalculatorScreen(
                                uiState = uiState,
                                onButton = { label ->
                                    // Haptic only (sound removed for error-free build)
                                    if (uiState.hapticsEnabled) vibrateShort()
                                    vm.onButton(label)
                                },
                                onClear = { vm.clearAll() },
                                onEvaluate = { vm.evaluate() },
                                onToggleMode = { vm.toggleScientific() },
                                onUseHistory = { item -> vm.loadFromHistory(item) },
                                onOpenSettings = { showSettings = true }
                            )
                        }
                    }
                }
            }
        }
    }

    // SAFE vibration handler (works on API 24+)
    private fun vibrateShort() {
        val vibrator = getSystemService(Vibrator::class.java)
        vibrator?.let {
            if (it.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    it.vibrate(
                        VibrationEffect.createOneShot(
                            10,
                            VibrationEffect.DEFAULT_AMPLITUDE
                        )
                    )
                } else {
                    @Suppress("DEPRECATION")
                    it.vibrate(10)
                }
            }
        }
    }
}
