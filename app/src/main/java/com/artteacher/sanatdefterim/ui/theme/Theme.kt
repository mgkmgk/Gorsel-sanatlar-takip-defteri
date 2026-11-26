package com.artteacher.sanatdefterim.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = SurfaceWarm,
    primaryContainer = TerracottaLight,
    onPrimaryContainer = TerracottaDark,
    secondary = TealSecondary,
    onSecondary = SurfaceWarm,
    secondaryContainer = TealLight,
    onSecondaryContainer = TealDark,
    background = CanvasBackground,
    surface = SurfaceWarm,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun SanatDefterimTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
