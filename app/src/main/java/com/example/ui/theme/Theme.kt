package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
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
    val cardSubtle: Color,
    val headerWashTop: Color,
    val headerWashMid: Color,
    val headerGradientStart: Color,
    val headerGradientEnd: Color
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
    cardSubtle = SecondaryStone,
    headerWashTop = HeaderWashTop,
    headerWashMid = HeaderWashMid,
    headerGradientStart = AccentTeal,
    headerGradientEnd = AccentTealDeep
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

/**
 * Soft botanical sage-teal top atmospheric wash that melts seamlessly into [PrimaryCanvas].
 * Drawn behind headers and status bars to add depth without reducing card/text legibility.
 */
@Composable
fun AppHeaderWash(
    modifier: Modifier = Modifier,
    height: Dp = 260.dp
) {
    val top = StoreTheme.semantics.headerWashTop
    val mid = StoreTheme.semantics.headerWashMid
    val base = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to top,
                        0.45f to mid,
                        1.0f to base.copy(alpha = 0f)
                    )
                )
            )
    )
}
