package com.lumilith.camera.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumilith.camera.R
import kotlinx.coroutines.delay

/**
 * One-time launch announcement dialog transitioning smoothly from the legacy
 * Halide mark/wordmark to the new Lumilith iris emblem and brushed-gold name.
 */
@Composable
fun RebrandNoticeDialog(
    onDismiss: () -> Unit,
) {
    val transition = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(420L)
        transition.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
        )
    }

    val p = transition.value
    val oldAlpha = (1f - (p * 1.45f)).coerceIn(0f, 1f)
    val newAlpha = ((p - 0.25f) * 1.35f).coerceIn(0f, 1f)
    val oldScale = 1f - 0.28f * p
    val newScale = 0.72f + 0.28f * p
    val oldRotate = -55f * p
    val newRotate = -90f * (1f - p)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD907080A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 390.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF17181B), Color(0xFF0E0F12)),
                    ),
                )
                .border(1.dp, Color(0xFF3A352A), RoundedCornerShape(22.dp))
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Animated emblem cross-morph
            Box(
                modifier = Modifier
                    .size(128.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0x33D99B38), Color(0x000E0F12)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (oldAlpha > 0.01f) {
                    Image(
                        painter = painterResource(R.drawable.legacy_brand_mark),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(92.dp)
                            .alpha(oldAlpha)
                            .scale(oldScale)
                            .rotate(oldRotate),
                    )
                }
                if (newAlpha > 0.01f) {
                    Image(
                        painter = painterResource(R.drawable.lumilith_iris_logo),
                        contentDescription = "Lumilith iris logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(108.dp)
                            .alpha(newAlpha)
                            .scale(newScale)
                            .rotate(newRotate),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Animated name transition
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (oldAlpha > 0.01f) {
                    Text(
                        text = "HALIDE",
                        color = Color(0xFFA7A298).copy(alpha = oldAlpha),
                        fontSize = 22.sp,
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 5.sp,
                    )
                }
                if (newAlpha > 0.01f) {
                    Text(
                        text = "LUMILITH",
                        color = Color(0xFFE5BE72).copy(alpha = newAlpha),
                        fontSize = 24.sp,
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 5.5.sp,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Halide is now called Lumilith.",
                color = K1000EngravedWhite,
                fontSize = 15.sp,
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Same tactile film engine, with new short LUM_ filenames, GPU effects, double exposure, and automatic archive compatibility.",
                color = Color(0xFFA4A7AE),
                fontSize = 12.sp,
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.1.sp,
                textAlign = TextAlign.Center,
                maxLines = 4,
            )

            Spacer(Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFD6A84E), Color(0xFFE9C77B)),
                        ),
                    )
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "GOT IT",
                    color = Color(0xFF14120D),
                    fontSize = 13.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                )
            }
        }
    }
}
