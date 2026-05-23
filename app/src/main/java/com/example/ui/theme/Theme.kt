package com.example.ui.theme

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

private val DarkColorScheme =
  darkColorScheme(primary = Purple80, secondary = PurpleGrey80, tertiary = Pink80)

private val LightColorScheme =
  lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        // if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  val editorialColorScheme = lightColorScheme(
    primary = EditorialAccentMedium,
    onPrimary = Color.White,
    primaryContainer = EditorialBackground,
    onPrimaryContainer = EditorialAccentDark,
    secondary = EditorialAccentMedium,
    onSecondary = Color.White,
    secondaryContainer = EditorialNavBg,
    onSecondaryContainer = EditorialTextSecondary,
    background = EditorialBackground,
    onBackground = EditorialTextPrimary,
    surface = EditorialBackground,
    onSurface = EditorialTextPrimary,
    surfaceVariant = EditorialCardBg,
    onSurfaceVariant = EditorialTextSecondary,
    outline = EditorialBorder
  )

  MaterialTheme(colorScheme = editorialColorScheme, typography = Typography, content = content)
}
