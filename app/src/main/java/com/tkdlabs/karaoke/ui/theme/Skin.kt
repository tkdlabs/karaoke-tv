package com.tkdlabs.karaoke.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tkdlabs.karaoke.R

enum class SkinEffect {
    NEON,
    ARCADE,
    DISCO,
    CLASSIC,
}

data class KaraokeSkin(
    val id: String,
    val name: String,
    val tagline: String,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val accent: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val focusRing: Color,
    val success: Color,
    val danger: Color,
    val sparkColors: List<Color>,
    val effect: SkinEffect,
    @DrawableRes val artworkRes: Int,
    val cornerRadius: Dp,
) {
    val cardShape get() = RoundedCornerShape(cornerRadius)
    val chipShape get() = RoundedCornerShape(cornerRadius * 0.55f)
}

object SkinCatalog {
    val neon = KaraokeSkin(
        id = "neon",
        name = "Neon Party",
        tagline = "Club lights & confetti",
        backgroundTop = Color(0xFF1A0737),
        backgroundBottom = Color(0xFF070815),
        surface = Color(0xFF1C1038),
        surfaceElevated = Color(0xFF2A1652),
        primary = Color(0xFFFF2D95),
        onPrimary = Color.White,
        primaryContainer = Color(0xFF5B1145),
        onPrimaryContainer = Color(0xFFFFD7EB),
        secondary = Color(0xFF21E6FF),
        onSecondary = Color(0xFF00222A),
        secondaryContainer = Color(0xFF0C4352),
        onSecondaryContainer = Color(0xFFBDF7FF),
        accent = Color(0xFFFFD94A),
        onSurface = Color.White,
        onSurfaceMuted = Color(0xFFC4B8E4),
        focusRing = Color.White,
        success = Color(0xFF5CFF9D),
        danger = Color(0xFFFF6B7A),
        sparkColors = listOf(
            Color(0xFFFF2D95),
            Color(0xFF21E6FF),
            Color(0xFFFFD94A),
            Color.White,
        ),
        effect = SkinEffect.NEON,
        artworkRes = R.drawable.skin_art_neon,
        cornerRadius = 22.dp,
    )

    val arcade = KaraokeSkin(
        id = "arcade",
        name = "Arcade",
        tagline = "Insert coin • High score",
        backgroundTop = Color(0xFF0B2342),
        backgroundBottom = Color(0xFF030711),
        surface = Color(0xFF0D2544),
        surfaceElevated = Color(0xFF153A66),
        primary = Color(0xFFFFD23F),
        onPrimary = Color(0xFF1B1300),
        primaryContainer = Color(0xFF5B4500),
        onPrimaryContainer = Color(0xFFFFEDB1),
        secondary = Color(0xFFFF4D6D),
        onSecondary = Color(0xFF2B020A),
        secondaryContainer = Color(0xFF5E1424),
        onSecondaryContainer = Color(0xFFFFD3DA),
        accent = Color(0xFF35F2C2),
        onSurface = Color(0xFFF4F8FF),
        onSurfaceMuted = Color(0xFFA3B9D8),
        focusRing = Color.White,
        success = Color(0xFF5CFF9D),
        danger = Color(0xFFFF6B6B),
        sparkColors = listOf(
            Color(0xFFFFD23F),
            Color(0xFFFF4D6D),
            Color(0xFF35F2C2),
            Color(0xFFF4F8FF),
        ),
        effect = SkinEffect.ARCADE,
        artworkRes = R.drawable.skin_art_arcade,
        cornerRadius = 14.dp,
    )

    val disco = KaraokeSkin(
        id = "disco",
        name = "Disco Glam",
        tagline = "Gold lights & mirror ball",
        backgroundTop = Color(0xFF32103B),
        backgroundBottom = Color(0xFF0B0615),
        surface = Color(0xFF3A123F),
        surfaceElevated = Color(0xFF51215A),
        primary = Color(0xFFFFC857),
        onPrimary = Color(0xFF281700),
        primaryContainer = Color(0xFF684900),
        onPrimaryContainer = Color(0xFFFFE4A8),
        secondary = Color(0xFFFF5FD2),
        onSecondary = Color(0xFF2E0424),
        secondaryContainer = Color(0xFF6B1B58),
        onSecondaryContainer = Color(0xFFFFD4F3),
        accent = Color(0xFF9D8BFF),
        onSurface = Color(0xFFFFF8EA),
        onSurfaceMuted = Color(0xFFD8C2E3),
        focusRing = Color(0xFFFFE8A3),
        success = Color(0xFF7CFC9A),
        danger = Color(0xFFFF7A8A),
        sparkColors = listOf(
            Color(0xFFFFC857),
            Color(0xFFFF5FD2),
            Color(0xFF9D8BFF),
            Color(0xFFFFF8EA),
        ),
        effect = SkinEffect.DISCO,
        artworkRes = R.drawable.skin_art_disco,
        cornerRadius = 26.dp,
    )

    val classic = KaraokeSkin(
        id = "classic",
        name = "Classic",
        tagline = "Clean dark karaoke",
        backgroundTop = Color(0xFF141419),
        backgroundBottom = Color(0xFF09090C),
        surface = Color(0xFF1E1E24),
        surfaceElevated = Color(0xFF2A2A33),
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF231438),
        primaryContainer = Color(0xFF4A3A68),
        onPrimaryContainer = Color(0xFFEADDFF),
        secondary = Color(0xFFCCC2DC),
        onSecondary = Color(0xFF1E1926),
        secondaryContainer = Color(0xFF433E4E),
        onSecondaryContainer = Color(0xFFEAE0F4),
        accent = Color(0xFFFFD700),
        onSurface = Color.White,
        onSurfaceMuted = Color(0xFFB9B7C4),
        focusRing = Color.White,
        success = Color(0xFF7CFC9A),
        danger = Color(0xFFF2B8B5),
        sparkColors = listOf(
            Color(0xFFFFD700),
            Color(0xFFFFA500),
            Color(0xFFFFF4C2),
            Color.White,
        ),
        effect = SkinEffect.CLASSIC,
        artworkRes = R.drawable.skin_art_classic,
        cornerRadius = 16.dp,
    )

    val skins: List<KaraokeSkin> = listOf(neon, arcade, disco, classic)
    val default: KaraokeSkin = neon

    fun byId(id: String): KaraokeSkin =
        skins.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: default
}

val LocalKaraokeSkin = staticCompositionLocalOf { SkinCatalog.default }
