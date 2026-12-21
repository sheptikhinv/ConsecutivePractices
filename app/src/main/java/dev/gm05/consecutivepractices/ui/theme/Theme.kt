package dev.gm05.consecutivepractices.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Coral80,
    primaryContainer = Coral30,
    onPrimaryContainer = Coral90,
)

private val LightColorScheme = lightColorScheme(
    primary = Coral40,
    primaryContainer = Coral90,
    onPrimaryContainer = Coral10,
)

@Composable
fun ConsecutivePracticesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
