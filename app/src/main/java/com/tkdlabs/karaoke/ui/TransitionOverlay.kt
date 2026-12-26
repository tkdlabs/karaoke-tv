package com.tkdlabs.karaoke.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.tkdlabs.karaoke.data.TransitionConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val MAX_READY_WAIT_MS = 10_000
private const val SPARK_COUNT = 96

private val SparkColors = listOf(
    Color(0xFFFFD700),
    Color(0xFFFFA500),
    Color(0xFFFFF4C2),
    Color.White,
)

private data class SparkSpec(
    val cosAngle: Float,
    val sinAngle: Float,
    val speed: Float,
    val gravity: Float,
    val startOffset: Float,
    val radiusDp: Float,
    val delay: Float,
    val lifetime: Float,
    val colorIndex: Int,
)

private fun generateSparks(seed: Long): List<SparkSpec> {
    val random = Random(seed)
    return List(SPARK_COUNT) {
        val angle = random.nextFloat() * 2f * Math.PI.toFloat()
        val delay = random.nextFloat() * 0.18f
        val lifetime = (0.55f + random.nextFloat() * 0.3f).coerceAtMost(1f - delay)
        SparkSpec(
            cosAngle = cos(angle.toDouble()).toFloat(),
            sinAngle = sin(angle.toDouble()).toFloat(),
            speed = 0.35f + random.nextFloat() * 0.9f,
            gravity = 0.25f + random.nextFloat() * 0.35f,
            startOffset = random.nextFloat() * 0.04f,
            radiusDp = 1.2f + random.nextFloat() * 2.6f,
            delay = delay,
            lifetime = lifetime,
            colorIndex = random.nextInt(SparkColors.size),
        )
    }
}

/**
 * Full-screen sparks + fade transition. Trigger increments start a new transition.
 * When [ready] is false, the dark fade stays up until the next content signals ready
 * (or the safety timeout elapses) before fading back in.
 */
@Composable
fun TransitionOverlay(
    trigger: Int,
    config: TransitionConfig,
    modifier: Modifier = Modifier,
    ready: Boolean = true,
) {
    val currentReady by rememberUpdatedState(ready)
    val currentConfig by rememberUpdatedState(config)
    val scrimAlpha = remember { Animatable(0f) }
    val sparksProgress = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(false) }
    var seed by remember { mutableLongStateOf(0L) }
    val sparks = remember(seed) { if (seed == 0L) emptyList() else generateSparks(seed) }

    LaunchedEffect(trigger) {
        val cfg = currentConfig
        if (trigger <= 0 || (!cfg.sparks && !cfg.crossfade)) {
            visible = false
            scrimAlpha.snapTo(0f)
            sparksProgress.snapTo(0f)
            return@LaunchedEffect
        }

        seed = System.nanoTime()
        scrimAlpha.snapTo(0f)
        sparksProgress.snapTo(0f)
        visible = true

        val fadeInMs = (cfg.durationMs * 0.28f).toInt().coerceAtLeast(80)
        val holdMs = (cfg.durationMs * 0.14f).toInt().coerceAtLeast(40)
        val fadeOutMs = (cfg.durationMs * 0.45f).toInt().coerceAtLeast(120)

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

        if (cfg.crossfade) {
            scrimAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = fadeInMs, easing = LinearEasing),
            )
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
        visible = false
        scrimAlpha.snapTo(0f)
        sparksProgress.snapTo(0f)
    }

    if (visible) {
        Canvas(modifier = modifier.fillMaxSize()) {
            if (config.crossfade && scrimAlpha.value > 0f) {
                drawRect(
                    color = Color.Black.copy(alpha = scrimAlpha.value.coerceIn(0f, 1f)),
                )
            }
            if (config.sparks) {
                val progress = sparksProgress.value
                if (progress > 0f && progress < 1f) {
                    val centerX = size.width * 0.5f
                    val centerY = size.height * 0.48f
                    val field = minOf(size.width, size.height)
                    for (spark in sparks) {
                        val local = (progress - spark.delay) / spark.lifetime
                        if (local <= 0f || local >= 1f) continue

                        val t = local
                        val distance = field * (spark.startOffset + spark.speed * t)
                        val gravity = spark.gravity * field * 0.35f * t * t
                        val x = centerX + spark.cosAngle * distance
                        val y = centerY + spark.sinAngle * distance + gravity
                        val fade = sin(Math.PI * t).toFloat()
                        val radius = spark.radiusDp.dp.toPx() * (1f - 0.35f * t)
                        val color = SparkColors[spark.colorIndex]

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
        }
    }
}
