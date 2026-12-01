package dev.dan.dicecalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.dan.dicecalc.ui.DiceCalcApp
import dev.dan.dicecalc.ui.theme.DiceCalcTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DiceCalcTheme {
                DiceCalcApp()
            }
        }
    }
}
