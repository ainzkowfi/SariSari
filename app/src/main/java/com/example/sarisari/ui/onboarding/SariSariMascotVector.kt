package com.example.sarisari.ui.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StoreTheme

enum class MascotMood(val description: String) {
    WELCOME_WAVE("Friendly sari-sari storefront mascot waving hello"),
    STORE_SIGN("Sari-sari mascot holding a store nameplate tag"),
    SCANNER_CUE("Sari-sari mascot holding a barcode scanner with sound waves"),
    PERMISSIONS_SHIELD("Sari-sari mascot with a checkmark shield and camera badge"),
    SHELF_STOCK("Sari-sari mascot with a parcel box ready to stock shelves"),
    LEDGER_NOTE("Sari-sari mascot with a neat credit notebook and checkmark")
}

@Composable
fun SariSariMascotVector(
    mood: MascotMood,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    val colorScheme = MaterialTheme.colorScheme
    val semantics = StoreTheme.semantics
    val infiniteTransition = rememberInfiniteTransition(label = "mascot_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_bob"
    )

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = mood.description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val s = (size.value / 156f).coerceIn(0.55f, 1.35f)
            val bobPx = (floatOffset * s).dp.toPx()

            val primary = colorScheme.primary
            val primarySoft = semantics.brandContainer
            val surface = colorScheme.surface
            val canvasBg = colorScheme.background
            val ink = colorScheme.onSurface
            val inkMuted = colorScheme.onSurfaceVariant
            val outline = semantics.divider
            val amber = semantics.warning
            val amberSoft = semantics.warningContainer
            val profit = semantics.profit
            val profitSoft = semantics.profitContainer
            val blush = semantics.dangerContainer

            // Soft circular aura behind the mascot
            val haloColor = when (mood) {
                MascotMood.WELCOME_WAVE -> primarySoft
                MascotMood.STORE_SIGN -> amberSoft
                MascotMood.SCANNER_CUE -> primarySoft
                MascotMood.PERMISSIONS_SHIELD -> profitSoft
                MascotMood.SHELF_STOCK -> amberSoft
                MascotMood.LEDGER_NOTE -> primarySoft
            }
            drawCircle(
                color = haloColor,
                radius = w * 0.42f,
                center = Offset(w * 0.5f, h * 0.51f)
            )
            drawCircle(
                color = outline.copy(alpha = 0.7f),
                radius = w * 0.45f,
                center = Offset(w * 0.5f, h * 0.51f),
                style = Stroke(width = (1.5f * s).dp.toPx())
            )

            // Ground shadow
            drawOval(
                color = ink.copy(alpha = 0.08f),
                topLeft = Offset(w * 0.25f, h * 0.85f),
                size = Size(w * 0.50f, h * 0.06f)
            )

            // Storefront kiosk dimensions (affected by gentle vertical float)
            val bodyLeft = w * 0.24f
            val bodyTop = h * 0.27f + bobPx
            val bodyWidth = w * 0.52f
            val bodyHeight = h * 0.52f
            val strokePx = (2f * s).dp.toPx()

            // Kiosk main body
            drawRoundRect(
                color = surface,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyWidth, bodyHeight),
                cornerRadius = CornerRadius((18f * s).dp.toPx(), (18f * s).dp.toPx())
            )
            drawRoundRect(
                color = ink.copy(alpha = 0.16f),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyWidth, bodyHeight),
                cornerRadius = CornerRadius((18f * s).dp.toPx(), (18f * s).dp.toPx()),
                style = Stroke(width = strokePx)
            )

            // Cozy counter window inside kiosk
            val winLeft = bodyLeft + bodyWidth * 0.13f
            val winTop = bodyTop + bodyHeight * 0.28f
            val winWidth = bodyWidth * 0.74f
            val winHeight = bodyHeight * 0.46f
            drawRoundRect(
                color = canvasBg,
                topLeft = Offset(winLeft, winTop),
                size = Size(winWidth, winHeight),
                cornerRadius = CornerRadius((12f * s).dp.toPx(), (12f * s).dp.toPx())
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(winLeft, winTop),
                size = Size(winWidth, winHeight),
                cornerRadius = CornerRadius((12f * s).dp.toPx(), (12f * s).dp.toPx()),
                style = Stroke(width = (1.2f * s).dp.toPx())
            )

            // Counter ledge sill below window
            val sillTop = winTop + winHeight - (2f * s).dp.toPx()
            drawRoundRect(
                color = amber,
                topLeft = Offset(winLeft - (5f * s).dp.toPx(), sillTop),
                size = Size(winWidth + (10f * s).dp.toPx(), (8f * s).dp.toPx()),
                cornerRadius = CornerRadius((4f * s).dp.toPx(), (4f * s).dp.toPx())
            )

            // Striped scalloped sari-sari awning across the top
            drawStripedAwning(
                left = bodyLeft - w * 0.04f,
                top = bodyTop - h * 0.06f,
                width = bodyWidth + w * 0.08f,
                height = h * 0.145f,
                stripeA = primary,
                stripeB = amberSoft,
                borderColor = ink.copy(alpha = 0.18f),
                scale = s
            )

            // Cheerful mascot face inside the counter window
            val faceCenterX = winLeft + winWidth * 0.5f
            val eyeY = winTop + winHeight * 0.43f
            val eyeOffset = winWidth * 0.21f
            val eyeRadius = (3.6f * s).dp.toPx()

            // Rosy cheeks
            drawOval(
                color = blush,
                topLeft = Offset(faceCenterX - eyeOffset - (7f * s).dp.toPx(), eyeY + (3f * s).dp.toPx()),
                size = Size((9f * s).dp.toPx(), (5.5f * s).dp.toPx())
            )
            drawOval(
                color = blush,
                topLeft = Offset(faceCenterX + eyeOffset - (2f * s).dp.toPx(), eyeY + (3f * s).dp.toPx()),
                size = Size((9f * s).dp.toPx(), (5.5f * s).dp.toPx())
            )

            // Eyes with specular highlights
            drawCircle(color = ink, radius = eyeRadius, center = Offset(faceCenterX - eyeOffset, eyeY))
            drawCircle(color = ink, radius = eyeRadius, center = Offset(faceCenterX + eyeOffset, eyeY))
            drawCircle(
                color = Color.White,
                radius = eyeRadius * 0.36f,
                center = Offset(faceCenterX - eyeOffset - (1f * s).dp.toPx(), eyeY - (1f * s).dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = eyeRadius * 0.36f,
                center = Offset(faceCenterX + eyeOffset - (1f * s).dp.toPx(), eyeY - (1f * s).dp.toPx())
            )

            // Happy smile
            val smilePath = Path().apply {
                val smileW = winWidth * 0.22f
                val smileY = eyeY + (5f * s).dp.toPx()
                moveTo(faceCenterX - smileW * 0.5f, smileY)
                quadraticTo(faceCenterX, smileY + (8f * s).dp.toPx(), faceCenterX + smileW * 0.5f, smileY)
            }
            drawPath(
                path = smilePath,
                color = ink,
                style = Stroke(width = (2.2f * s).dp.toPx(), cap = StrokeCap.Round)
            )

            // Step-specific contextual props & sparkles
            when (mood) {
                MascotMood.WELCOME_WAVE -> {
                    // Friendly waving arm on left
                    val armPath = Path().apply {
                        moveTo(bodyLeft + (2f * s).dp.toPx(), bodyTop + bodyHeight * 0.55f)
                        quadraticTo(
                            bodyLeft - w * 0.08f,
                            bodyTop + bodyHeight * 0.44f,
                            bodyLeft - w * 0.11f,
                            bodyTop + bodyHeight * 0.26f
                        )
                    }
                    drawPath(
                        path = armPath,
                        color = primary,
                        style = Stroke(width = (6f * s).dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = amberSoft,
                        radius = (5.5f * s).dp.toPx(),
                        center = Offset(bodyLeft - w * 0.115f, bodyTop + bodyHeight * 0.24f)
                    )
                    drawCircle(
                        color = amber,
                        radius = (5.5f * s).dp.toPx(),
                        center = Offset(bodyLeft - w * 0.115f, bodyTop + bodyHeight * 0.24f),
                        style = Stroke(width = (1.6f * s).dp.toPx())
                    )
                    // Sparkle star top-right
                    drawSparkle(
                        center = Offset(w * 0.82f, h * 0.24f + bobPx * 0.6f),
                        radius = (7f * s).dp.toPx(),
                        color = amber
                    )
                    drawCircle(
                        color = primary,
                        radius = (3f * s).dp.toPx(),
                        center = Offset(w * 0.17f, h * 0.25f - bobPx * 0.5f)
                    )
                }

                MascotMood.STORE_SIGN -> {
                    // Hanging store nameplate badge on front lower-right
                    val tagLeft = bodyLeft + bodyWidth * 0.56f
                    val tagTop = bodyTop + bodyHeight * 0.72f
                    val tagWidth = w * 0.28f
                    val tagHeight = h * 0.14f
                    drawRoundRect(
                        color = surface,
                        topLeft = Offset(tagLeft, tagTop),
                        size = Size(tagWidth, tagHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(tagLeft, tagTop),
                        size = Size(tagWidth, tagHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    // Tag eyelet hole & simulated lettering lines
                    drawCircle(
                        color = amber,
                        radius = 2.4.dp.toPx(),
                        center = Offset(tagLeft + 7.dp.toPx(), tagTop + tagHeight * 0.5f)
                    )
                    drawLine(
                        color = primary,
                        start = Offset(tagLeft + 14.dp.toPx(), tagTop + tagHeight * 0.40f),
                        end = Offset(tagLeft + tagWidth - 7.dp.toPx(), tagTop + tagHeight * 0.40f),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = inkMuted.copy(alpha = 0.55f),
                        start = Offset(tagLeft + 14.dp.toPx(), tagTop + tagHeight * 0.66f),
                        end = Offset(tagLeft + tagWidth - 13.dp.toPx(), tagTop + tagHeight * 0.66f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawSparkle(
                        center = Offset(w * 0.18f, h * 0.34f + bobPx * 0.5f),
                        radius = 6.dp.toPx(),
                        color = amber
                    )
                }

                MascotMood.SCANNER_CUE -> {
                    // Soundwave arcs top-right
                    val waveCenter = Offset(w * 0.80f, h * 0.33f + bobPx * 0.5f)
                    drawArc(
                        color = primary,
                        startAngle = -45f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(waveCenter.x - 10.dp.toPx(), waveCenter.y - 10.dp.toPx()),
                        size = Size(20.dp.toPx(), 20.dp.toPx()),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = amber,
                        startAngle = -45f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = Offset(waveCenter.x - 16.dp.toPx(), waveCenter.y - 16.dp.toPx()),
                        size = Size(32.dp.toPx(), 32.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Barcode pill badge lower-left
                    val cardLeft = w * 0.13f
                    val cardTop = h * 0.60f + bobPx * 0.5f
                    val cardW = w * 0.24f
                    val cardH = h * 0.15f
                    drawRoundRect(
                        color = surface,
                        topLeft = Offset(cardLeft, cardTop),
                        size = Size(cardW, cardH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(cardLeft, cardTop),
                        size = Size(cardW, cardH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    // Mini barcode bars + laser line
                    val barXs = listOf(0.24f, 0.38f, 0.50f, 0.66f, 0.78f)
                    barXs.forEachIndexed { idx, frac ->
                        val bx = cardLeft + cardW * frac
                        drawLine(
                            color = ink,
                            start = Offset(bx, cardTop + 4.dp.toPx()),
                            end = Offset(bx, cardTop + cardH - 4.dp.toPx()),
                            strokeWidth = if (idx % 2 == 0) 2.2.dp.toPx() else 1.2.dp.toPx()
                        )
                    }
                    drawLine(
                        color = amber,
                        start = Offset(cardLeft + 3.dp.toPx(), cardTop + cardH * 0.5f),
                        end = Offset(cardLeft + cardW - 3.dp.toPx(), cardTop + cardH * 0.5f),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                MascotMood.PERMISSIONS_SHIELD -> {
                    // Camera badge top-left
                    val camLeft = w * 0.13f
                    val camTop = h * 0.24f + bobPx * 0.6f
                    val camSize = 26.dp.toPx()
                    drawRoundRect(
                        color = surface,
                        topLeft = Offset(camLeft, camTop),
                        size = Size(camSize, camSize * 0.80f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(camLeft, camTop),
                        size = Size(camSize, camSize * 0.80f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    drawCircle(
                        color = primary,
                        radius = 4.5.dp.toPx(),
                        center = Offset(camLeft + camSize * 0.5f, camTop + camSize * 0.40f)
                    )

                    // Checkmark shield lower-right
                    val shieldCenter = Offset(w * 0.77f, h * 0.70f + bobPx * 0.4f)
                    val sw = 26.dp.toPx()
                    val sh = 30.dp.toPx()
                    val shieldPath = Path().apply {
                        moveTo(shieldCenter.x, shieldCenter.y - sh * 0.5f)
                        lineTo(shieldCenter.x + sw * 0.5f, shieldCenter.y - sh * 0.26f)
                        lineTo(shieldCenter.x + sw * 0.42f, shieldCenter.y + sh * 0.18f)
                        quadraticTo(shieldCenter.x, shieldCenter.y + sh * 0.52f, shieldCenter.x, shieldCenter.y + sh * 0.52f)
                        quadraticTo(
                            shieldCenter.x,
                            shieldCenter.y + sh * 0.52f,
                            shieldCenter.x - sw * 0.42f,
                            shieldCenter.y + sh * 0.18f
                        )
                        lineTo(shieldCenter.x - sw * 0.5f, shieldCenter.y - sh * 0.26f)
                        close()
                    }
                    drawPath(path = shieldPath, color = profit)
                    drawPath(
                        path = shieldPath,
                        color = Color.White,
                        style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                    )
                    val checkPath = Path().apply {
                        moveTo(shieldCenter.x - 5.dp.toPx(), shieldCenter.y + 0.5.dp.toPx())
                        lineTo(shieldCenter.x - 1.dp.toPx(), shieldCenter.y + 4.5.dp.toPx())
                        lineTo(shieldCenter.x + 6.dp.toPx(), shieldCenter.y - 3.5.dp.toPx())
                    }
                    drawPath(
                        path = checkPath,
                        color = Color.White,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                MascotMood.SHELF_STOCK -> {
                    // Neat parcel box on lower-right with a tiny sparkle on top-left
                    val boxW = (28f * s).dp.toPx()
                    val boxH = (24f * s).dp.toPx()
                    val boxLeft = w * 0.68f
                    val boxTop = h * 0.62f + bobPx * 0.5f
                    drawRoundRect(
                        color = amberSoft,
                        topLeft = Offset(boxLeft, boxTop),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius((6f * s).dp.toPx(), (6f * s).dp.toPx())
                    )
                    drawRoundRect(
                        color = amber,
                        topLeft = Offset(boxLeft, boxTop),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius((6f * s).dp.toPx(), (6f * s).dp.toPx()),
                        style = Stroke(width = (1.8f * s).dp.toPx())
                    )
                    // Box tape stripe
                    drawRoundRect(
                        color = primary.copy(alpha = 0.85f),
                        topLeft = Offset(boxLeft + boxW * 0.36f, boxTop),
                        size = Size(boxW * 0.28f, boxH * 0.42f),
                        cornerRadius = CornerRadius((2f * s).dp.toPx(), (2f * s).dp.toPx())
                    )
                    // Floating plus pill top-right
                    val badgeCenter = Offset(w * 0.82f, h * 0.24f + bobPx * 0.6f)
                    drawCircle(color = profit, radius = (10f * s).dp.toPx(), center = badgeCenter)
                    drawLine(
                        color = Color.White,
                        start = Offset(badgeCenter.x - (4f * s).dp.toPx(), badgeCenter.y),
                        end = Offset(badgeCenter.x + (4f * s).dp.toPx(), badgeCenter.y),
                        strokeWidth = (2.2f * s).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(badgeCenter.x, badgeCenter.y - (4f * s).dp.toPx()),
                        end = Offset(badgeCenter.x, badgeCenter.y + (4f * s).dp.toPx()),
                        strokeWidth = (2.2f * s).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawSparkle(
                        center = Offset(w * 0.17f, h * 0.30f - bobPx * 0.4f),
                        radius = (6f * s).dp.toPx(),
                        color = amber
                    )
                }

                MascotMood.LEDGER_NOTE -> {
                    // Clean mini notebook badge lower-right
                    val padW = (24f * s).dp.toPx()
                    val padH = (28f * s).dp.toPx()
                    val padLeft = w * 0.70f
                    val padTop = h * 0.60f + bobPx * 0.4f
                    drawRoundRect(
                        color = surface,
                        topLeft = Offset(padLeft, padTop),
                        size = Size(padW, padH),
                        cornerRadius = CornerRadius((6f * s).dp.toPx(), (6f * s).dp.toPx())
                    )
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(padLeft, padTop),
                        size = Size(padW, padH),
                        cornerRadius = CornerRadius((6f * s).dp.toPx(), (6f * s).dp.toPx()),
                        style = Stroke(width = (1.8f * s).dp.toPx())
                    )
                    val lineInset = (5f * s).dp.toPx()
                    drawLine(
                        color = primary,
                        start = Offset(padLeft + lineInset, padTop + padH * 0.32f),
                        end = Offset(padLeft + padW - lineInset, padTop + padH * 0.32f),
                        strokeWidth = (2f * s).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = inkMuted.copy(alpha = 0.55f),
                        start = Offset(padLeft + lineInset, padTop + padH * 0.54f),
                        end = Offset(padLeft + padW - lineInset * 1.4f, padTop + padH * 0.54f),
                        strokeWidth = (1.8f * s).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = profit,
                        start = Offset(padLeft + lineInset, padTop + padH * 0.76f),
                        end = Offset(padLeft + padW - lineInset * 1.1f, padTop + padH * 0.76f),
                        strokeWidth = (2f * s).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawSparkle(
                        center = Offset(w * 0.18f, h * 0.28f + bobPx * 0.5f),
                        radius = (5.5f * s).dp.toPx(),
                        color = primary
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawStripedAwning(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    stripeA: Color,
    stripeB: Color,
    borderColor: Color,
    scale: Float = 1f
) {
    val stripes = 5
    val stripeWidth = width / stripes
    val scallopRadius = stripeWidth * 0.5f
    val rectHeight = (height - scallopRadius * 0.65f).coerceAtLeast(height * 0.55f)

    for (i in 0 until stripes) {
        val sx = left + i * stripeWidth
        val color = if (i % 2 == 0) stripeA else stripeB
        val path = Path().apply {
            moveTo(sx, top)
            lineTo(sx + stripeWidth, top)
            lineTo(sx + stripeWidth, top + rectHeight)
            arcTo(
                rect = Rect(
                    left = sx,
                    top = top + rectHeight - scallopRadius * 0.85f,
                    right = sx + stripeWidth,
                    bottom = top + rectHeight + scallopRadius * 0.85f
                ),
                startAngleDegrees = 0f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            close()
        }
        drawPath(path = path, color = color)
    }

    drawRoundRect(
        color = borderColor,
        topLeft = Offset(left, top),
        size = Size(width, rectHeight),
        cornerRadius = CornerRadius((8f * scale).dp.toPx(), (8f * scale).dp.toPx()),
        style = Stroke(width = (1.5f * scale).dp.toPx())
    )
}

private fun DrawScope.drawSparkle(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
