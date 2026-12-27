package com.tkdlabs.karaoke.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.tkdlabs.karaoke.data.TransitionConfig
import com.tkdlabs.karaoke.ui.theme.LocalKaraokeSkin
import com.tkdlabs.karaoke.ui.theme.SkinGlowRing
import com.tkdlabs.karaoke.util.TransitionChimes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val MAX_READY_WAIT_MS = 10_000
private val PI_F = Math.PI.toFloat()

private const val SPARK_COLOR_COUNT = 4

private enum class SparkleStyle {
    GOLDEN_WAVE,
    STAR_TWINKLE,
    RADIAL_BURST,
}

private data class BurstSpark(
    val cosAngle: Float,
    val sinAngle: Float,
    val speed: Float,
    val gravity: Float,
    val startOffset: Float,
    val radiusDp: Float,
    val delay: Float,
    val lifetime: Float,
    val colorIndex: Int,
    val isStar: Boolean,
)

private data class GlitterParticle(
    val x: Float,
    val y: Float,
    val driftX: Float,
    val driftY: Float,
    val radiusDp: Float,
    val delay: Float,
    val lifetime: Float,
    val colorIndex: Int,
    val twinklePhase: Float,
    val soft: Boolean,
)

private data class GlitterStar(
    val x: Float,
    val y: Float,
    val driftX: Float,
    val driftY: Float,
    val sizeDp: Float,
    val delay: Float,
    val lifetime: Float,
    val colorIndex: Int,
    val twinklePhase: Float,
)

private sealed interface SparkleScene {
    data class Wave(
        val particles: List<GlitterParticle>,
        val stars: List<GlitterStar>,
    ) : SparkleScene

    data class Twinkle(
        val particles: List<GlitterParticle>,
        val stars: List<GlitterStar>,
    ) : SparkleScene

    data class Burst(
        val sparks: List<BurstSpark>,
    ) : SparkleScene
}

private fun sinF(value: Float): Float = sin(value.toDouble()).toFloat()
private fun cosF(value: Float): Float = cos(value.toDouble()).toFloat()

private fun cubicBezier(t: Float, p0: Float, p1: Float, p2: Float, p3: Float): Float {
    val u = 1f - t
    return u * u * u * p0 + 3f * u * u * t * p1 + 3f * u * t * t * p2 + t * t * t * p3
}

private fun wavePoint(along: Float, strand: Float): Offset {
    val x = cubicBezier(along, -0.04f, 0.32f, 0.48f, 1.04f)
    val baseY = cubicBezier(along, 0.84f, 1.04f, 0.06f, 0.18f)
    val y = baseY + strand * 0.08f + sinF(along * 17f + strand * 5.2f) * 0.02f
    return Offset(x, y)
}

private fun resolveStyle(config: TransitionConfig, trigger: Int): SparkleStyle =
    when (config.sparkleVariant.lowercase()) {
        "wave" -> SparkleStyle.GOLDEN_WAVE
        "stars" -> SparkleStyle.STAR_TWINKLE
        "burst" -> SparkleStyle.RADIAL_BURST
        else -> {
            val styles = SparkleStyle.entries
            styles[((trigger - 1) % styles.size + styles.size) % styles.size]
        }
    }

private fun generateSparkleScene(style: SparkleStyle, seed: Long): SparkleScene =
    when (style) {
        SparkleStyle.GOLDEN_WAVE -> generateWaveScene(seed)
        SparkleStyle.STAR_TWINKLE -> generateTwinkleScene(seed)
        SparkleStyle.RADIAL_BURST -> generateBurstScene(seed)
    }

