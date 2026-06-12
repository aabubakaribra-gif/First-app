package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = BentoDarkWaterBlue,
    secondary = BentoDarkQuickAction,
    tertiary = BentoDarkWaterBlue,
    background = BentoDarkBg,
    surface = BentoDarkCardSecondary,
    primaryContainer = BentoDarkCardPrimary,
    onPrimaryContainer = BentoDarkText,
    onPrimary = BentoDarkBg,
    onSecondary = BentoDarkText,
    onBackground = BentoDarkText,
    onSurface = BentoDarkText,
    outline = BentoDarkBorder
  )

private val LightColorScheme =
  lightColorScheme(
    primary = BentoWaterBlue,
    secondary = BentoQuickAction,
    tertiary = BentoWaterBlue,
    background = BentoBg,
    surface = BentoCardSecondary,
    primaryContainer = BentoCardPrimary,
    onPrimaryContainer = BentoNavyDark,
    onPrimary = Color.White,
    onSecondary = BentoNavyDark,
    onBackground = BentoText,
    onSurface = BentoText,
    outline = BentoBorder
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Force custom theme styling
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
