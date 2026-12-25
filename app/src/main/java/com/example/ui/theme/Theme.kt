package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SariSariSemanticColors(
    val profit: Color,
    val profitContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val divider: Color,
    val brandContainer: Color,
    val cardSubtle: Color
)

private val LightSemanticColors = SariSariSemanticColors(
    profit = MutedProfit,
    profitContainer = MutedProfitSoft,
    warning = MutedAmber,
    warningContainer = MutedAmberSoft,
    danger = MutedClay,
    dangerContainer = MutedClaySoft,
    divider = HairlineDivider,
    brandContainer = AccentTealSoft,
    cardSubtle = SecondaryStone
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val AppLightColorScheme = lightColorScheme(
    primary = AccentTeal,
    onPrimary = Color.White,
    primaryContainer = AccentTealSoft,
    onPrimaryContainer = AccentTeal,
    secondary = SecondaryStone,
    onSecondary = InkPrimary,
    secondaryContainer = SecondaryStone,
    onSecondaryContainer = InkPrimary,
    tertiary = MutedAmber,
    onTertiary = Color.White,
    tertiaryContainer = MutedAmberSoft,
    onTertiaryContainer = MutedAmber,
    error = MutedClay,
    onError = Color.White,
    errorContainer = MutedClaySoft,
    onErrorContainer = MutedClay,
    background = PrimaryCanvas,
    onBackground = InkPrimary,
    surface = CardSurface,
    onSurface = InkPrimary,
    surfaceVariant = SecondaryStone,
    onSurfaceVariant = InkSecondary,
    outline = HairlineDivider,
    outlineVariant = HairlineDivider
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SariSariTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalSemanticColors provides LightSemanticColors) {
        MaterialTheme(
            colorScheme = AppLightColorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

object StoreTheme {
    val semantics: SariSariSemanticColors
        @Composable
        get() = LocalSemanticColors.current
}
