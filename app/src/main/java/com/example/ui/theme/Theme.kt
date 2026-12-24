package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KeyDeckDarkColorScheme = darkColorScheme(
    primary = KeycapAccents[0].primary,
    onPrimary = KeycapAccents[0].onAccent,
    secondary = KeycapAccents[1].primary,
    onSecondary = KeycapAccents[1].onAccent,
    tertiary = KeycapAccents[3].primary,
    onTertiary = KeycapAccents[3].onAccent,
    background = StudioCanvas,
    onBackground = StudioTextPrimary,
    surface = StudioSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = StudioTextSecondary,
    outline = StudioBorder,
    outlineVariant = StudioBorder.copy(alpha = 0.6f),
    error = StatusAlert
)

val KeyDeckShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KeyDeckTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KeyDeckDarkColorScheme,
        typography = KeyDeckTypography,
        shapes = KeyDeckShapes,
        content = content
    )
}
