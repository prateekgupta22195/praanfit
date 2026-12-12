package com.pg.pranfit.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = PranfitGreenNight,
    onPrimary = Color.Black,
    primaryContainer = PranfitGreenDark,
    onPrimaryContainer = PranfitGreenLight,
    secondary = PranfitBlueNight,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1A3A5C),
    onSecondaryContainer = PranfitBlueNight,
    tertiary = PranfitOrangeNight,
    background = DarkBackground,
    onBackground = Color(0xFFE1E1E1),
    surface = DarkSurface,
    onSurface = Color(0xFFE1E1E1),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFBDBDBD)
)

private val LightColorScheme = lightColorScheme(
    primary = PranfitGreen,
    onPrimary = Color.White,
    primaryContainer = PranfitGreenLight,
    onPrimaryContainer = PranfitGreenDark,
    secondary = PranfitBlue,
    onSecondary = Color.White,
    tertiary = PranfitOrange
)

@Composable
fun PranfitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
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
