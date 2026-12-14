package com.pg.praanfit.ui.theme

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
    primary = PraanFitGreenNight,
    onPrimary = Color.Black,
    primaryContainer = PraanFitGreenDark,
    onPrimaryContainer = PraanFitGreenLight,
    secondary = PraanFitBlueNight,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1A3A5C),
    onSecondaryContainer = PraanFitBlueNight,
    tertiary = PraanFitOrangeNight,
    background = DarkBackground,
    onBackground = Color(0xFFE1E1E1),
    surface = DarkSurface,
    onSurface = Color(0xFFE1E1E1),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFBDBDBD)
)

private val LightColorScheme = lightColorScheme(
    primary = PraanFitGreen,
    onPrimary = Color.White,
    primaryContainer = PraanFitGreenLight,
    onPrimaryContainer = PraanFitGreenDark,
    secondary = PraanFitBlue,
    onSecondary = Color.White,
    tertiary = PraanFitOrange
)

@Composable
fun PraanFitTheme(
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
