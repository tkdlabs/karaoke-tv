package com.tkdlabs.karaoke.ui

import android.app.Activity
import android.view.KeyEvent
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.tkdlabs.karaoke.data.KaraokeApi
import com.tkdlabs.karaoke.data.Settings
import com.tkdlabs.karaoke.data.Song
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.random.Random

private const val FILLER_FRAGMENT_MS = 30_000L
private const val FILLER_CROSSFADE_MS = 800L
private const val FILLER_FADE_STEP_MS = 50L
private const val FILLER_MIN_GAP_MS = 15_000L

internal fun pickFillerFragmentStart(
    durationMs: Long,
    fragmentMs: Long,
    previousStartMs: Long?,
    random: Random,
): Long {
    val maxStart = (durationMs - fragmentMs).coerceAtLeast(0L)
    if (maxStart <= 0L) return 0L
    if (previousStartMs == null) return random.nextLong(maxStart + 1)

    val minGap = minOf(FILLER_MIN_GAP_MS, maxStart)
    var candidate = random.nextLong(maxStart + 1)
    var attempts = 0
    while (abs(candidate - previousStartMs) < minGap && attempts < 20) {
        candidate = random.nextLong(maxStart + 1)
        attempts++
    }
    if (candidate == previousStartMs) {
        candidate = (previousStartMs + 1) % (maxStart + 1)
    }
    return candidate
}

