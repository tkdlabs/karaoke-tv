package com.tkdlabs.karaoke.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlin.math.PI
import kotlin.math.sin

private fun pulseAngle(phase: Float): Float = phase * 2f * PI.toFloat()

/**
 * Full-screen skin background with lightweight Canvas artwork. It stays static
 * behind video surfaces; animated mode adds a subtle living pulse/drift on
 * menus, home, loading and settings screens.
 */
@Composable
fun SkinBackdrop(
    modifier: Modifier = Modifier,
    skin: KaraokeSkin = LocalKaraokeSkin.current,
    animated: Boolean = true,
) {
    val phase = if (animated) {
        val transition = rememberInfiniteTransition(label = "skinBackdrop")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "skinBackdropPhase",
        )
        value
    } else {
        0.35f
    }
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(skin.backgroundTop, skin.backgroundBottom)),
        ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (skin.effect) {
                SkinEffect.NEON -> drawNeonBackdrop(skin, phase)
                SkinEffect.ARCADE -> drawArcadeBackdrop(skin, phase)
                SkinEffect.DISCO -> drawDiscoBackdrop(skin, phase)
                SkinEffect.CLASSIC -> drawClassicBackdrop(skin, phase)
            }
        }
    }
}

private fun DrawScope.drawNeonBackdrop(skin: KaraokeSkin, phase: Float) {
    val angle = pulseAngle(phase)
    val pulsePrimary = 0.5f + 0.5f * sin(angle)
    val pulseSecondary = 0.5f + 0.5f * sin(angle + 2.2f)
    val primaryCenter = Offset(size.width * 0.88f, size.height * 0.08f)
    val secondaryCenter = Offset(size.width * 0.08f, size.height * 0.86f)
    val primaryRadius = size.width * (0.44f + 0.035f * pulsePrimary)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                skin.primary.copy(alpha = 0.20f + 0.14f * pulsePrimary),
                Color.Transparent,
            ),
            center = primaryCenter,
            radius = primaryRadius,
        ),
        radius = primaryRadius,
        center = primaryCenter,
    )
    val secondaryRadius = size.width * (0.43f + 0.03f * pulseSecondary)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                skin.secondary.copy(alpha = 0.13f + 0.11f * pulseSecondary),
                Color.Transparent,
            ),
            center = secondaryCenter,
            radius = secondaryRadius,
        ),
        radius = secondaryRadius,
        center = secondaryCenter,
    )

    // Diagonal club light beams.
    val beam = Path().apply {
        moveTo(size.width * 0.12f, 0f)
        lineTo(size.width * 0.34f, 0f)
        lineTo(size.width * 0.58f, size.height)
        lineTo(size.width * 0.24f, size.height)
        close()
    }
    drawPath(beam, color = skin.secondary.copy(alpha = 0.045f + 0.03f * pulseSecondary))
    val beam2 = Path().apply {
        moveTo(size.width * 0.72f, 0f)
        lineTo(size.width * 0.88f, 0f)
        lineTo(size.width * 0.60f, size.height)
        lineTo(size.width * 0.40f, size.height)
        close()
    }
    drawPath(beam2, color = skin.primary.copy(alpha = 0.045f + 0.035f * pulsePrimary))

    // Gently swaying, twinkling confetti pieces.
    for (i in 0 until 56) {
        val baseX = ((i * 37 + 11) % 97) / 97f
        val baseY = ((i * 61 + 23) % 89) / 89f
        val x = (baseX + sin(angle + i * 1.7f) * 0.006f) * size.width
        val y = (baseY + sin(angle * 1.0f + i * 1.1f) * 0.009f) * size.height
        val twinkle = 0.5f + 0.5f * sin(angle * 2f + i * 2.3f)
        val color = skin.sparkColors[i % skin.sparkColors.size]
            .copy(alpha = 0.24f + 0.30f * twinkle)
        val rotation = (i * 47 % 180) - 90f + sin(angle + i * 0.8f) * 18f
        if (i % 3 == 0) {
            drawCircle(color = color, radius = 3.5f + (i % 4) * 1.2f, center = Offset(x, y))
        } else {
            rotate(degrees = rotation, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x - 3f, y - 10f),
                    size = Size(6f, 20f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
            }
        }
    }
}

