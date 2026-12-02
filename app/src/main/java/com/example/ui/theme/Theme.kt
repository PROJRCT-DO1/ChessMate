package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ChessMateDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Charcoal950,
    primaryContainer = EmeraldTint,
    onPrimaryContainer = EmeraldVibrant,
    secondary = EmeraldDeep,
    onSecondary = IvoryWhite,
    secondaryContainer = Charcoal800,
    onSecondaryContainer = IvoryWhite,
    tertiary = AmberGold,
    onTertiary = Charcoal950,
    background = Charcoal950,
    onBackground = IvoryWhite,
    surface = Charcoal900,
    onSurface = IvoryWhite,
    surfaceVariant = Charcoal850,
    onSurfaceVariant = MistGrey,
    surfaceContainerLowest = Charcoal950,
    surfaceContainerLow = Charcoal900,
    surfaceContainer = Charcoal850,
    surfaceContainerHigh = Charcoal800,
    surfaceContainerHighest = Charcoal700,
    outline = Charcoal700,
    outlineVariant = Charcoal800,
    error = CrimsonCheck,
    onError = IvoryWhite
)

val ChessMateShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ChessMateTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ChessMateDarkColorScheme,
        typography = ChessMateTypography,
        shapes = ChessMateShapes,
        content = content
    )
}
