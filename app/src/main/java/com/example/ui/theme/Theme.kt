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

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = MintSecondary,
    onSecondary = MintOnSecondary,
    secondaryContainer = MintSecondaryContainer,
    onSecondaryContainer = MintOnSecondaryContainer,
    tertiary = GoldTertiary,
    onTertiary = GoldOnTertiary,
    tertiaryContainer = GoldTertiaryContainer,
    onTertiaryContainer = GoldOnTertiaryContainer,
    background = IvoryBackground,
    onBackground = InkOnBackground,
    surface = WhiteSurface,
    onSurface = InkOnBackground,
    surfaceVariant = SurfaceTintLow,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = WhiteSurface,
    surfaceContainerLow = Color(0xFFF8FBF9),
    surfaceContainer = SurfaceTintLow,
    surfaceContainerHigh = SurfaceTintMid,
    surfaceContainerHighest = SurfaceTintHigh,
    outline = HairlineOutline,
    outlineVariant = SoftOutline,
    error = StatusPoor,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF0A4A42),
    onSecondaryContainer = Color(0xFFBDF7EB),
    tertiary = Color(0xFFF5B742),
    onTertiary = Color(0xFF3E2600),
    tertiaryContainer = Color(0xFF5C3A00),
    onTertiaryContainer = Color(0xFFFFE5B0),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceLow,
    onSurfaceVariant = DarkOnSurfaceMuted,
    surfaceContainerLowest = Color(0xFF06100C),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceLow,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF234539),
    outline = DarkOutline,
    outlineVariant = Color(0xFF1D362D),
    error = DarkError,
    onError = Color(0xFF4A070E),
    errorContainer = DarkErrorContainer,
    onErrorContainer = Color(0xFFFFDADE),
)

val CredMitraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CredMitraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CredMitraTypography,
        shapes = CredMitraShapes,
        content = content
    )
}
