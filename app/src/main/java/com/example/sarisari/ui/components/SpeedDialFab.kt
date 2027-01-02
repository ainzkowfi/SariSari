package com.example.sarisari.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StoreTheme

data class SpeedDialAction(
    val label: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconContainerColor: Color,
    val testTag: String,
    val contentDescription: String = label,
    val badgeCount: Int = 0,
    val onClick: () -> Unit
)

/**
 * Full-screen dimmed scrim + polished expandable actions menu anchored above the
 * primary Scan FAB. Uses a MoreHoriz icon (morphing to Close) instead of +.
 */
@Composable
fun SpeedDialOverlay(
    expanded: Boolean,
    actions: List<SpeedDialAction>,
    mainFabTestTag: String,
    mainFabContentDescription: String,
    bottomInset: Dp,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    endPadding: Dp = 24.dp,
    mainFabSize: Dp = 48.dp,
    mainFabShape: Shape = RoundedCornerShape(16.dp),
    mainFabContainerColor: Color = MaterialTheme.colorScheme.surface,
    mainFabContentColor: Color = MaterialTheme.colorScheme.onSurface,
    mainFabBorder: BorderStroke? = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
    mainFabElevation: Dp = 3.dp,
    mainFabIcon: ImageVector = Icons.Rounded.MoreHoriz
) {
    BackHandler(enabled = expanded) {
        onExpandedChange(false)
    }

    val transition = updateTransition(targetState = expanded, label = "speedDialTransition")
    val scrimProgress by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 200) },
        label = "scrimProgress"
    ) { isOpen -> if (isOpen) 1f else 0f }

    val density = LocalDensity.current
    val slideOffsetPx = remember(density) { with(density) { 18.dp.toPx() } }
    val showMenuLayer = expanded || scrimProgress > 0.01f

    Box(modifier = modifier.fillMaxSize()) {
        // Full-screen dimmed backdrop; tapping outside dismisses the menu
        if (showMenuLayer) {
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimProgress }
                    .background(Color(0xFF161513).copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onExpandedChange(false) }
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = endPadding, bottom = bottomInset)
        ) {
            if (showMenuLayer) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    actions.forEachIndexed { index, action ->
                        val reverseIndex = actions.lastIndex - index
                        val itemProgress by transition.animateFloat(
                            transitionSpec = {
                                if (targetState) {
                                    spring(
                                        dampingRatio = 0.72f,
                                        stiffness = 460f - (reverseIndex * 45f)
                                    )
                                } else {
                                    tween(durationMillis = 120 + reverseIndex * 20)
                                }
                            },
                            label = "dialItem_$index"
                        ) { isOpen -> if (isOpen) 1f else 0f }

                        SpeedDialActionRow(
                            action = action,
                            progress = itemProgress,
                            slideOffsetPx = slideOffsetPx,
                            endBadgePadding = ((mainFabSize - 36.dp) / 2).coerceAtLeast(6.dp),
                            onClick = {
                                onExpandedChange(false)
                                action.onClick()
                            }
                        )
                    }
                }
            }

            Surface(
                onClick = { onExpandedChange(!expanded) },
                shape = mainFabShape,
                color = mainFabContainerColor,
                contentColor = mainFabContentColor,
                border = mainFabBorder,
                tonalElevation = 0.dp,
                shadowElevation = if (expanded) 0.dp else mainFabElevation,
                modifier = Modifier
                    .size(mainFabSize)
                    .testTag(mainFabTestTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = expanded,
                        transitionSpec = {
                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.75f))
                                .togetherWith(fadeOut(tween(100)))
                        },
                        label = "menuFabIcon"
                    ) { isOpen ->
                        Icon(
                            imageVector = if (isOpen) Icons.Rounded.Close else mainFabIcon,
                            contentDescription = if (isOpen) "Close actions" else mainFabContentDescription,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedDialActionRow(
    action: SpeedDialAction,
    progress: Float,
    slideOffsetPx: Float,
    endBadgePadding: Dp,
    onClick: () -> Unit
) {
    val clampedAlpha = progress.coerceIn(0f, 1f)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, StoreTheme.semantics.divider),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .graphicsLayer {
                alpha = clampedAlpha
                translationY = (1f - progress) * slideOffsetPx
                val s = 0.92f + 0.08f * progress
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(1f, 0.5f)
            }
            .height(52.dp)
            .testTag(action.testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 18.dp, end = endBadgePadding)
        ) {
            Text(
                text = action.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (action.badgeCount > 0) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = if (action.badgeCount > 99) "99+" else action.badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = action.iconContainerColor,
                        shape = RoundedCornerShape(11.dp)
                    )
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.contentDescription,
                    tint = action.iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
