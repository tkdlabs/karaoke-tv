package com.tkdlabs.karaoke.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun KaraokeSkin.colorScheme() = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = accent,
    onTertiary = Color.Black,
    background = backgroundBottom,
    onBackground = onSurface,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceElevated,
    onSurfaceVariant = onSurfaceMuted,
    error = danger,
    onError = Color.Black,
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun KaraokeTheme(
    skin: KaraokeSkin = SkinCatalog.default,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalKaraokeSkin provides skin) {
        MaterialTheme(
            colorScheme = skin.colorScheme(),
            content = content,
        )
    }
}
