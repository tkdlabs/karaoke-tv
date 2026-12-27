package com.tkdlabs.karaoke.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.tkdlabs.karaoke.data.Settings
import com.tkdlabs.karaoke.data.Song
import com.tkdlabs.karaoke.data.TransitionConfig

@Composable
fun StartScreen(
    state: SongsState,
    baseUrl: String,
    fillerSongId: String?,
    playableSongs: List<Song>,
    transitionConfig: TransitionConfig,
    showGeneratedIntro: Boolean,
    defaultVocalIndex: Int,
    onVideoRenderingChanged: (Boolean) -> Unit = {},
    onRetry: () -> Unit,
    onSongSelected: (Song) -> Unit,
    onSettingsClick: () -> Unit,
    onLibraryClick: () -> Unit,
) {
    val fillerSong = remember(state, playableSongs, fillerSongId) {
        if (state !is SongsState.Success) {
            null
        } else {
            when {
                fillerSongId == null -> null
                fillerSongId == Settings.RANDOM_FILLER_SONG_ID -> playableSongs.randomOrNull()
                else -> playableSongs.firstOrNull { it.id == fillerSongId }
            }
        }
    }

    if (state is SongsState.Success && fillerSong != null) {
        FillerPlayerScreen(
            song = fillerSong,
            baseUrl = baseUrl,
            songs = playableSongs,
            randomizeSongs = fillerSongId == Settings.RANDOM_FILLER_SONG_ID,
            transitionConfig = transitionConfig,
            showGeneratedIntro = showGeneratedIntro,
            vocalIndex = defaultVocalIndex,
            onPickSong = onSongSelected,
            onBack = onLibraryClick,
            onVideoRenderingChanged = onVideoRenderingChanged,
            isStartScreen = true,
            onSettingsClick = onSettingsClick,
            onLibraryClick = onLibraryClick,
        )
    } else {
        SongGridScreen(
            state = state,
            baseUrl = baseUrl,
            onRetry = onRetry,
            onSongSelected = onSongSelected,
            onSettingsClick = onSettingsClick,
        )
    }
}
