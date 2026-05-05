package com.example.buscapelea.util

import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import com.example.buscapelea.R

object ThemeManager {

    data class AppTheme(val key: String, val nameRes: Int, val styleRes: Int)

    /**
     * Lista de temas disponibles. Para añadir uno nuevo:
     * 1. Define los colores en colors.xml
     * 2. Crea Theme.Buscapelea.NombreTema en themes.xml
     * 3. Añade una entrada aquí con su clave única, nombre y estilo
     */
    val THEMES = listOf(
        AppTheme("pokedex_rojo", R.string.theme_pokedex_rojo, R.style.Theme_Buscapelea),
        AppTheme("zafiro",       R.string.theme_zafiro,       R.style.Theme_Buscapelea_Zafiro),
    )

    private const val PREFS     = "loginPrefs"
    private const val KEY_THEME = "app_theme"

    fun applyTheme(activity: AppCompatActivity) {
        val theme = getTheme(activity)
        activity.setTheme(theme.styleRes)
    }

    fun getTheme(context: Context): AppTheme {
        val key = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_THEME, THEMES[0].key) ?: THEMES[0].key
        return THEMES.find { it.key == key } ?: THEMES[0]
    }

    fun saveTheme(context: Context, key: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_THEME, key).apply()
    }
}
