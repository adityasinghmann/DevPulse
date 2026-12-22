package io.github.adityasinghmann.devpulse.ui.theme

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
import io.github.adityasinghmann.devpulse.domain.Platform

val PulseGreen = Color(0xFF39D353)

/** Heatmap buckets, GitHub-style: none, low, medium, high, very high. */
val HeatmapGreens = listOf(
    Color(0xFF0E4429),
    Color(0xFF006D32),
    Color(0xFF26A641),
    Color(0xFF39D353),
)

fun Platform.accent(): Color = when (this) {
    Platform.GITHUB -> Color(0xFF8B949E)
    Platform.LEETCODE -> Color(0xFFFFA116)
    Platform.CODEFORCES -> Color(0xFF1F8ACB)
}

private val DarkColors = darkColorScheme(
    primary = PulseGreen,
    onPrimary = Color(0xFF00210B),
    background = Color(0xFF0D1117),
    surface = Color(0xFF0D1117),
    surfaceVariant = Color(0xFF161B22),
    surfaceContainer = Color(0xFF161B22),
    onSurfaceVariant = Color(0xFF8B949E),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1A7F37),
)

@Composable
fun DevPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}
