package com.example.buscapelea.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = PokeballRed,
    secondary = DexYellow,
    tertiary = DexGreen,
    background = DexBg,
    surface = DexSurface,
    onPrimary = PokeballWhite,
    onSecondary = PokeballBlack,
    onBackground = PokeballWhite,
    onSurface = PokeballWhite
)

private val LightColorScheme = lightColorScheme(
    primary = PokeballRed,
    secondary = DexYellow,
    tertiary = DexGreen,
    background = DexBg,
    surface = DexSurface,
    onPrimary = PokeballWhite,
    onSecondary = PokeballBlack,
    onBackground = PokeballWhite,
    onSurface = PokeballWhite
)

@Composable
fun BuscapeleaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}