package com.saimway.superlearning.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saimway.superlearning.domain.DeadlineUrgency
import com.saimway.superlearning.ui.theme.LocalSuperTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun BouncyGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp = 20.dp,
    borderColor: Color? = null,
    containerColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalSuperTokens.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "cardScale",
    )

    val shape = RoundedCornerShape(cornerRadius)
    val bg = containerColor ?: tokens.surfaceCard
    val stroke = borderColor ?: tokens.borderSubtle

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, stroke),
    ) {
        Box(content = content)
    }
}

@Composable
fun TactileGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val tokens = LocalSuperTokens.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "btnScale",
    )

    val base = accentColor ?: tokens.accentPrimary
    val bgBrush = if (enabled) {
        Brush.horizontalGradient(listOf(base, base.copy(alpha = 0.78f)))
    } else {
        Brush.horizontalGradient(listOf(tokens.borderSubtle, tokens.borderSubtle))
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.25f) else Color.Transparent,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            leadingIcon?.invoke()
            Text(
                text = text,
                color = if (enabled) tokens.bgDeep else tokens.textMuted,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                letterSpacing = 0.4.sp,
            )
        }
    }
}

@Composable
fun RollingCounterText(
    targetValue: Int,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    style: TextStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold),
    color: Color? = null,
) {
    val tokens = LocalSuperTokens.current
    val animated by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "rollingInt",
    )
    Text(
        text = "$prefix$animated$suffix",
        modifier = modifier,
        color = color ?: tokens.textPrimary,
        style = style.copy(fontFeatureSettings = "tnum"),
    )
}

@Composable
fun LiquidProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    fillColor: Color? = null,
    trackColor: Color? = null,
) {
    val tokens = LocalSuperTokens.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "liquidWidth",
    )
    val transition = rememberInfiniteTransition(label = "liquidShimmer")
    val shimmerX by transition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerOffset",
    )

    val mainFill = fillColor ?: tokens.accentPrimary
    val bgTrack = trackColor ?: tokens.bgDeep.copy(alpha = 0.7f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = bgTrack,
            cornerRadius = radius,
        )
        val fillWidth = size.width * animatedProgress
        if (fillWidth > 2f) {
            val shimmerStart = fillWidth * (shimmerX - 0.25f)
            val shimmerEnd = fillWidth * (shimmerX + 0.25f)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        mainFill.copy(alpha = 0.85f),
                        Color.White.copy(alpha = 0.65f),
                        mainFill,
                    ),
                    start = Offset(shimmerStart, 0f),
                    end = Offset(shimmerEnd, size.height),
                ),
                size = Size(fillWidth, size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
fun AnimatedFireOrb(
    streakDays: Int,
    hasShield: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val tokens = LocalSuperTokens.current
    val transition = rememberInfiniteTransition(label = "firePulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "flameBeat",
    )
    val sparkPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sparkOrbit",
    )

    val coreColor = if (streakDays > 0) tokens.fireFlame else tokens.textMuted
    val haloColor = if (hasShield) tokens.shieldCyan else coreColor

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h * 0.56f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    haloColor.copy(alpha = 0.36f + 0.14f * pulse),
                    Color.Transparent,
                ),
                center = center,
                radius = w * 0.55f,
            ),
            radius = w * 0.55f,
            center = center,
        )

        if (hasShield) {
            drawCircle(
                color = tokens.shieldCyan.copy(alpha = 0.55f),
                radius = w * 0.42f,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        val sway = sin(sparkPhase) * w * 0.04f
        val flamePath = Path().apply {
            moveTo(w * 0.50f + sway, h * 0.12f - pulse * h * 0.04f)
            cubicTo(
                w * 0.76f, h * 0.36f,
                w * 0.80f, h * 0.72f,
                w * 0.50f, h * 0.86f,
            )
            cubicTo(
                w * 0.20f, h * 0.72f,
                w * 0.24f, h * 0.36f,
                w * 0.50f + sway, h * 0.12f - pulse * h * 0.04f,
            )
            close()
        }
        drawPath(
            path = flamePath,
            brush = Brush.verticalGradient(
                colors = listOf(tokens.coinGold, coreColor),
            ),
        )

        val innerPath = Path().apply {
            moveTo(w * 0.50f - sway * 0.5f, h * 0.42f)
            cubicTo(w * 0.63f, h * 0.58f, w * 0.63f, h * 0.78f, w * 0.50f, h * 0.84f)
            cubicTo(w * 0.37f, h * 0.78f, w * 0.37f, h * 0.58f, w * 0.50f - sway * 0.5f, h * 0.42f)
            close()
        }
        drawPath(innerPath, color = Color(0xFFFFF59D).copy(alpha = 0.9f))
    }
}

