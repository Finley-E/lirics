package com.example.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LivingAvatar(
    modifier: Modifier = Modifier,
    state: CompanionState,
    expression: String // "idle", "happy", "sad", "tired", "dancing", "sleeping"
) {
    // 1. Setup continuous state transitions
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_loop")

    // Breathing scale: loops continuously (slower for sleeping)
    val breathingDuration = if (expression == "sleeping") 3500 else 2000
    val breathingScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(breathingDuration, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )

    // Dancing offset & rotation: active only when thriving/dancing
    val dancePeriod = 450
    val bounceY by infiniteTransition.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(dancePeriod, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce"
    )
    val danceRotate by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(dancePeriod, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dance_rotate"
    )

    // Trembling/Slight shaking offset: active when critical or sad
    val trembleX by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(70, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tremble"
    )

    // Sleep "Zzz" drifting animation coordinates
    val zLift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -60f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = EraseEase),
            repeatMode = RepeatMode.Restart
        ),
        label = "z_drift"
    )

    // Easing structure for drifting
    val zAlpha = 1.0f - (zLift / -60f)

    // Map states directly to color tokens
    val neonColor = when (state) {
        CompanionState.THRIVING -> Color(0xFF00FFFF)  // Neon Cyan
        CompanionState.STABLE -> Color(0xFFFFBF00)    // Amber
        CompanionState.STRUGGLING -> Color(0xFF4D79FF) // Dim Blue
        CompanionState.CRITICAL -> Color(0xFF808080)   // Grayscale Slate
    }

    val glowBrush = Brush.radialGradient(
        colors = listOf(neonColor.copy(alpha = 0.35f), Color.Transparent),
        radius = 320f
    )

    // Main Draw Canvas
    Canvas(modifier = modifier) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val baseRadius = size.minDimension / 3.2f

        // Apply dynamic translation and rotation depending on companion expression
        var currentYOffset = 0f
        var currentRotation = 0f

        when (expression) {
            "dancing" -> {
                currentYOffset = bounceY
                currentRotation = danceRotate
            }
            "sad", "critical" -> {
                // Sinks/droops down + trembles
                currentYOffset = 15f + trembleX
            }
            "sleeping" -> {
                // Placed down/neutral
                currentYOffset = 10f
            }
            "tired" -> {
                currentYOffset = 8f
            }
        }

        // Draw glowing background aura if thriving
        if (state == CompanionState.THRIVING) {
            drawCircle(
                brush = glowBrush,
                radius = baseRadius * 2.2f,
                center = Offset(centerX, centerY + currentYOffset)
            )
        }

        translate(top = currentYOffset) {
            rotate(degrees = currentRotation, pivot = Offset(centerX, centerY)) {
                
                // Draw Limbs (Arms & Legs)
                val strokeWidth = 5.dp.toPx()
                val limbColor = neonColor.copy(alpha = 0.85f)

                // Legs - dynamic posture
                if (expression == "sleeping") {
                    // Tucked legs
                    drawLine(limbColor, Offset(centerX - baseRadius * 0.4f, centerY + baseRadius), Offset(centerX - baseRadius * 0.1f, centerY + baseRadius), strokeWidth, StrokeCap.Round)
                    drawLine(limbColor, Offset(centerX + baseRadius * 0.1f, centerY + baseRadius), Offset(centerX + baseRadius * 0.4f, centerY + baseRadius), strokeWidth, StrokeCap.Round)
                } else {
                    val legAngle = if (expression == "dancing") bounceY * 0.5f else 0f
                    // Left leg
                    drawLine(
                        color = limbColor,
                        start = Offset(centerX - baseRadius * 0.4f, centerY + baseRadius * 0.8f),
                        end = Offset(centerX - baseRadius * 0.4f - legAngle * 0.5f, centerY + baseRadius * 1.2f),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                    // Right leg
                    drawLine(
                        color = limbColor,
                        start = Offset(centerX + baseRadius * 0.4f, centerY + baseRadius * 0.8f),
                        end = Offset(centerX + baseRadius * 0.4f + legAngle * 0.5f, centerY + baseRadius * 1.2f),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }

                // Arms - happy high arms, drooping sad arms, standard side arms
                when (expression) {
                    "dancing", "happy" -> {
                        // High raised waving arms
                        drawLine(limbColor, Offset(centerX - baseRadius * 0.8f, centerY), Offset(centerX - baseRadius * 1.2f, centerY - baseRadius * 0.6f), strokeWidth, StrokeCap.Round)
                        drawLine(limbColor, Offset(centerX + baseRadius * 0.8f, centerY), Offset(centerX + baseRadius * 1.2f, centerY - baseRadius * 0.6f), strokeWidth, StrokeCap.Round)
                    }
                    "sad", "critical", "tired" -> {
                        // Drooped slouched arms
                        drawLine(limbColor, Offset(centerX - baseRadius * 0.8f, centerY), Offset(centerX - baseRadius * 1.1f, centerY + baseRadius * 0.4f), strokeWidth, StrokeCap.Round)
                        drawLine(limbColor, Offset(centerX + baseRadius * 0.8f, centerY), Offset(centerX + baseRadius * 1.1f, centerY + baseRadius * 0.4f), strokeWidth, StrokeCap.Round)
                    }
                    else -> {
                        // Relaxed side arms
                        drawLine(limbColor, Offset(centerX - baseRadius * 0.8f, centerY), Offset(centerX - baseRadius * 1.2f, centerY + baseRadius * 0.1f), strokeWidth, StrokeCap.Round)
                        drawLine(limbColor, Offset(centerX + baseRadius * 0.8f, centerY), Offset(centerX + baseRadius * 1.2f, centerY + baseRadius * 0.1f), strokeWidth, StrokeCap.Round)
                    }
                }

                // Draw Core Geometric Hexagon Body
                val hexRadius = baseRadius * breathingScale
                val bodyPath = Path().apply {
                    for (i in 0 until 6) {
                        val angleDeg = i * 60 - 30 // pointy-topped math
                        val angleRad = Math.toRadians(angleDeg.toDouble())
                        val x = centerX + hexRadius * cos(angleRad).toFloat()
                        val y = centerY + hexRadius * sin(angleRad).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }

                // Draw Hexagon interior fill with elegant gradient
                val fillGradient = Brush.verticalGradient(
                    colors = listOf(
                        neonColor.copy(alpha = 0.25f),
                        neonColor.copy(alpha = 0.05f)
                    )
                )
                drawPath(path = bodyPath, brush = fillGradient)

                // Draw high-contrast sharp outer border
                drawPath(path = bodyPath, color = neonColor, style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round))

                // DRAW FACIAL FEATURES
                val eyeSpacing = baseRadius * 0.35f
                val eyeY = centerY - baseRadius * 0.15f
                val eyeWidth = 8.dp.toPx()

                when (expression) {
                    "sleeping" -> {
                        // sleeping slits: _ _
                        drawLine(neonColor, Offset(centerX - eyeSpacing - eyeWidth, eyeY), Offset(centerX - eyeSpacing + eyeWidth, eyeY), 3.5.dp.toPx(), StrokeCap.Round)
                        drawLine(neonColor, Offset(centerX + eyeSpacing - eyeWidth, eyeY), Offset(centerX + eyeSpacing + eyeWidth, eyeY), 3.5.dp.toPx(), StrokeCap.Round)
                        
                        // Draw sleep "Zzz" drifting above top right
                        drawContext.canvas.nativeCanvas.apply {
                            val paint = android.graphics.Paint().apply {
                                color = ndColorToNative(neonColor.copy(alpha = zAlpha))
                                textSize = 14.dp.toPx()
                                typeface = android.graphics.Typeface.MONOSPACE
                                isAntiAlias = true
                            }
                            drawText("z", centerX + baseRadius * 0.8f + zLift * 0.2f, centerY - baseRadius * 1.1f + zLift, paint)
                            drawText("Z", centerX + baseRadius * 1.0f + (zLift + 10f) * 0.25f, centerY - baseRadius * 1.3f + zLift * 0.9f, paint)
                        }
                    }
                    "happy", "dancing" -> {
                        // dynamic happy arches ^ ^
                        val lPath = Path().apply {
                            moveTo(centerX - eyeSpacing - eyeWidth, eyeY + eyeWidth * 0.5f)
                            quadraticTo(centerX - eyeSpacing, eyeY - eyeWidth * 0.5f, centerX - eyeSpacing + eyeWidth, eyeY + eyeWidth * 0.5f)
                        }
                        val rPath = Path().apply {
                            moveTo(centerX + eyeSpacing - eyeWidth, eyeY + eyeWidth * 0.5f)
                            quadraticTo(centerX + eyeSpacing, eyeY - eyeWidth * 0.5f, centerX + eyeSpacing + eyeWidth, eyeY + eyeWidth * 0.5f)
                        }
                        drawPath(lPath, neonColor, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
                        drawPath(rPath, neonColor, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))

                        // Happy cute circular open mouth
                        drawCircle(neonColor, radius = 5.dp.toPx(), center = Offset(centerX, centerY + baseRadius * 0.15f))
                    }
                    "sad", "critical" -> {
                        // dead/sad cross eyes X X
                        val crossSize = 6.dp.toPx()
                        // Left eye cross
                        drawLine(neonColor, Offset(centerX - eyeSpacing - crossSize, eyeY - crossSize), Offset(centerX - eyeSpacing + crossSize, eyeY + crossSize), 3.dp.toPx(), StrokeCap.Round)
                        drawLine(neonColor, Offset(centerX - eyeSpacing - crossSize, eyeY + crossSize), Offset(centerX - eyeSpacing + crossSize, eyeY - crossSize), 3.dp.toPx(), StrokeCap.Round)
                        // Right eye cross
                        drawLine(neonColor, Offset(centerX + eyeSpacing - crossSize, eyeY - crossSize), Offset(centerX + eyeSpacing + crossSize, eyeY + crossSize), 3.dp.toPx(), StrokeCap.Round)
                        drawLine(neonColor, Offset(centerX + eyeSpacing - crossSize, eyeY + crossSize), Offset(centerX + eyeSpacing + crossSize, eyeY - crossSize), 3.dp.toPx(), StrokeCap.Round)

                        // Sad drooping curved mouth
                        val mouthPath = Path().apply {
                            moveTo(centerX - 10.dp.toPx(), centerY + baseRadius * 0.25f)
                            quadraticTo(centerX, centerY + baseRadius * 0.12f, centerX + 10.dp.toPx(), centerY + baseRadius * 0.25f)
                        }
                        drawPath(mouthPath, neonColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    }
                    "tired" -> {
                        // half lidded flat lines
                        drawLine(neonColor, Offset(centerX - eyeSpacing - eyeWidth, eyeY), Offset(centerX - eyeSpacing + eyeWidth, eyeY), 3.5.dp.toPx(), StrokeCap.Round)
                        drawLine(neonColor, Offset(centerX + eyeSpacing - eyeWidth, eyeY), Offset(centerX + eyeSpacing + eyeWidth, eyeY), 3.5.dp.toPx(), StrokeCap.Round)
                        // Droopy little rectangular eyes below
                        drawRect(neonColor.copy(alpha = 0.3f), Offset(centerX - eyeSpacing - eyeWidth * 0.8f, eyeY), Size(eyeWidth * 1.6f, 6.dp.toPx()))
                        drawRect(neonColor.copy(alpha = 0.3f), Offset(centerX + eyeSpacing - eyeWidth * 0.8f, eyeY), Size(eyeWidth * 1.6f, 6.dp.toPx()))

                        // Boring flat mouth
                        drawLine(neonColor, Offset(centerX - 6.dp.toPx(), centerY + baseRadius * 0.2f), Offset(centerX + 6.dp.toPx(), centerY + baseRadius * 0.2f), 3.dp.toPx(), StrokeCap.Round)
                    }
                    else -> {
                        // NORMAL IDLE: beautiful glowing hollow circular eyes
                        drawCircle(neonColor, radius = 5.dp.toPx(), center = Offset(centerX - eyeSpacing, eyeY))
                        drawCircle(neonColor, radius = 5.dp.toPx(), center = Offset(centerX + eyeSpacing, eyeY))

                        // Normal slight smile mouth
                        val smilePath = Path().apply {
                            moveTo(centerX - 8.dp.toPx(), centerY + baseRadius * 0.15f)
                            quadraticTo(centerX, centerY + baseRadius * 0.25f, centerX + 8.dp.toPx(), centerY + baseRadius * 0.15f)
                        }
                        drawPath(smilePath, neonColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
        }
    }
}

// Custom Easing structure for drift Zzz
val EraseEase = Easing { fraction ->
    fraction * fraction
}

// Convert Compose color to native paint color
private fun ndColorToNative(c: Color): Int {
    return android.graphics.Color.argb(
        (c.alpha * 255).toInt(),
        (c.red * 255).toInt(),
        (c.green * 255).toInt(),
        (c.blue * 255).toInt()
    )
}
