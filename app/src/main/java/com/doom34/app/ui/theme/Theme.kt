package com.doom34.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = DoomGreenDeep,
    onPrimary = Color.White,
    primaryContainer = DoomGreenOff,
    onPrimaryContainer = LightOnSurface,
    secondary = DoomGreenOff,
    onSecondary = LightOnSurface,
    secondaryContainer = DoomGreenOff,
    onSecondaryContainer = LightOnSurface,
    tertiary = LinkBlue,
    background = DoomGreen,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurface,
    surfaceContainer = DoomGreenOff,
    outline = LightOutline,
)

private val DarkColors = darkColorScheme(
    primary = DoomGreen,
    onPrimary = DarkBackground,
    primaryContainer = DoomGreenDeep,
    onPrimaryContainer = DarkOnSurface,
    secondary = DoomGreenOff,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = DoomGreen,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurface,
    surfaceContainer = DarkSurface,
    outline = DarkOutline,
)

/** Nearly square corners suit the oldschool look. */
private val Doom34Shapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(3.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp),
)

@Composable
fun Doom34Theme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Doom34Typography,
        shapes = Doom34Shapes,
        content = content,
    )
}
