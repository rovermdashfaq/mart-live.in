package com.mart.live.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioColorScheme = darkColorScheme(
    primary = LiveCrimson,
    onPrimary = TextIce,
    primaryContainer = LiveCrimsonDark,
    onPrimaryContainer = TextIce,
    secondary = TallyGreen,
    onSecondary = StudioObsidian,
    secondaryContainer = StudioPanelElevated,
    onSecondaryContainer = TextIce,
    tertiary = StudioAmber,
    onTertiary = StudioObsidian,
    background = StudioObsidian,
    onBackground = TextIce,
    surface = StudioSlate,
    onSurface = TextIce,
    surfaceVariant = StudioPanel,
    onSurfaceVariant = TextMuted,
    outline = StudioOutline,
    outlineVariant = StudioPanelElevated
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun MartLiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
