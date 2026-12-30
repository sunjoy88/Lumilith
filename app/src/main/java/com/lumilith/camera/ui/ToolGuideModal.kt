package com.lumilith.camera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * First-run illustrated guide for Dolly Zoom (reopenable anytime from the '?' rail button).
 */
@Composable
fun DollyZoomGuideOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToolGuideCardOverlay(
        eyebrow = "VIDEO TOOL GUIDE",
        title = "DOLLY ZOOM",
        subtitle = "Keep your subject the same size while the background warps in perspective.",
        steps = listOf(
            "Tap your subject to lock sharp focus tracking." to "Tracks smoothly as distance changes.",
            "Press GO and physically pull the phone back while zooming in — or walk in while zooming out." to "Match your pace to the duration timer.",
            "Tap ⇄ Reverse to flip direction, or ⚙ Settings to tune Start, End, Duration & Ease." to "Default: widest lens → 3.0x in 3.5s.",
        ),
        illustration = { DollyZoomDiagram(modifier = Modifier.fillMaxWidth().height(126.dp)) },
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

/**
 * First-run illustrated guide for Double Exposure (reopenable anytime from the '?' rail button).
 */
@Composable
fun DoubleExposureGuideOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ToolGuideCardOverlay(
        eyebrow = "PHOTO TOOL GUIDE",
        title = "DOUBLE EXPOSURE",
        subtitle = "Layer two separate exposures in-camera with an exact ghost alignment overlay.",
        steps = listOf(
            "Shoot Frame 1 — bold silhouettes, skies, or high-contrast subjects blend best." to "Orientation locks automatically for alignment.",
            "Frame 2 displays Frame 1 across the exact viewfinder area and aspect ratio." to "Compose your second subject directly inside it.",
            "Switch blend modes (Screen, Average, Add) or tap RESET anytime before shooting Frame 2." to "Both exposures combine instantly into one JPEG.",
        ),
        illustration = { DoubleExposureDiagram(modifier = Modifier.fillMaxWidth().height(126.dp)) },
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

@Composable
private fun ToolGuideCardOverlay(
    eyebrow: String,
    title: String,
    subtitle: String,
    steps: List<Pair<String, String>>,
    illustration: @Composable () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val cardShape = RoundedCornerShape(20.dp)
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(cardShape)
                .background(Color(0xF6121418))
                .border(1.dp, Color(0xFF2D323A), cardShape)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = eyebrow,
                    color = K1000WarmAmber,
                    fontSize = 9.5.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                )
                Text(
                    text = title,
                    color = K1000EngravedWhite,
                    fontSize = 24.sp,
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                )
                Text(
                    text = subtitle,
                    color = K1000MutedInk,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0C0F))
                    .border(1.dp, Color(0xFF232830), RoundedCornerShape(14.dp))
                    .padding(10.dp),
            ) {
                illustration()
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                steps.forEachIndexed { idx, (headline, detail) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(K1000WarmAmber.copy(alpha = 0.16f))
                                .border(1.dp, K1000WarmAmber.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${idx + 1}",
                                color = K1000WarmAmber,
                                fontSize = 10.sp,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = headline,
                                color = K1000EngravedWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 16.sp,
                            )
                            Text(
                                text = detail,
                                color = K1000MutedInk,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(K1000WarmAmber)
                    .clickable(role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "GOT IT",
                    color = K1000OnWarmAmber,
                    fontSize = 12.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
            }
        }
    }
}

