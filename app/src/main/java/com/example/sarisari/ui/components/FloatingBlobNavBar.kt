package com.example.sarisari.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PrimaryCanvas
import com.example.ui.theme.StoreTheme
import kotlin.math.abs

data class FloatingNavItem(
    val route: String,
    val contentDescription: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * Floating segmented bottom navigation bar with:
 * - Soft vertical bottom scrim gradient so scrolled items fade cleanly behind the pill
 * - Concise 1-word labels below icons inside the floating frosted pill
 * - Physics-based dual-spring liquid blob indicator
 */
@Composable
fun FloatingBlobNavBar(
    items: List<FloatingNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var lastIndex by remember { mutableIntStateOf(selectedIndex) }
    var movingRight by remember { mutableStateOf(true) }

    if (selectedIndex != lastIndex) {
        movingRight = selectedIndex > lastIndex
        lastIndex = selectedIndex
    }

    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        PrimaryCanvas.copy(alpha = 0.85f),
                        PrimaryCanvas
                    )
                )
            )
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.12f)
                ),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(0.75.dp, StoreTheme.semantics.divider.copy(alpha = 0.9f))
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.98f),
                                StoreTheme.semantics.cardSubtle.copy(alpha = 0.35f)
                            )
                        )
                    )
                    .padding(6.dp)
            ) {
                val segmentCount = items.size.coerceAtLeast(1)
                val segmentWidth = maxWidth / segmentCount

                // Dual-spring edges create liquid stretch/squash blob physics
                val leadingSpec = spring<androidx.compose.ui.unit.Dp>(
                    dampingRatio = 0.58f,
                    stiffness = Spring.StiffnessMediumLow
                )
                val trailingSpec = spring<androidx.compose.ui.unit.Dp>(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessLow
                )

                val targetStart = segmentWidth * safeIndex
                val targetEnd = targetStart + segmentWidth

                val animatedStart by animateDpAsState(
                    targetValue = targetStart,
                    animationSpec = if (movingRight) trailingSpec else leadingSpec,
                    label = "blobStart"
                )
                val animatedEnd by animateDpAsState(
                    targetValue = targetEnd,
                    animationSpec = if (movingRight) leadingSpec else trailingSpec,
                    label = "blobEnd"
                )

                val blobLeft = minOf(animatedStart, animatedEnd)
                val blobWidth = (abs((animatedEnd - animatedStart).value)).dp
                    .coerceAtLeast(segmentWidth)

                // Slight vertical squash during elastic horizontal stretch
                val stretchRatio = (blobWidth.value / segmentWidth.value.coerceAtLeast(1f)).coerceIn(1f, 2f)
                val squashY by animateFloatAsState(
                    targetValue = (1f - (stretchRatio - 1f) * 0.14f).coerceIn(0.84f, 1f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "blobSquashY"
                )

                // Liquid physics blob indicator
                Box(
                    modifier = Modifier
                        .offset(x = blobLeft)
                        .width(blobWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleY = squashY
                        }
                        .clip(CircleShape)
                        .background(StoreTheme.semantics.brandContainer)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == safeIndex
                        val itemTint by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "navTint_$index"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.06f else 0.96f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "navScale_$index"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp))
                                .semantics {
                                    selected = isSelected
                                    contentDescription = item.contentDescription
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab
                                ) {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(index)
                                }
                                .testTag("nav_${item.route}"),
                            contentAlignment = Alignment.Center
                        ) {
                            val iconVector = if (isSelected) item.selectedIcon else item.unselectedIcon
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (item.badgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ) {
                                                Text(
                                                    text = item.badgeCount.coerceAtMost(99).toString(),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = iconVector,
                                            contentDescription = null,
                                            tint = itemTint,
                                            modifier = Modifier
                                                .size(21.dp)
                                                .graphicsLayer {
                                                    scaleX = iconScale
                                                    scaleY = iconScale
                                                }
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = null,
                                        tint = itemTint,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.contentDescription,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        letterSpacing = 0.sp
                                    ),
                                    color = itemTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