private fun generateWaveScene(seed: Long): SparkleScene.Wave {
    val random = Random(seed)
    val particles = List(240) {
        val along = 0.02f + random.nextFloat() * 0.94f
        val strand = (random.nextFloat() + random.nextFloat()) - 1f
        val point = wavePoint(along, strand)
        val delay = (along * 0.30f + random.nextFloat() * 0.10f).coerceAtMost(0.65f)
        val lifetime = (0.42f + random.nextFloat() * 0.28f).coerceAtMost(0.96f - delay)
        GlitterParticle(
            x = point.x + (random.nextFloat() - 0.5f) * 0.05f,
            y = point.y + (random.nextFloat() - 0.5f) * 0.05f,
            driftX = (random.nextFloat() - 0.5f) * 0.02f,
            driftY = -0.015f - random.nextFloat() * 0.04f,
            radiusDp = if (random.nextFloat() < 0.12f) {
                3f + random.nextFloat() * 2.5f
            } else {
                0.7f + random.nextFloat() * 1.8f
            },
            delay = delay,
            lifetime = lifetime.coerceAtLeast(0.25f),
            colorIndex = random.nextInt(SPARK_COLOR_COUNT),
            twinklePhase = random.nextFloat() * 6.28f,
            soft = random.nextFloat() < 0.10f,
        )
    }
    val stars = List(18) {
        val along = 0.05f + random.nextFloat() * 0.90f
        val strand = random.nextFloat() * 2f - 1f
        val point = wavePoint(along, strand)
        val delay = (along * 0.28f + random.nextFloat() * 0.10f).coerceAtMost(0.55f)
        val lifetime = (0.38f + random.nextFloat() * 0.32f).coerceAtMost(0.96f - delay)
        GlitterStar(
            x = point.x + (random.nextFloat() - 0.5f) * 0.05f,
            y = point.y + (random.nextFloat() - 0.5f) * 0.05f,
            driftX = (random.nextFloat() - 0.5f) * 0.012f,
            driftY = -0.015f - random.nextFloat() * 0.025f,
            sizeDp = 6f + random.nextFloat() * 14f,
            delay = delay,
            lifetime = lifetime.coerceAtLeast(0.25f),
            colorIndex = random.nextInt(SPARK_COLOR_COUNT),
            twinklePhase = random.nextFloat() * 6.28f,
        )
    }
    return SparkleScene.Wave(particles, stars)
}

private fun generateTwinkleScene(seed: Long): SparkleScene.Twinkle {
    val random = Random(seed)
    val particles = List(170) {
        val delay = random.nextFloat() * 0.35f
        val lifetime = (0.45f + random.nextFloat() * 0.35f).coerceAtMost(0.98f - delay)
        GlitterParticle(
            x = random.nextFloat(),
            y = random.nextFloat(),
            driftX = (random.nextFloat() - 0.5f) * 0.03f,
            driftY = -0.04f - random.nextFloat() * 0.08f,
            radiusDp = if (random.nextFloat() < 0.08f) {
                3f + random.nextFloat() * 3f
            } else {
                0.6f + random.nextFloat() * 1.7f
            },
            delay = delay,
            lifetime = lifetime.coerceAtLeast(0.25f),
            colorIndex = random.nextInt(SPARK_COLOR_COUNT),
            twinklePhase = random.nextFloat() * 6.28f,
            soft = random.nextFloat() < 0.12f,
        )
    }
    val stars = List(26) {
        val delay = random.nextFloat() * 0.40f
        val lifetime = (0.40f + random.nextFloat() * 0.35f).coerceAtMost(0.98f - delay)
        GlitterStar(
            x = 0.04f + random.nextFloat() * 0.92f,
            y = 0.06f + random.nextFloat() * 0.88f,
            driftX = (random.nextFloat() - 0.5f) * 0.02f,
            driftY = -0.03f - random.nextFloat() * 0.05f,
            sizeDp = 5f + random.nextFloat() * 15f,
            delay = delay,
            lifetime = lifetime.coerceAtLeast(0.25f),
            colorIndex = random.nextInt(SPARK_COLOR_COUNT),
            twinklePhase = random.nextFloat() * 6.28f,
        )
    }
    return SparkleScene.Twinkle(particles, stars)
}

private fun generateBurstScene(seed: Long): SparkleScene.Burst {
    val random = Random(seed)
    val sparks = List(96) {
        val angle = random.nextFloat() * 2f * PI_F
        val delay = random.nextFloat() * 0.18f
        val lifetime = (0.55f + random.nextFloat() * 0.3f).coerceAtMost(1f - delay)
        BurstSpark(
            cosAngle = cosF(angle),
            sinAngle = sinF(angle),
            speed = 0.35f + random.nextFloat() * 0.9f,
            gravity = 0.25f + random.nextFloat() * 0.35f,
            startOffset = random.nextFloat() * 0.04f,
            radiusDp = 1.2f + random.nextFloat() * 2.6f,
            delay = delay,
            lifetime = lifetime,
            colorIndex = random.nextInt(SPARK_COLOR_COUNT),
            isStar = random.nextFloat() < 0.18f,
        )
    }
    return SparkleScene.Burst(sparks)
}