@Composable
fun CoinEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    val tokens = LocalSuperTokens.current
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFF59D), tokens.coinGold, Color(0xFFFF8F00)),
                center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
            ),
            radius = r,
            center = center,
        )
        drawCircle(
            color = Color(0xFFFFECB3).copy(alpha = 0.7f),
            radius = r * 0.72f,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        val bolt = Path().apply {
            moveTo(center.x + r * 0.12f, center.y - r * 0.42f)
            lineTo(center.x - r * 0.22f, center.y + r * 0.05f)
            lineTo(center.x + r * 0.03f, center.y + r * 0.05f)
            lineTo(center.x - r * 0.12f, center.y + r * 0.42f)
            lineTo(center.x + r * 0.24f, center.y - r * 0.05f)
            lineTo(center.x - r * 0.02f, center.y - r * 0.05f)
            close()
        }
        drawPath(bolt, color = Color(0xFF5D3A00))
    }
}

@Composable
fun ParkinsonCountdownRing(
    remainingFraction: Float,
    countdownText: String,
    urgency: DeadlineUrgency,
    modifier: Modifier = Modifier,
    ringSize: Dp = 112.dp,
    subLabel: String = "LEFT",
) {
    val tokens = LocalSuperTokens.current
    val targetColor = when (urgency) {
        DeadlineUrgency.CRITICAL -> tokens.dangerCrimson
        DeadlineUrgency.FOCUSED -> tokens.fireFlame
        DeadlineUrgency.EXPIRED -> tokens.dangerCrimson
        DeadlineUrgency.CALM -> tokens.accentPrimary
    }
    val ringColor by animateColorAsState(targetColor, tween(450), label = "ringCol")
    val animProgress by animateFloatAsState(
        targetValue = remainingFraction.coerceIn(0f, 1f),
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "ringProg",
    )

    val transition = rememberInfiniteTransition(label = "ringPulse")
    val criticalPulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "critPulse",
    )

    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 8.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)

            drawArc(
                color = tokens.borderSubtle.copy(alpha = 0.5f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            val activeAlpha = if (urgency == DeadlineUrgency.CRITICAL) criticalPulse else 1f
            drawArc(
                color = ringColor.copy(alpha = activeAlpha),
                startAngle = -90f,
                sweepAngle = 360f * animProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = countdownText,
                color = ringColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (countdownText.length > 9) 12.sp else 14.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            Text(
                text = subLabel,
                color = tokens.textMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }
    }
}

private data class BurstParticle(
    val angleRad: Float,
    val speedFactor: Float,
    val radiusDp: Float,
    val colorIndex: Int,
)

@Composable
fun ParticleCelebrationOverlay(
    burstTrigger: Int,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalSuperTokens.current
    val progress = remember { Animatable(1f) }
    val particles = remember(burstTrigger) {
        if (burstTrigger == 0) {
            emptyList()
        } else {
            val rng = Random(burstTrigger * 7919)
            List(38) {
                BurstParticle(
                    angleRad = rng.nextFloat() * (2f * PI.toFloat()),
                    speedFactor = 0.4f + rng.nextFloat() * 0.9f,
                    radiusDp = 3f + rng.nextFloat() * 4.5f,
                    colorIndex = rng.nextInt(4),
                )
            }
        }
    }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 1050, easing = FastOutSlowInEasing))
        }
    }

    if (particles.isNotEmpty() && progress.value < 0.99f) {
        val p = progress.value
        val palette = listOf(tokens.coinGold, tokens.accentPrimary, tokens.successMint, tokens.fireFlame)
        Canvas(modifier = modifier.fillMaxSize()) {
            val origin = Offset(size.width / 2f, size.height * 0.36f)
            val maxDist = size.minDimension * 0.55f
            particles.forEach { pt ->
                val dist = maxDist * pt.speedFactor * p
                val x = origin.x + cos(pt.angleRad) * dist
                val y = origin.y + sin(pt.angleRad) * dist + (p * p * 120f)
                val alpha = (1f - p).coerceIn(0f, 1f)
                drawCircle(
                    color = palette[pt.colorIndex].copy(alpha = alpha),
                    radius = pt.radiusDp.dp.toPx() * (1f - p * 0.35f),
                    center = Offset(x, y),
                )
            }
        }
    }
}

@Composable
fun AmbientBackdropGlow(modifier: Modifier = Modifier) {
    val tokens = LocalSuperTokens.current
    val transition = rememberInfiniteTransition(label = "ambientBreath")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glowShift",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = tokens.bgDeep)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tokens.accentPrimary.copy(alpha = 0.11f + 0.04f * shift),
                    Color.Transparent,
                ),
                center = Offset(size.width * (0.2f + 0.15f * shift), size.height * 0.12f),
                radius = size.width * 0.85f,
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * (0.2f + 0.15f * shift), size.height * 0.12f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tokens.accentSecondary.copy(alpha = 0.09f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.85f, size.height * 0.82f),
                radius = size.width * 0.75f,
            ),
            radius = size.width * 0.75f,
            center = Offset(size.width * 0.85f, size.height * 0.82f),
        )
    }
}