@Composable
private fun DollyZoomDiagram(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.52f
        val amber = K1000WarmAmber
        val white = K1000EngravedWhite
        val muted = Color(0xFF5D6673)
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

        // Background horizon & mountains (subtle perspective cue)
        val mountain = Path().apply {
            moveTo(w * 0.72f, h * 0.82f)
            lineTo(w * 0.80f, h * 0.34f)
            lineTo(w * 0.88f, h * 0.62f)
            lineTo(w * 0.94f, h * 0.28f)
            lineTo(w * 0.98f, h * 0.82f)
        }
        drawPath(mountain, color = muted.copy(alpha = 0.55f), style = Stroke(width = 1.6.dp.toPx()))

        // Camera FOV cone (wide dashed -> narrow amber)
        drawLine(
            color = muted.copy(alpha = 0.7f),
            start = Offset(w * 0.22f, cy),
            end = Offset(w * 0.70f, h * 0.14f),
            strokeWidth = 1.3.dp.toPx(),
            pathEffect = dash,
        )
        drawLine(
            color = muted.copy(alpha = 0.7f),
            start = Offset(w * 0.22f, cy),
            end = Offset(w * 0.70f, h * 0.90f),
            strokeWidth = 1.3.dp.toPx(),
            pathEffect = dash,
        )
        drawLine(
            color = amber.copy(alpha = 0.85f),
            start = Offset(w * 0.42f, cy),
            end = Offset(w * 0.70f, h * 0.28f),
            strokeWidth = 1.6.dp.toPx(),
        )
        drawLine(
            color = amber.copy(alpha = 0.85f),
            start = Offset(w * 0.42f, cy),
            end = Offset(w * 0.70f, h * 0.76f),
            strokeWidth = 1.6.dp.toPx(),
        )

        // Subject silhouette with AF lock brackets
        val sx = w * 0.68f
        drawCircle(color = white, radius = 9.dp.toPx(), center = Offset(sx, cy - 11.dp.toPx()), style = Stroke(1.8.dp.toPx()))
        drawArc(
            color = white,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(sx - 14.dp.toPx(), cy + 1.dp.toPx()),
            size = Size(28.dp.toPx(), 24.dp.toPx()),
            style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round),
        )
        // AF focus lock reticle
        val boxS = 40.dp.toPx()
        val bl = sx - boxS / 2f
        val bt = cy - boxS / 2f + 2.dp.toPx()
        val corner = 8.dp.toPx()
        val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(amber, Offset(bl, bt), Offset(bl + corner, bt), stroke.width)
        drawLine(amber, Offset(bl, bt), Offset(bl, bt + corner), stroke.width)
        drawLine(amber, Offset(bl + boxS, bt), Offset(bl + boxS - corner, bt), stroke.width)
        drawLine(amber, Offset(bl + boxS, bt), Offset(bl + boxS, bt + corner), stroke.width)
        drawLine(amber, Offset(bl, bt + boxS), Offset(bl + corner, bt + boxS), stroke.width)
        drawLine(amber, Offset(bl, bt + boxS), Offset(bl, bt + boxS - corner), stroke.width)
        drawLine(amber, Offset(bl + boxS, bt + boxS), Offset(bl + boxS - corner, bt + boxS), stroke.width)
        drawLine(amber, Offset(bl + boxS, bt + boxS), Offset(bl + boxS, bt + boxS - corner), stroke.width)

        // Phone icon (pulled back position)
        drawRoundRect(
            color = white,
            topLeft = Offset(w * 0.14f, cy - 20.dp.toPx()),
            size = Size(20.dp.toPx(), 40.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(2.dp.toPx()),
        )
        // Ghost start phone icon
        drawRoundRect(
            color = muted.copy(alpha = 0.7f),
            topLeft = Offset(w * 0.36f, cy - 16.dp.toPx()),
            size = Size(16.dp.toPx(), 32.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(1.3.dp.toPx(), pathEffect = dash),
        )

        // Bidirectional motion arrow between phone positions
        val ay = cy + 32.dp.toPx()
        drawLine(amber, Offset(w * 0.12f, ay), Offset(w * 0.42f, ay), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(amber, Offset(w * 0.12f, ay), Offset(w * 0.16f, ay - 5.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(amber, Offset(w * 0.12f, ay), Offset(w * 0.16f, ay + 5.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(amber, Offset(w * 0.42f, ay), Offset(w * 0.38f, ay - 5.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(amber, Offset(w * 0.42f, ay), Offset(w * 0.38f, ay + 5.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun DoubleExposureDiagram(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.50f
        val amber = K1000WarmAmber
        val white = K1000EngravedWhite
        val frameW = 54.dp.toPx()
        val frameH = 68.dp.toPx()

        // Frame 1 (portrait silhouette)
        val f1x = w * 0.12f
        val fy = cy - frameH / 2f
        drawRoundRect(
            color = white.copy(alpha = 0.8f),
            topLeft = Offset(f1x, fy),
            size = Size(frameW, frameH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(1.8.dp.toPx()),
        )
        drawCircle(color = white, radius = 8.dp.toPx(), center = Offset(f1x + frameW * 0.5f, fy + frameH * 0.38f), style = Stroke(1.6.dp.toPx()))
        drawArc(
            color = white,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(f1x + frameW * 0.2f, fy + frameH * 0.52f),
            size = Size(frameW * 0.6f, frameH * 0.36f),
            style = Stroke(1.6.dp.toPx()),
        )

        // '+' operator
        val px = w * 0.355f
        drawLine(amber, Offset(px - 6.dp.toPx(), cy), Offset(px + 6.dp.toPx(), cy), 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(amber, Offset(px, cy - 6.dp.toPx()), Offset(px, cy + 6.dp.toPx()), 2.dp.toPx(), cap = StrokeCap.Round)

        // Frame 2 (mountains / texture)
        val f2x = w * 0.42f
        drawRoundRect(
            color = amber.copy(alpha = 0.85f),
            topLeft = Offset(f2x, fy),
            size = Size(frameW, frameH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(1.8.dp.toPx()),
        )
        val ridge = Path().apply {
            moveTo(f2x + 6.dp.toPx(), fy + frameH - 12.dp.toPx())
            lineTo(f2x + 20.dp.toPx(), fy + frameH * 0.38f)
            lineTo(f2x + 32.dp.toPx(), fy + frameH * 0.60f)
            lineTo(f2x + 41.dp.toPx(), fy + frameH * 0.30f)
            lineTo(f2x + frameW - 6.dp.toPx(), fy + frameH - 12.dp.toPx())
        }
        drawPath(ridge, color = amber, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))

        // '=' operator
        val ex = w * 0.655f
        drawLine(white, Offset(ex - 6.dp.toPx(), cy - 3.dp.toPx()), Offset(ex + 6.dp.toPx(), cy - 3.dp.toPx()), 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(white, Offset(ex - 6.dp.toPx(), cy + 3.dp.toPx()), Offset(ex + 6.dp.toPx(), cy + 3.dp.toPx()), 2.dp.toPx(), cap = StrokeCap.Round)

        // Combined exposure frame
        val f3x = w * 0.72f
        drawRoundRect(
            color = amber.copy(alpha = 0.14f),
            topLeft = Offset(f3x, fy),
            size = Size(frameW, frameH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
        drawRoundRect(
            color = amber,
            topLeft = Offset(f3x, fy),
            size = Size(frameW, frameH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(2.dp.toPx()),
        )
        val mergedRidge = Path().apply {
            moveTo(f3x + 6.dp.toPx(), fy + frameH - 12.dp.toPx())
            lineTo(f3x + 20.dp.toPx(), fy + frameH * 0.38f)
            lineTo(f3x + 32.dp.toPx(), fy + frameH * 0.60f)
            lineTo(f3x + 41.dp.toPx(), fy + frameH * 0.30f)
            lineTo(f3x + frameW - 6.dp.toPx(), fy + frameH - 12.dp.toPx())
        }
        drawPath(mergedRidge, color = amber.copy(alpha = 0.72f), style = Stroke(1.5.dp.toPx()))
        drawCircle(color = white, radius = 8.dp.toPx(), center = Offset(f3x + frameW * 0.5f, fy + frameH * 0.38f), style = Stroke(1.6.dp.toPx()))
        drawArc(
            color = white,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(f3x + frameW * 0.2f, fy + frameH * 0.52f),
            size = Size(frameW * 0.6f, frameH * 0.36f),
            style = Stroke(1.6.dp.toPx()),
        )
    }
}