private fun buildStarPath(cx: Float, cy: Float, radius: Float): Path = Path().apply {
    moveTo(cx, cy - radius)
    quadraticBezierTo(cx, cy, cx + radius, cy)
    quadraticBezierTo(cx, cy, cx, cy + radius)
    quadraticBezierTo(cx, cy, cx - radius, cy)
    quadraticBezierTo(cx, cy, cx, cy - radius)
    close()
}

private fun DrawScope.drawGlitterParticle(
    particle: GlitterParticle,
    progress: Float,
    colors: List<Color>,
) {
    val local = (progress - particle.delay) / particle.lifetime
    if (local <= 0f || local >= 1f) return

    val fade = sinF(PI_F * local)
    val twinkle = 0.65f + 0.35f * sinF(local * 18f + particle.twinklePhase)
    val alpha = (fade * twinkle).coerceIn(0f, 1f)
    val x = (particle.x + particle.driftX * local) * size.width
    val y = (particle.y + particle.driftY * local) * size.height
    val radius = particle.radiusDp.dp.toPx() * (0.8f + 0.4f * twinkle)
    val color = colors[particle.colorIndex % colors.size]

    if (particle.soft) {
        drawCircle(
            color = color.copy(alpha = alpha * 0.22f),
            radius = radius * 3f,
            center = Offset(x, y),
        )
    } else {
        drawCircle(
            color = color.copy(alpha = alpha * 0.25f),
            radius = radius * 2.6f,
            center = Offset(x, y),
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.85f),
            radius = radius * 0.9f,
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawGlitterStar(
    star: GlitterStar,
    progress: Float,
    colors: List<Color>,
) {
    val local = (progress - star.delay) / star.lifetime
    if (local <= 0f || local >= 1f) return

    val fade = sinF(PI_F * local)
    val twinkle = 0.7f + 0.3f * sinF(local * 16f + star.twinklePhase)
    val alpha = (fade * twinkle).coerceIn(0f, 1f)
    val x = (star.x + star.driftX * local) * size.width
    val y = (star.y + star.driftY * local) * size.height
    val radius = star.sizeDp.dp.toPx() * (0.6f + 0.4f * twinkle)
    val color = colors[star.colorIndex % colors.size]

    drawCircle(
        color = color.copy(alpha = alpha * 0.15f),
        radius = radius * 1.9f,
        center = Offset(x, y),
    )
    drawCircle(
        color = color.copy(alpha = alpha * 0.28f),
        radius = radius * 0.85f,
        center = Offset(x, y),
    )
    drawPath(
        path = buildStarPath(x, y, radius),
        color = color.copy(alpha = alpha),
    )
    drawPath(
        path = buildStarPath(x, y, radius * 0.42f),
        color = Color.White.copy(alpha = alpha * 0.85f),
    )
}

private fun DrawScope.drawWaveRibbon(
    progress: Float,
    envelope: Float,
    colors: List<Color>,
) {
    val sweep = (progress / 0.62f).coerceIn(0f, 1f)
    if (sweep <= 0f || envelope <= 0f) return

    val field = minOf(size.width, size.height)
    val strands = floatArrayOf(-0.65f, 0f, 0.65f)
    val segments = 48
    val first = colors.getOrElse(0) { Color(0xFFFFD700) }
    val second = colors.getOrElse(1) { Color(0xFFFFC44D) }
    val third = colors.getOrElse(2) { Color(0xFFFFF4C2) }
    for (strand in strands) {
        val path = Path()
        val step = sweep / segments
        for (i in 0..segments) {
            val point = wavePoint(i * step, strand)
            val x = point.x * size.width
            val y = point.y * size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = first.copy(alpha = envelope * 0.045f),
            style = Stroke(width = field * 0.15f, cap = StrokeCap.Round),
        )
        drawPath(
            path = path,
            color = second.copy(alpha = envelope * 0.10f),
            style = Stroke(width = field * 0.065f, cap = StrokeCap.Round),
        )
        drawPath(
            path = path,
            color = third.copy(alpha = envelope * 0.18f),
            style = Stroke(width = field * 0.022f, cap = StrokeCap.Round),
        )
    }

    val head = wavePoint(sweep, 0f)
    val headX = head.x * size.width
    val headY = head.y * size.height
    drawCircle(
        color = third.copy(alpha = envelope * 0.35f),
        radius = field * 0.05f,
        center = Offset(headX, headY),
    )
    drawCircle(
        color = Color.White.copy(alpha = envelope * 0.7f),
        radius = field * 0.012f,
        center = Offset(headX, headY),
    )
}

private fun DrawScope.drawWave(
    scene: SparkleScene.Wave,
    progress: Float,
    colors: List<Color>,
) {
    val envelope = sinF(PI_F * progress).coerceIn(0f, 1f)
    drawWaveRibbon(progress, envelope, colors)
    for (particle in scene.particles) {
        drawGlitterParticle(particle, progress, colors)
    }
    for (star in scene.stars) {
        drawGlitterStar(star, progress, colors)
    }
}

private fun DrawScope.drawTwinkle(
    scene: SparkleScene.Twinkle,
    progress: Float,
    colors: List<Color>,
) {
    for (particle in scene.particles) {
        drawGlitterParticle(particle, progress, colors)
    }
    for (star in scene.stars) {
        drawGlitterStar(star, progress, colors)
    }
}

private fun DrawScope.drawBurst(
    scene: SparkleScene.Burst,
    progress: Float,
    colors: List<Color>,
) {
    val centerX = size.width * 0.5f
    val centerY = size.height * 0.48f
    val field = minOf(size.width, size.height)

    for (spark in scene.sparks) {
        val local = (progress - spark.delay) / spark.lifetime
        if (local <= 0f || local >= 1f) continue

        val t = local
        val distance = field * (spark.startOffset + spark.speed * t)
        val gravity = spark.gravity * field * 0.35f * t * t
        val x = centerX + spark.cosAngle * distance
        val y = centerY + spark.sinAngle * distance + gravity
        val fade = sinF(PI_F * t)
        val radius = spark.radiusDp.dp.toPx() * (1f - 0.35f * t)
        val color = colors[spark.colorIndex % colors.size]

        if (spark.isStar) {
            val starRadius = radius * 2.8f
            drawCircle(
                color = color.copy(alpha = fade * 0.18f),
                radius = starRadius * 1.8f,
                center = Offset(x, y),
            )
            drawPath(
                path = buildStarPath(x, y, starRadius),
                color = color.copy(alpha = fade * 0.95f),
            )
            drawPath(
                path = buildStarPath(x, y, starRadius * 0.45f),
                color = Color.White.copy(alpha = fade * 0.85f),
            )
        } else {
            val streakT = (t - 0.06f).coerceAtLeast(0f)
            val streakDistance = field * (spark.startOffset + spark.speed * streakT)
            val streakGravity = spark.gravity * field * 0.35f * streakT * streakT
            val prevX = centerX + spark.cosAngle * streakDistance
            val prevY = centerY + spark.sinAngle * streakDistance + streakGravity

            drawLine(
                color = color.copy(alpha = fade * 0.55f),
                start = Offset(prevX, prevY),
                end = Offset(x, y),
                strokeWidth = radius * 1.6f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = color.copy(alpha = fade * 0.22f),
                radius = radius * 3.2f,
                center = Offset(x, y),
            )
            drawCircle(
                color = Color.White.copy(alpha = fade * 0.9f),
                radius = radius * 0.85f,
                center = Offset(x, y),
            )
        }
    }
}

/**
 * Full-screen sparkle + fade transition. Trigger increments start a new transition.
 * When [ready] is false, the dark fade stays up until the next content signals ready
 * (or the safety timeout elapses) before fading back in.
 *
 * When [countdownSeconds] is greater than zero, a numeric countdown is shown after
 * the sparkle completes. [onCountdownFinished] fires when the countdown ends so the
 * caller can start playback, and [cancelled] lets callers abort a running countdown
 * (for example when backing out of the player).
 */
@Composable
fun TransitionOverlay(
    trigger: Int,
    config: TransitionConfig,
    modifier: Modifier = Modifier,
    ready: Boolean = true,
    countdownSeconds: Int = 0,
    cancelled: Boolean = false,
    onCountdownFinished: () -> Unit = {},
) {
    val currentReady by rememberUpdatedState(ready)
    val currentConfig by rememberUpdatedState(config)
    val currentCountdownSeconds by rememberUpdatedState(countdownSeconds.coerceAtLeast(0))
    val currentOnCountdownFinished by rememberUpdatedState(onCountdownFinished)
    val skin = LocalKaraokeSkin.current
    LaunchedEffect(Unit) {
        TransitionChimes.prewarm()
    }
    val scrimAlpha = remember { Animatable(0f) }
    val sparksProgress = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(false) }
    var activeScene by remember { mutableStateOf<SparkleScene?>(null) }
    var countdownNumber by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(trigger, cancelled) {
        val cfg = currentConfig
        val countdown = currentCountdownSeconds
        if (cancelled || trigger <= 0) {
            visible = false
            activeScene = null
            countdownNumber = null
            scrimAlpha.snapTo(0f)
            sparksProgress.snapTo(0f)
            return@LaunchedEffect
        }
        if (!cfg.sparks && !cfg.crossfade && countdown <= 0) {
            visible = false
            activeScene = null
            countdownNumber = null
            scrimAlpha.snapTo(0f)
            sparksProgress.snapTo(0f)
            currentOnCountdownFinished()
            return@LaunchedEffect
        }

        val seed = System.nanoTime()
        activeScene = if (cfg.sparks) {
            generateSparkleScene(resolveStyle(cfg, trigger), seed)
        } else {
            null
        }
        if (cfg.sparks && cfg.chimes) {
            TransitionChimes.play(seed)
        }
        scrimAlpha.snapTo(0f)
        sparksProgress.snapTo(0f)
        countdownNumber = null
        visible = true

        val fadeInMs = (cfg.durationMs * 0.28f).toInt().coerceAtLeast(80)
        val holdMs = (cfg.durationMs * 0.14f).toInt().coerceAtLeast(40)
        val fadeOutMs = (cfg.durationMs * 0.45f).toInt().coerceAtLeast(120)
        val hasScrim = cfg.crossfade || countdown > 0

        val sparksJob = if (cfg.sparks) {
            launch {
                sparksProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = cfg.durationMs, easing = LinearEasing),
                )
            }
        } else {
            null
        }

        if (hasScrim) {
            scrimAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = fadeInMs, easing = LinearEasing),
            )
        }

        if (countdown > 0) {
            // Wait for the sparkle animation to finish before showing the countdown.
            sparksJob?.join()
            for (number in countdown downTo 1) {
                countdownNumber = number
                delay(1000L)
            }
            countdownNumber = null
            currentOnCountdownFinished()

            var waited = 0
            while (!currentReady && waited < MAX_READY_WAIT_MS) {
                delay(50)
                waited += 50
            }
            delay(holdMs.toLong())
            scrimAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = fadeOutMs, easing = LinearEasing),
            )
        } else {
            currentOnCountdownFinished()
            if (cfg.crossfade) {
                var waited = 0
                while (!currentReady && waited < MAX_READY_WAIT_MS) {
                    delay(50)
                    waited += 50
                }
                delay(holdMs.toLong())
                scrimAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = fadeOutMs, easing = LinearEasing),
                )
            }
            sparksJob?.join()
        }

        visible = false
        activeScene = null
        countdownNumber = null
        scrimAlpha.snapTo(0f)
        sparksProgress.snapTo(0f)
    }

    val scene = activeScene
    if (visible) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (scrimAlpha.value > 0f) {
                    drawRect(
                        color = Color.Black.copy(alpha = scrimAlpha.value.coerceIn(0f, 1f)),
                    )
                }
                if (config.sparks && scene != null) {
                    val progress = sparksProgress.value
                    if (progress > 0f && progress < 1f) {
                        when (scene) {
                            is SparkleScene.Wave -> drawWave(scene, progress, skin.sparkColors)
                            is SparkleScene.Twinkle -> drawTwinkle(scene, progress, skin.sparkColors)
                            is SparkleScene.Burst -> drawBurst(scene, progress, skin.sparkColors)
                        }
                    }
                }
            }
            countdownNumber?.let { number ->
                CountdownNumber(number = number)
            }
        }
    }
}

@kotlin.OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)
@Composable
private fun CountdownNumber(
    number: Int,
    modifier: Modifier = Modifier,
) {
    val skin = LocalKaraokeSkin.current
    val scale = remember(number) { Animatable(0.72f) }
    LaunchedEffect(number) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = LinearEasing),
        )
    }
    Box(
        modifier = modifier
            .size(240.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
        contentAlignment = Alignment.Center,
    ) {
        SkinGlowRing(modifier = Modifier.fillMaxSize(), skin = skin)
        Text(
            text = number.toString(),
            color = skin.accent,
            style = TextStyle(
                fontSize = 148.sp,
                fontWeight = FontWeight.Bold,
                shadow = Shadow(
                    color = skin.primary,
                    offset = Offset(0f, 0f),
                    blurRadius = 36f,
                ),
            ),
        )
    }
}
