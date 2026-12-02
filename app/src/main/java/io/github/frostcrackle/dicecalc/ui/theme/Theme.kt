package io.github.frostcrackle.dicecalc.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import io.github.frostcrackle.dicecalc.data.AppPalette
import io.github.frostcrackle.dicecalc.data.ThemeMode

private val MintLight = lightColorScheme(
    primary = Color(0xFF006C4C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF89F8C7),
    onPrimaryContainer = Color(0xFF002114),
    secondary = Color(0xFF4D6357),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFE9D9),
    onSecondaryContainer = Color(0xFF092016),
    tertiary = Color(0xFF3D6373),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC1E8FB),
    onTertiaryContainer = Color(0xFF001F29),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFBFDF9),
    onBackground = Color(0xFF191C1A),
    surface = Color(0xFFFBFDF9),
    onSurface = Color(0xFF191C1A),
    surfaceVariant = Color(0xFFDCE5DD),
    onSurfaceVariant = Color(0xFF404943),
    outline = Color(0xFF707973)
)

private val MintDark = darkColorScheme(
    primary = Color(0xFF6CDBAC),
    onPrimary = Color(0xFF003827),
    primaryContainer = Color(0xFF005138),
    onPrimaryContainer = Color(0xFF89F8C7),
    secondary = Color(0xFFB3CCBE),
    onSecondary = Color(0xFF1F352A),
    secondaryContainer = Color(0xFF354B3F),
    onSecondaryContainer = Color(0xFFCFE9D9),
    tertiary = Color(0xFFA5CCDF),
    onTertiary = Color(0xFF073543),
    tertiaryContainer = Color(0xFF244C5B),
    onTertiaryContainer = Color(0xFFC1E8FB),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101412),
    onBackground = Color(0xFFE0E3DF),
    surface = Color(0xFF101412),
    onSurface = Color(0xFFE0E3DF),
    surfaceVariant = Color(0xFF404943),
    onSurfaceVariant = Color(0xFFC0C9C2),
    outline = Color(0xFF8A938C)
)

private data class Accent(
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long,
    val tertiaryContainer: Long,
    val onTertiaryContainer: Long
)

private val Ocean = Accent(
    primary = 0xFF0061A4, onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFD1E4FF, onPrimaryContainer = 0xFF001D36,
    secondary = 0xFF535F70, onSecondary = 0xFFFFFFFF,
    secondaryContainer = 0xFFD7E3F7, onSecondaryContainer = 0xFF101C2B,
    tertiary = 0xFF6B5778, onTertiary = 0xFFFFFFFF,
    tertiaryContainer = 0xFFF2DAFF, onTertiaryContainer = 0xFF251431
)

private val OceanDark = Accent(
    primary = 0xFF9ECAFF, onPrimary = 0xFF003258,
    primaryContainer = 0xFF00497D, onPrimaryContainer = 0xFFD1E4FF,
    secondary = 0xFFBBC7DB, onSecondary = 0xFF253140,
    secondaryContainer = 0xFF3B4858, onSecondaryContainer = 0xFFD7E3F7,
    tertiary = 0xFFD6BEE4, onTertiary = 0xFF3B2948,
    tertiaryContainer = 0xFF523F5F, onTertiaryContainer = 0xFFF2DAFF
)

private val Ember = Accent(
    primary = 0xFF8F4C00, onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFFFDCC2, onPrimaryContainer = 0xFF2D1600,
    secondary = 0xFF75584A, onSecondary = 0xFFFFFFFF,
    secondaryContainer = 0xFFF8DECD, onSecondaryContainer = 0xFF2B160B,
    tertiary = 0xFF5F6135, onTertiary = 0xFFFFFFFF,
    tertiaryContainer = 0xFFE4E6AC, onTertiaryContainer = 0xFF1B1D00
)

private val EmberDark = Accent(
    primary = 0xFFFFB77C, onPrimary = 0xFF4C2700,
    primaryContainer = 0xFF6D3900, onPrimaryContainer = 0xFFFFDCC2,
    secondary = 0xFFE5BFAD, onSecondary = 0xFF422B20,
    secondaryContainer = 0xFF5B4134, onSecondaryContainer = 0xFFF8DECD,
    tertiary = 0xFFC8CA92, onTertiary = 0xFF31320A,
    tertiaryContainer = 0xFF47491E, onTertiaryContainer = 0xFFE4E6AC
)