@kotlin.OptIn(ExperimentalTvMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
fun FillerPlayerScreen(
    song: Song,
    baseUrl: String,
    songs: List<Song>,
    vocalIndex: Int,
    onPickSong: (Song) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var searchOpen by remember { mutableStateOf(false) }
    val rootFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(searchOpen) {
        runCatching {
            if (searchOpen) searchFocusRequester.requestFocus()
            else rootFocusRequester.requestFocus()
        }
    }

    val videoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            playWhenReady = false
        }
    }
    val audioPlayerA = remember {
        ExoPlayer.Builder(context).build().apply { playWhenReady = false }
    }
    val audioPlayerB = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = false
            volume = 0f
        }
    }

    LaunchedEffect(song.id, baseUrl) {
        suspend fun awaitReady(player: ExoPlayer) {
            while (player.playbackState != Player.STATE_READY) {
                delay(50)
            }
        }

        val vocal = KaraokeApi.VOCALS.getOrElse(vocalIndex) {
            KaraokeApi.VOCALS[Settings.DEFAULT_VOCAL_INDEX]
        }
        val audioUrl = KaraokeApi.variantUrl(baseUrl, song.id, 0, vocal.value)
        val videoUrl = KaraokeApi.videoUrl(baseUrl, song.id, "original")

        videoPlayer.setMediaItem(MediaItem.fromUri(videoUrl))
        videoPlayer.prepare()
        awaitReady(videoPlayer)

        val declaredDurationMs = ((song.duration ?: 0.0) * 1000).toLong()
        val playerDurationMs = videoPlayer.duration.takeIf { it > 0 } ?: 0L
        val totalDurationMs = playerDurationMs.takeIf { it > 0 } ?: declaredDurationMs
        val fragmentMs = if (totalDurationMs > 0) {
            minOf(FILLER_FRAGMENT_MS, totalDurationMs)
        } else {
            FILLER_FRAGMENT_MS
        }

        val random = Random(System.currentTimeMillis())
        var active = audioPlayerA
        var idle = audioPlayerB
        var currentStartMs = pickFillerFragmentStart(
            durationMs = totalDurationMs,
            fragmentMs = fragmentMs,
            previousStartMs = null,
            random = random,
        )

        suspend fun prepareFragment(player: ExoPlayer, startMs: Long) {
            player.stop()
            player.volume = 0f
            player.setMediaItem(MediaItem.fromUri(audioUrl))
            player.prepare()
            awaitReady(player)
            player.seekTo(startMs)
            awaitReady(player)
        }

        prepareFragment(active, currentStartMs)
        videoPlayer.seekTo(currentStartMs)
        videoPlayer.play()
        active.volume = 1f
        active.play()

        while (isActive) {
            val nextStartMs = pickFillerFragmentStart(
                durationMs = totalDurationMs,
                fragmentMs = fragmentMs,
                previousStartMs = currentStartMs,
                random = random,
            )

            coroutineScope {
                val preload = async { prepareFragment(idle, nextStartMs) }

                while (active.currentPosition < currentStartMs + fragmentMs &&
                    active.playbackState != Player.STATE_ENDED
                ) {
                    delay(50)
                }
                preload.await()

                idle.volume = 0f
                idle.play()
                videoPlayer.seekTo(nextStartMs)
                videoPlayer.play()

                val steps = (FILLER_CROSSFADE_MS / FILLER_FADE_STEP_MS).toInt().coerceAtLeast(1)
                for (step in 1..steps) {
                    val progress = step.toFloat() / steps
                    idle.volume = progress
                    active.volume = 1f - progress
                    delay(FILLER_FADE_STEP_MS)
                }
                idle.volume = 1f
                active.volume = 0f

                val old = active
                active = idle
                idle = old
                old.pause()
                currentStartMs = nextStartMs
            }
        }
    }

    // Keep screen on during filler playback
    DisposableEffect(view) {
        val window = (view.context as Activity).window
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Cleanup
    DisposableEffect(Unit) {
        onDispose {
            videoPlayer.release()
            audioPlayerA.release()
            audioPlayerB.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                val keyCode = event.nativeKeyEvent.keyCode
                if (searchOpen) {
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyCode) {
                        KeyEvent.KEYCODE_BACK,
                        KeyEvent.KEYCODE_PROG_BLUE,
                        KeyEvent.KEYCODE_SEARCH,
                        KeyEvent.KEYCODE_GUIDE,
                        KeyEvent.KEYCODE_BUTTON_3 -> {
                            searchOpen = false
                            keyboardController?.hide()
                            true
                        }
                        else -> false
                    }
                } else {
                    if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER &&
                        event.type == KeyEventType.KeyUp
                    ) {
                        return@onPreviewKeyEvent true
                    }
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyCode) {
                        KeyEvent.KEYCODE_BACK -> {
                            onBack()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER -> {
                            if (event.nativeKeyEvent.repeatCount == 0) {
                                searchOpen = true
                            }
                            true
                        }
                        KeyEvent.KEYCODE_PROG_BLUE,
                        KeyEvent.KEYCODE_SEARCH,
                        KeyEvent.KEYCODE_GUIDE,
                        KeyEvent.KEYCODE_BUTTON_3,
                        KeyEvent.KEYCODE_S -> {
                            searchOpen = true
                            true
                        }
                        else -> false
                    }
                }
            }
            .focusRequester(rootFocusRequester)
            .focusable(enabled = !searchOpen),
    ) {
        // Video surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = videoPlayer
                    useController = false
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Pick-next-song prompt
        AnimatedVisibility(
            visible = !searchOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(40.dp),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .background(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(24.dp),
                    )
                    .padding(horizontal = 40.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Queue is empty",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFFFD700),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Pick your next song",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Now playing filler: ${song.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = { searchOpen = true }) {
                    Text("Search for a song")
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Press OK or Search to find a song • Back returns to the library",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Search panel — selecting a song starts it immediately
        if (searchOpen) {
            PlayerSearchPanel(
                songs = songs,
                currentSong = song,
                queue = emptyList(),
                baseUrl = baseUrl,
                onQueueSong = { picked ->
                    searchOpen = false
                    keyboardController?.hide()
                    onPickSong(picked)
                },
                onRemoveQueued = {},
                onClearQueue = {},
                onClose = {
                    searchOpen = false
                    keyboardController?.hide()
                },
                searchFocusRequester = searchFocusRequester,
                modifier = Modifier.align(Alignment.CenterEnd),
                title = "Pick Your Next Song",
                pickLabel = "+ Play",
                showQueue = false,
            )
        }
    }
}
