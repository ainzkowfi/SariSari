package com.example.sarisari.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Right-side draggable A-Z fast-scroll index rail with a floating pop bubble
 * that tracks the user's touch vertically while scrubbing.
 */
@Composable
fun AlphabetIndexRail(
    symbols: List<Char>,
    availableSymbols: Set<Char>,
    onSymbolSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    if (symbols.isEmpty()) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestOnSelect by rememberUpdatedState(onSymbolSelected)
    val latestSymbols by rememberUpdatedState(symbols)

    var railHeightPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var touchYPx by remember { mutableFloatStateOf(0f) }
    var activeSymbol by remember { mutableStateOf<Char?>(null) }
    var displayedSymbol by remember { mutableStateOf(symbols.first()) }

    val bubbleSize = 54.dp
    val bubbleSizePx = with(density) { bubbleSize.toPx() }
    val railWidth = 24.dp
    val bubbleGapPx = with(density) { 44.dp.roundToPx() }

    val bubbleAlpha by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = if (isDragging) tween(90) else tween(160),
        label = "alphabet_bubble_alpha"
    )
    val bubbleScale by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "alphabet_bubble_scale"
    )
    val railBgAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.85f else 0f,
        animationSpec = tween(120),
        label = "alphabet_rail_bg"
    )

    val selectAtY: (Float) -> Unit = { y ->
        val list = latestSymbols
        val height = railHeightPx
        if (height > 0f && list.isNotEmpty()) {
            val clampedY = y.coerceIn(0f, height)
            touchYPx = clampedY
            val rawIndex = ((clampedY / height) * list.size).toInt()
            val symbol = list[rawIndex.coerceIn(0, list.lastIndex)]
            if (symbol != activeSymbol) {
                activeSymbol = symbol
                displayedSymbol = symbol
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latestOnSelect(symbol)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .testTag("stock_alphabet_rail")
    ) {
        // Floating letter pop bubble positioned to the left of the rail, following touch Y
        if (bubbleAlpha > 0.01f) {
            val maxOffset = (railHeightPx - bubbleSizePx).coerceAtLeast(0f)
            val clampedTopPx = (touchYPx - bubbleSizePx / 2f).coerceIn(0f, maxOffset)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        IntOffset(
                            x = -bubbleGapPx,
                            y = clampedTopPx.roundToInt()
                        )
                    }
                    .size(bubbleSize)
                    .graphicsLayer {
                        alpha = bubbleAlpha
                        scaleX = bubbleScale
                        scaleY = bubbleScale
                    }
                    .testTag("stock_alphabet_bubble")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = displayedSymbol.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Touch-friendly draggable letter column
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(railWidth)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = railBgAlpha))
                .padding(vertical = 4.dp)
                .onSizeChanged { railHeightPx = it.height.toFloat() }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isDragging = true
                        activeSymbol = null
                        selectAtY(down.position.y)
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                break
                            }
                            selectAtY(change.position.y)
                            change.consume()
                        }

                        isDragging = false
                        activeSymbol = null
                    }
                }
        ) {
            symbols.forEach { symbol ->
                val isActive = isDragging && activeSymbol == symbol
                val isAvailable = symbol in availableSymbols
                Text(
                    text = symbol.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (isActive) 11.sp else 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = when {
                            isActive -> FontWeight.ExtraBold
                            isAvailable -> FontWeight.SemiBold
                            else -> FontWeight.Normal
                        }
                    ),
                    color = when {
                        isActive -> MaterialTheme.colorScheme.primary
                        isAvailable -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}