private fun DrawScope.drawArcadeBackdrop(skin: KaraokeSkin, phase: Float) {
    val angle = pulseAngle(phase)
    val pulse = 0.5f + 0.5f * sin(angle)
    val horizon = size.height * 0.64f
    val vanishing = Offset(size.width * 0.5f, horizon)

    // Synthwave floor grid.
    for (i in 0..12) {
        val t = i / 12f
        val y = horizon + (size.height - horizon) * (t * t)
        drawLine(
            color = skin.accent.copy(alpha = 0.06f + 0.14f * t + 0.06f * pulse * t),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 2f + 2f * t,
        )
    }
    for (i in -8..8) {
        val bottomX = size.width * 0.5f + i * size.width * 0.12f
        drawLine(
            color = skin.secondary.copy(alpha = 0.12f + 0.08f * pulse),
            start = Offset(vanishing.x, horizon),
            end = Offset(bottomX, size.height),
            strokeWidth = 2f,
        )
    }
    drawLine(
        color = skin.accent.copy(alpha = 0.30f + 0.28f * pulse),
        start = Offset(0f, horizon),
        end = Offset(size.width, horizon),
        strokeWidth = 3f,
    )

    // Twinkling pixel stars and coin blocks.
    for (i in 0 until 34) {
        val x = ((i * 53 + 7) % 101) / 101f * size.width
        val y = ((i * 29 + 13) % 57) / 57f * horizon
        val twinkle = 0.5f + 0.5f * sin(angle + i * 1.3f)
        val block = 3f + (i % 3) * 3f
        val color = skin.sparkColors[i % skin.sparkColors.size]
            .copy(alpha = 0.14f + 0.38f * twinkle)
        drawRect(color = color, topLeft = Offset(x, y), size = Size(block, block))
    }

    // Slowly drifting CRT scanlines.
    var y = (phase * 12f) % 6f
    while (y < size.height) {
        drawLine(
            color = Color.Black.copy(alpha = 0.10f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f,
        )
        y += 6f
    }
}

private fun DrawScope.drawDiscoBackdrop(skin: KaraokeSkin, phase: Float) {
    val angle = pulseAngle(phase)
    val raySway = sin(angle) * 3.5f
    val origin = Offset(size.width * 0.5f, -size.height * 0.12f)
    val rayColors = listOf(skin.primary, skin.secondary, skin.accent)
    rotate(degrees = raySway, pivot = origin) {
        for (i in 0 until 14) {
            val spread = size.width * 1.8f
            val startX = size.width * 0.5f + (i - 7) * 0.11f * size.width
            val path = Path().apply {
                moveTo(origin.x, origin.y)
                lineTo(startX - spread * 0.055f, size.height)
                lineTo(startX + spread * 0.055f, size.height)
                close()
            }
            val shimmer = 0.5f + 0.5f * sin(angle + i * 0.7f)
            val baseAlpha = if (i % 2 == 0) 0.045f + 0.035f * shimmer else 0.02f + 0.02f * shimmer
            drawPath(
                path = path,
                color = rayColors[i % rayColors.size].copy(alpha = baseAlpha),
            )
        }
    }

    // Twinkling mirror-ball sparkles scattered across the stage.
    for (i in 0 until 42) {
        val x = ((i * 43 + 17) % 103) / 103f * size.width
        val y = ((i * 71 + 5) % 97) / 97f * size.height
        val twinkle = 0.5f + 0.5f * sin(angle * 2f + i * 1.4f)
        val r = 2.2f + (i % 4) * 1.5f + twinkle * 1.4f
        val color = skin.sparkColors[i % skin.sparkColors.size]
            .copy(alpha = 0.10f + 0.45f * twinkle)
        val diamond = Path().apply {
            moveTo(x, y - r * 2.2f)
            lineTo(x + r, y)
            lineTo(x, y + r * 2.2f)
            lineTo(x - r, y)
            close()
        }
        drawPath(diamond, color = color)
    }

    // Big soft pulsing glow for the disco ball.
    val pulse = 0.5f + 0.5f * sin(angle + 1.0f)
    val radius = size.width * (0.33f + 0.025f * pulse)
    val center = Offset(size.width * 0.82f, size.height * 0.18f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                skin.primary.copy(alpha = 0.15f + 0.10f * pulse),
                Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawClassicBackdrop(skin: KaraokeSkin, phase: Float) {
    val pulse = 0.5f + 0.5f * sin(pulseAngle(phase))
    val radius = size.width * (0.54f + 0.025f * pulse)
    val center = Offset(size.width * 0.5f, size.height * 0.42f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                skin.surfaceElevated.copy(alpha = 0.38f + 0.12f * pulse),
                Color.Transparent,
            ),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/**
 * Draws a rounded gradient border whose colors cycle between the skin accents.
 * The animation state is read in the draw phase so only the border redraws.
 */
@Composable
fun Modifier.skinPulsingBorder(
    skin: KaraokeSkin = LocalKaraokeSkin.current,
    width: Dp = 2.dp,
    durationMs: Int = 4_000,
): Modifier {
    val transition = rememberInfiniteTransition(label = "skinPulsingBorder")
    val phase: State<Float> = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skinPulsingBorderPhase",
    )
    return this.drawBehind {
        val wave = 0.5f + 0.5f * sin(phase.value * 2f * PI.toFloat())
        val colors = listOf(
            lerp(skin.primary, skin.secondary, wave),
            lerp(skin.secondary, skin.accent, wave),
            lerp(skin.accent, skin.primary, wave),
            lerp(skin.primary, skin.secondary, wave),
        )
        val stroke = width.toPx()
        val radius = skin.cornerRadius.toPx()
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = colors,
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            ),
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(
                (size.width - stroke).coerceAtLeast(0f),
                (size.height - stroke).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = stroke),
        )
    }
}

@Composable
fun SkinArtwork(
    skin: KaraokeSkin = LocalKaraokeSkin.current,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(skin.artworkRes),
        contentDescription = null,
        modifier = modifier,
    )
}

