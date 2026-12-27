package com.tkdlabs.karaoke.ui.theme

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

/**
 * Full-screen skin background with lightweight static artwork so it stays cheap
 * behind video surfaces. Screens keep their content transparent and draw on top.
 */
@Composable
fun SkinBackdrop(
    modifier: Modifier = Modifier,
    skin: KaraokeSkin = LocalKaraokeSkin.current,
) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(skin.backgroundTop, skin.backgroundBottom)),
        ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (skin.effect) {
                SkinEffect.NEON -> drawNeonBackdrop(skin)
                SkinEffect.ARCADE -> drawArcadeBackdrop(skin)
                SkinEffect.DISCO -> drawDiscoBackdrop(skin)
                SkinEffect.CLASSIC -> drawClassicBackdrop(skin)
            }
        }
    }
}

private fun DrawScope.drawNeonBackdrop(skin: KaraokeSkin) {
    val radius = size.width * 0.46f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.primary.copy(alpha = 0.32f), Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.08f),
            radius = radius,
        ),
        radius = radius,
        center = Offset(size.width * 0.88f, size.height * 0.08f),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.secondary.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.08f, size.height * 0.86f),
            radius = radius,
        ),
        radius = radius,
        center = Offset(size.width * 0.08f, size.height * 0.86f),
    )

    // Diagonal club light beams.
    val beam = Path().apply {
        moveTo(size.width * 0.12f, 0f)
        lineTo(size.width * 0.34f, 0f)
        lineTo(size.width * 0.58f, size.height)
        lineTo(size.width * 0.24f, size.height)
        close()
    }
    drawPath(beam, color = skin.secondary.copy(alpha = 0.055f))
    val beam2 = Path().apply {
        moveTo(size.width * 0.72f, 0f)
        lineTo(size.width * 0.88f, 0f)
        lineTo(size.width * 0.60f, size.height)
        lineTo(size.width * 0.40f, size.height)
        close()
    }
    drawPath(beam2, color = skin.primary.copy(alpha = 0.06f))

    // Confetti pieces.
    for (i in 0 until 56) {
        val x = ((i * 37 + 11) % 97) / 97f * size.width
        val y = ((i * 61 + 23) % 89) / 89f * size.height
        val color = skin.sparkColors[i % skin.sparkColors.size].copy(alpha = 0.42f)
        val angle = (i * 47 % 180) - 90f
        if (i % 3 == 0) {
            drawCircle(color = color, radius = 3.5f + (i % 4) * 1.2f, center = Offset(x, y))
        } else {
            rotate(degrees = angle, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x - 3f, y - 10f),
                    size = Size(6f, 20f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.5f, 2.5f),
                )
            }
        }
    }
}

private fun DrawScope.drawArcadeBackdrop(skin: KaraokeSkin) {
    val horizon = size.height * 0.64f
    val vanishing = Offset(size.width * 0.5f, horizon)

    // Synthwave floor grid.
    for (i in 0..12) {
        val t = i / 12f
        val y = horizon + (size.height - horizon) * (t * t)
        drawLine(
            color = skin.accent.copy(alpha = 0.08f + 0.16f * t),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 2f + 2f * t,
        )
    }
    for (i in -8..8) {
        val bottomX = size.width * 0.5f + i * size.width * 0.12f
        drawLine(
            color = skin.secondary.copy(alpha = 0.16f),
            start = Offset(vanishing.x, horizon),
            end = Offset(bottomX, size.height),
            strokeWidth = 2f,
        )
    }
    drawLine(
        color = skin.accent.copy(alpha = 0.45f),
        start = Offset(0f, horizon),
        end = Offset(size.width, horizon),
        strokeWidth = 3f,
    )

    // Pixel stars and coin blocks.
    for (i in 0 until 34) {
        val x = ((i * 53 + 7) % 101) / 101f * size.width
        val y = ((i * 29 + 13) % 57) / 57f * horizon
        val block = 3f + (i % 3) * 3f
        val color = skin.sparkColors[i % skin.sparkColors.size].copy(alpha = 0.34f)
        drawRect(color = color, topLeft = Offset(x, y), size = Size(block, block))
    }

    // Subtle CRT scanlines.
    var y = 0f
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

private fun DrawScope.drawDiscoBackdrop(skin: KaraokeSkin) {
    val origin = Offset(size.width * 0.5f, -size.height * 0.12f)
    val rayColors = listOf(skin.primary, skin.secondary, skin.accent)
    for (i in 0 until 14) {
        val spread = size.width * 1.8f
        val startX = size.width * 0.5f + (i - 7) * 0.11f * size.width
        val path = Path().apply {
            moveTo(origin.x, origin.y)
            lineTo(startX - spread * 0.055f, size.height)
            lineTo(startX + spread * 0.055f, size.height)
            close()
        }
        drawPath(
            path = path,
            color = rayColors[i % rayColors.size].copy(alpha = if (i % 2 == 0) 0.065f else 0.03f),
        )
    }

    // Mirror-ball sparkles scattered across the stage.
    for (i in 0 until 42) {
        val x = ((i * 43 + 17) % 103) / 103f * size.width
        val y = ((i * 71 + 5) % 97) / 97f * size.height
        val r = 2.5f + (i % 4) * 1.8f
        val color = skin.sparkColors[i % skin.sparkColors.size].copy(alpha = 0.38f)
        val diamond = Path().apply {
            moveTo(x, y - r * 2.2f)
            lineTo(x + r, y)
            lineTo(x, y + r * 2.2f)
            lineTo(x - r, y)
            close()
        }
        drawPath(diamond, color = color)
    }

    // Big soft glow for the disco ball.
    val radius = size.width * 0.34f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.primary.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(size.width * 0.82f, size.height * 0.18f),
            radius = radius,
        ),
        radius = radius,
        center = Offset(size.width * 0.82f, size.height * 0.18f),
    )
}

private fun DrawScope.drawClassicBackdrop(skin: KaraokeSkin) {
    val radius = size.width * 0.55f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skin.surfaceElevated.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.42f),
            radius = radius,
        ),
        radius = radius,
        center = Offset(size.width * 0.5f, size.height * 0.42f),
    )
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
