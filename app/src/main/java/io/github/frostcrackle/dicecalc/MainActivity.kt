package io.github.frostcrackle.dicecalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.frostcrackle.dicecalc.data.ThemeMode
import io.github.frostcrackle.dicecalc.ui.DiceCalcApp
import io.github.frostcrackle.dicecalc.ui.theme.DiceCalcTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val systemDark = isSystemInDarkTheme()
            val dark = when (viewModel.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(dark) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            DiceCalcTheme(
                themeMode = viewModel.themeMode,
                palette = viewModel.palette,
                oledBlack = viewModel.oledBlack
            ) {
                DiceCalcApp(viewModel)
            }
        }
    }
}
