package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HextechDarkColorScheme = darkColorScheme(
    primary = HextechCyan,
    onPrimary = ObsidianBg,
    primaryContainer = HextechCyanContainer,
    onPrimaryContainer = HextechCyan,
    secondary = ArcaneGold,
    onSecondary = ObsidianBg,
    secondaryContainer = ArcaneGoldContainer,
    onSecondaryContainer = ArcaneGold,
    tertiary = EmeraldActive,
    onTertiary = ObsidianBg,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldActive,
    error = CrimsonStop,
    onError = TextPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonStop,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianOutline,
    outlineVariant = ObsidianSurfaceVariant
)

private val HextechShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun TftAutoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HextechDarkColorScheme,
        typography = Typography,
        shapes = HextechShapes,
        content = content
    )
}
