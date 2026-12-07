package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SwarnaLightColorScheme = lightColorScheme(
    primary = RoyalMaroon,
    onPrimary = Color.White,
    primaryContainer = SoftRoseTint,
    onPrimaryContainer = DeepBurgundy,
    secondary = BurnishedGold,
    onSecondary = Color.White,
    secondaryContainer = WarmGoldTint,
    onSecondaryContainer = DeepBronze,
    tertiary = HeritageEmerald,
    onTertiary = Color.White,
    tertiaryContainer = SoftEmeraldTint,
    onTertiaryContainer = Color(0xFF07382D),
    background = IvoryCanvas,
    onBackground = InkCharcoal,
    surface = WarmPaper,
    onSurface = InkCharcoal,
    surfaceVariant = SoftSand,
    onSurfaceVariant = MutedSepia,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = WarmPaper,
    surfaceContainer = SoftSand,
    surfaceContainerHigh = Color(0xFFECE2D5),
    surfaceContainerHighest = Color(0xFFE4D8C8),
    outline = DividerWarm,
    outlineVariant = Color(0xFFEDE4D8),
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = Color(0xFF690005)
)

private val SwarnaDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = VelvetPlum,
    primaryContainer = RoyalMaroon,
    onPrimaryContainer = SoftRoseTint,
    secondary = BrightGold,
    onSecondary = VelvetPlum,
    secondaryContainer = Color(0xFF47320A),
    onSecondaryContainer = WarmGoldTint,
    tertiary = JadeGlow,
    onTertiary = Color(0xFF053328),
    tertiaryContainer = Color(0xFF0E4739),
    onTertiaryContainer = SoftEmeraldTint,
    background = ObsidianCanvas,
    onBackground = WarmIvoryText,
    surface = ObsidianSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = MutedWarmText,
    surfaceContainerLowest = Color(0xFF100B0C),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = Color(0xFF35282D),
    surfaceContainerHighest = Color(0xFF403136),
    outline = DarkOutline,
    outlineVariant = Color(0xFF34272B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val SwarnaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SwarnaDeskTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SwarnaDarkColorScheme else SwarnaLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SwarnaTypography,
        shapes = SwarnaShapes,
        content = content
    )
}
