package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SufairaDarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = VioletSoft,
    onPrimaryContainer = TextPrimary,
    secondary = SapphireBlue,
    onSecondary = ObsidianBg,
    secondaryContainer = SapphireSoft,
    onSecondaryContainer = TextPrimary,
    tertiary = ChampagneGold,
    onTertiary = ObsidianBg,
    tertiaryContainer = GoldSoft,
    onTertiaryContainer = ChampagneGold,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    error = CrimsonError,
    onError = ObsidianBg,
)

private val SufairaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SufairaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SufairaDarkColorScheme,
        typography = SufairaTypography,
        shapes = SufairaShapes,
        content = content,
    )
}