private val Grape = Accent(
    primary = 0xFF6750A4, onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFEADDFF, onPrimaryContainer = 0xFF21005D,
    secondary = 0xFF625B71, onSecondary = 0xFFFFFFFF,
    secondaryContainer = 0xFFE8DEF8, onSecondaryContainer = 0xFF1D192B,
    tertiary = 0xFF7D5260, onTertiary = 0xFFFFFFFF,
    tertiaryContainer = 0xFFFFD8E4, onTertiaryContainer = 0xFF31111D
)

private val GrapeDark = Accent(
    primary = 0xFFD0BCFF, onPrimary = 0xFF381E72,
    primaryContainer = 0xFF4F378B, onPrimaryContainer = 0xFFEADDFF,
    secondary = 0xFFCCC2DC, onSecondary = 0xFF332D41,
    secondaryContainer = 0xFF4A4458, onSecondaryContainer = 0xFFE8DEF8,
    tertiary = 0xFFEFB8C8, onTertiary = 0xFF492532,
    tertiaryContainer = 0xFF633B48, onTertiaryContainer = 0xFFFFD8E4
)

private val Slate = Accent(
    primary = 0xFF4F616E, onPrimary = 0xFFFFFFFF,
    primaryContainer = 0xFFD2E5F5, onPrimaryContainer = 0xFF0B1D29,
    secondary = 0xFF57606A, onSecondary = 0xFFFFFFFF,
    secondaryContainer = 0xFFDBE2EA, onSecondaryContainer = 0xFF141C24,
    tertiary = 0xFF6B5778, onTertiary = 0xFFFFFFFF,
    tertiaryContainer = 0xFFF2DAFF, onTertiaryContainer = 0xFF251431
)

private val SlateDark = Accent(
    primary = 0xFFB7C9D9, onPrimary = 0xFF21323E,
    primaryContainer = 0xFF374955, onPrimaryContainer = 0xFFD2E5F5,
    secondary = 0xFFBFC8D2, onSecondary = 0xFF29323A,
    secondaryContainer = 0xFF3F4851, onSecondaryContainer = 0xFFDBE2EA,
    tertiary = 0xFFD6BEE4, onTertiary = 0xFF3B2948,
    tertiaryContainer = 0xFF523F5F, onTertiaryContainer = 0xFFF2DAFF
)

private fun Accent.lightScheme() = lightColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary),
    onTertiary = Color(onTertiary),
    tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private fun Accent.darkScheme() = darkColorScheme(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary),
    onTertiary = Color(onTertiary),
    tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun DiceCalcTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: AppPalette = AppPalette.MINT,
    oledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current

    val colorScheme = when (palette) {
        AppPalette.MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (dark) MintDark else MintLight
            }
        }
        AppPalette.MINT -> if (dark) MintDark else MintLight
        AppPalette.OCEAN -> if (dark) OceanDark.darkScheme() else Ocean.lightScheme()
        AppPalette.EMBER -> if (dark) EmberDark.darkScheme() else Ember.lightScheme()
        AppPalette.GRAPE -> if (dark) GrapeDark.darkScheme() else Grape.lightScheme()
        AppPalette.SLATE -> if (dark) SlateDark.darkScheme() else Slate.lightScheme()
    }

    val scheme = if (dark && oledBlack) {
        colorScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            onBackground = Color(0xFFE6E6E6),
            onSurface = Color(0xFFE6E6E6),
            surfaceVariant = Color(0xFF151515),
            onSurfaceVariant = Color(0xFFC8C8C8),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF080808),
            surfaceContainer = Color(0xFF0D0D0D),
            surfaceContainerHigh = Color(0xFF141414),
            surfaceContainerHighest = Color(0xFF1A1A1A),
            outline = Color(0xFF3A3A3A)
        )
    } else {
        colorScheme
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(),
        content = content
    )
}
