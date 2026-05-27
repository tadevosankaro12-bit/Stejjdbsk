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
  darkColorScheme(
    primary = CyberPrimary,
    secondary = CyberSecondary,
    tertiary = CyberAccent,
    background = CyberBg,
    surface = CyberSurface,
    onBackground = CyberTextPrimary,
    onSurface = CyberTextPrimary,
    onSurfaceVariant = CyberTextSecondary,
    primaryContainer = Color(0xFF1c2438),
    surfaceVariant = Color(0xFF131A2D)
  )

private val LightColorScheme = DarkColorScheme // Unify on the high-fidelity dark cyber theme for optimal branding

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Default to true for the dark cyber theme
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme // Always use our custom high-fidelity cyber theme
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
