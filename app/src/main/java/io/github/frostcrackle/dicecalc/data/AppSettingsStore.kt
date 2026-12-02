package io.github.frostcrackle.dicecalc.data

import android.content.Context

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppPalette {
    MINT,
    OCEAN,
    EMBER,
    GRAPE,
    SLATE,
    MATERIAL_YOU
}

class AppSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("dice_calc_app", Context.MODE_PRIVATE)

    fun getThemeMode(): ThemeMode {
        return runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun getPalette(): AppPalette {
        return runCatching {
            AppPalette.valueOf(prefs.getString(KEY_PALETTE, AppPalette.MINT.name)!!)
        }.getOrDefault(AppPalette.MINT)
    }

    fun setPalette(palette: AppPalette) {
        prefs.edit().putString(KEY_PALETTE, palette.name).apply()
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_PALETTE = "palette"
    }
}