@Composable
fun SkinPulseArtwork(
    skin: KaraokeSkin = LocalKaraokeSkin.current,
    modifier: Modifier = Modifier,
    minScale: Float = 0.96f,
    maxScale: Float = 1.04f,
    durationMs: Int = 2_200,
) {
    val transition = rememberInfiniteTransition(label = "skinArtworkPulse")
    val scale by transition.animateFloat(
        initialValue = minScale,
        targetValue = maxScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skinArtworkScale",
    )
    val glow by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skinArtworkAlpha",
    )
    SkinArtwork(
        skin = skin,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = glow
        },
    )
}

@Composable
fun rememberSkinPulse(durationMs: Int = 5_000): Float {
    val transition = rememberInfiniteTransition(label = "skinPulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skinPulsePhase",
    )
    return pulse
}

@Composable
fun SkinEqualizer(
    modifier: Modifier = Modifier,
    skin: KaraokeSkin = LocalKaraokeSkin.current,
    barCount: Int = 4,
    durationMs: Int = 1_100,
) {
    val transition = rememberInfiniteTransition(label = "skinEqualizer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skinEqualizerPhase",
    )
    Canvas(modifier = modifier) {
        val gap = size.width * 0.16f
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val wave = (sin((phase + i * 0.19f) * 2f * PI.toFloat()) + 1f) / 2f
            val heightFraction = (0.32f + 0.68f * wave).coerceIn(0f, 1f)
            val height = size.height * heightFraction
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = skin.sparkColors[i % skin.sparkColors.size],
                topLeft = Offset(x, size.height - height),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SkinPanel(
    modifier: Modifier = Modifier,
    skin: KaraokeSkin = LocalKaraokeSkin.current,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(skin.cardShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        skin.surface.copy(alpha = 0.94f),
                        skin.backgroundTop.copy(alpha = 0.90f),
                    ),
                ),
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(
                        skin.primary.copy(alpha = 0.70f),
                        skin.secondary.copy(alpha = 0.50f),
                        skin.accent.copy(alpha = 0.45f),
                    ),
                ),
                shape = skin.cardShape,
            )
            .padding(contentPadding),
        content = content,
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SkinChip(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKaraokeSkin.current.accent,
    filled: Boolean = false,
    skin: KaraokeSkin = LocalKaraokeSkin.current,
) {
    val backgroundColor = if (filled) color else color.copy(alpha = 0.14f)
    val contentColor = if (filled) Color(0xFF120A1E) else color
    Text(
        text = text,
        color = contentColor,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        ),
        maxLines = 1,
        modifier = modifier
            .clip(skin.chipShape)
            .background(backgroundColor)
            .border(
                width = 1.dp,
                color = if (filled) Color.Transparent else color.copy(alpha = 0.55f),
                shape = skin.chipShape,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

@Composable
fun SkinGlowRing(
    modifier: Modifier = Modifier,
    skin: KaraokeSkin = LocalKaraokeSkin.current,
) {
    Canvas(modifier = modifier) {
        val stroke = 5.dp.toPx()
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(skin.primary, skin.secondary, skin.accent, skin.primary),
            ),
            radius = size.minDimension / 2f - stroke / 2f,
            style = Stroke(width = stroke),
        )
        drawCircle(
            color = skin.onSurface.copy(alpha = 0.18f),
            radius = size.minDimension / 2f - stroke * 2.2f,
        )
    }
}
