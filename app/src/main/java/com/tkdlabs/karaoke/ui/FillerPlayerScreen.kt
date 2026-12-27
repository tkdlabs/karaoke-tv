package com.tkdlabs.karaoke.ui

import android.app.Activity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.tkdlabs.karaoke.R
import com.tkdlabs.karaoke.data.KaraokeApi
import com.tkdlabs.karaoke.data.Settings
import com.tkdlabs.karaoke.data.Song
import com.tkdlabs.karaoke.data.TransitionConfig
import com.tkdlabs.karaoke.ui.theme.LocalKaraokeSkin
import com.tkdlabs.karaoke.ui.theme.SkinArtwork
import com.tkdlabs.karaoke.ui.theme.SkinChip
import com.tkdlabs.karaoke.ui.theme.SkinEqualizer
import com.tkdlabs.karaoke.ui.theme.skinPulsingBorder
import com.tkdlabs.karaoke.util.PlaybackLogger
import com.tkdlabs.karaoke.util.VinylScratch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val FILLER_FRAGMENT_MS = 30_000L
// Lead time for preparing the next song's video. ExoPlayer on TV boxes can take
// ~3.5-5s to create codecs and seek, so start well ahead of the 30s boundary.
private const val FILLER_VIDEO_PRELOAD_MS = 6_000L
private const val FILLER_CROSSFADE_MS = 800L
private const val FILLER_FADE_STEP_MS = 50L
private const val FILLER_MIN_GAP_MS = 15_000L
private const val SCRATCH_ACCEL_END = 0.18f
private const val SCRATCH_PEAK_SPEED = 1.30f
private const val SCRATCH_END_SPEED = 0.12f

internal fun scratchPlaybackSpeed(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return if (p <= SCRATCH_ACCEL_END) {
        val u = p / SCRATCH_ACCEL_END
        1f + (SCRATCH_PEAK_SPEED - 1f) * sin(Math.PI * u / 2.0).toFloat()
    } else {
        val u = (p - SCRATCH_ACCEL_END) / (1f - SCRATCH_ACCEL_END)
        SCRATCH_PEAK_SPEED - (SCRATCH_PEAK_SPEED - SCRATCH_END_SPEED) * u.pow(1.35f)
    }
}

internal fun scratchVolumeFade(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    if (p <= SCRATCH_ACCEL_END) return 1f
    val u = (p - SCRATCH_ACCEL_END) / (1f - SCRATCH_ACCEL_END)
    return 1f - u * u
}

private data class FillerSegment(
    val song: Song,
    val startMs: Long,
    val fragmentMs: Long,
)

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
    randomizeSongs: Boolean,
    transitionConfig: TransitionConfig,
    showGeneratedIntro: Boolean,
    vocalIndex: Int,
    onPickSong: (Song) -> Unit,
    onBack: () -> Unit,
    onVideoRenderingChanged: (Boolean) -> Unit = {},
    isStartScreen: Boolean = false,
    onSettingsClick: (() -> Unit)? = null,
    onLibraryClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val skin = LocalKaraokeSkin.current
    val scope = rememberCoroutineScope()

    var searchOpen by remember { mutableStateOf(false) }
    var scratchTransitioning by remember { mutableStateOf(false) }
    var currentFillerSong by remember(song.id) { mutableStateOf(song) }
    var generatedIntroVisible by remember(currentFillerSong.id) { mutableStateOf(false) }
    var segmentTransitionTrigger by remember { mutableIntStateOf(0) }
    var playbackJob by remember { mutableStateOf<Job?>(null) }
    val currentTransitionConfig by rememberUpdatedState(transitionConfig)
    val currentOnVideoRenderingChanged = rememberUpdatedState(onVideoRenderingChanged)
    val rootFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }
    val promptFocusRequester = remember { FocusRequester() }

    LaunchedEffect(searchOpen, scratchTransitioning) {
        withFrameNanos { }
        runCatching {
            when {
                scratchTransitioning -> rootFocusRequester.requestFocus()
                searchOpen -> searchFocusRequester.requestFocus()
                else -> promptFocusRequester.requestFocus()
            }
        }
    }

    LaunchedEffect(Unit) {
        VinylScratch.prewarm()
    }

    val videoPlayerA = remember {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            playWhenReady = false
        }
    }
    val videoPlayerB = remember {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            playWhenReady = false
        }
    }
    var activeVideoPlayer by remember { mutableStateOf(videoPlayerA) }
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
        playbackJob = currentCoroutineContext()[Job]
        suspend fun awaitReady(player: ExoPlayer) {
            while (player.playbackState != Player.STATE_READY) {
                delay(50)
            }
        }

        val vocal = KaraokeApi.VOCALS.getOrElse(vocalIndex) {
            KaraokeApi.VOCALS[Settings.DEFAULT_VOCAL_INDEX]
        }
        val videoUrl = KaraokeApi.videoUrl(baseUrl, song.id, "original")

        var activeVideo = videoPlayerA
        var idleVideo = videoPlayerB
        activeVideoPlayer = activeVideo
        idleVideo.stop()
        activeVideo.setMediaItem(MediaItem.fromUri(videoUrl))
        activeVideo.prepare()
        awaitReady(activeVideo)

        val declaredDurationMs = ((song.duration ?: 0.0) * 1000).toLong()
        val playerDurationMs = activeVideo.duration.takeIf { it > 0 } ?: 0L
        val initialDurationMs = playerDurationMs.takeIf { it > 0 }
            ?: declaredDurationMs.takeIf { it > 0 }
            ?: FILLER_FRAGMENT_MS

        val random = Random(System.currentTimeMillis())
        val durationCache = mutableMapOf(song.id to initialDurationMs)

        fun durationMsFor(target: Song): Long =
            durationCache[target.id]
                ?: ((target.duration ?: 0.0) * 1000).toLong().takeIf { it > 0 }
                ?: FILLER_FRAGMENT_MS

        fun createSegment(target: Song, previousStartMs: Long?): FillerSegment {
            val totalDurationMs = durationMsFor(target)
            val fragmentMs = minOf(FILLER_FRAGMENT_MS, totalDurationMs)
            val startMs = pickFillerFragmentStart(
                durationMs = totalDurationMs,
                fragmentMs = fragmentMs,
                previousStartMs = previousStartMs,
                random = random,
            )
            return FillerSegment(song = target, startMs = startMs, fragmentMs = fragmentMs)
        }

        var active = audioPlayerA
        var idle = audioPlayerB
        var currentSegment = createSegment(song, previousStartMs = null)
        currentFillerSong = song

        suspend fun prepareFragment(player: ExoPlayer, segment: FillerSegment) {
            player.stop()
            player.volume = 0f
            val audioUrl = KaraokeApi.variantUrl(baseUrl, segment.song.id, 0, vocal.value)
            player.setMediaItem(MediaItem.fromUri(audioUrl))
            player.prepare()
            awaitReady(player)
            player.seekTo(segment.startMs)
            awaitReady(player)
        }

        suspend fun prepareVideo(player: ExoPlayer, segment: FillerSegment) {
            val prepareStart = PlaybackLogger.startTimer()
            player.stop()
            player.volume = 0f
            player.setMediaItem(
                MediaItem.fromUri(KaraokeApi.videoUrl(baseUrl, segment.song.id, "original")),
            )
            player.prepare()
            player.seekTo(segment.startMs)
            awaitReady(player)
            player.duration.takeIf { it > 0 }?.let { duration ->
                durationCache[segment.song.id] = duration
            }
            PlaybackLogger.event(
                "filler_video_preload_ready",
                "song_id" to segment.song.id,
                "prepare_ms" to PlaybackLogger.elapsedMs(prepareStart),
                "start_ms" to segment.startMs,
            )
        }

        prepareFragment(active, currentSegment)
        activeVideo.seekTo(currentSegment.startMs)
        activeVideo.play()
        active.volume = 1f
        active.play()

        fun nextSegment(): FillerSegment {
            val nextSong = if (randomizeSongs && songs.isNotEmpty()) {
                songs.filter { it.id != currentSegment.song.id }
                    .ifEmpty { songs }
                    .random(random)
            } else {
                currentSegment.song
            }
            val previousStart = if (nextSong.id == currentSegment.song.id) {
                currentSegment.startMs
            } else {
                null
            }
            return createSegment(nextSong, previousStart)
        }

        while (isActive) {
            val next = nextSegment()
            val nextSongChanges = next.song.id != currentSegment.song.id

            coroutineScope {
                val preloadAudio = async { prepareFragment(idle, next) }
                val preloadVideo = if (nextSongChanges) {
                    async {
                        val preloadAt = currentSegment.startMs +
                            currentSegment.fragmentMs - FILLER_VIDEO_PRELOAD_MS
                        while (active.currentPosition < preloadAt &&
                            active.playbackState != Player.STATE_ENDED
                        ) {
                            delay(50)
                        }
                        prepareVideo(idleVideo, next)
                    }
                } else {
                    null
                }

                while (active.currentPosition < currentSegment.startMs + currentSegment.fragmentMs &&
                    active.playbackState != Player.STATE_ENDED
                ) {
                    delay(50)
                }
                preloadAudio.await()

                idle.volume = 0f
                idle.play()
                segmentTransitionTrigger++

                val nextVideoSwitch = if (nextSongChanges) {
                    val oldVideo = activeVideo
                    async {
                        preloadVideo?.await()
                        idleVideo.volume = 0f
                        idleVideo.play()
                        activeVideoPlayer = idleVideo
                        runCatching { oldVideo.pause() }
                    }
                } else {
                    activeVideo.seekTo(next.startMs)
                    activeVideo.play()
                    null
                }

                if (currentTransitionConfig.crossfade) {
                    val steps = (FILLER_CROSSFADE_MS / FILLER_FADE_STEP_MS).toInt().coerceAtLeast(1)
                    for (step in 1..steps) {
                        val progress = step.toFloat() / steps
                        idle.volume = progress
                        active.volume = 1f - progress
                        delay(FILLER_FADE_STEP_MS)
                    }
                    nextVideoSwitch?.await()
                    idle.volume = 1f
                    active.volume = 0f
                } else {
                    nextVideoSwitch?.await()
                    idle.volume = 1f
                    active.volume = 0f
                }

                if (nextSongChanges) {
                    val oldVideo = activeVideo
                    activeVideo = idleVideo
                    idleVideo = oldVideo
                }

                val old = active
                active = idle
                idle = old
                old.pause()
                currentSegment = next
                currentFillerSong = next.song
            }
        }
    }

    // Report rendering state of the active filler video so the backdrop animates
    // only while the transparent surface has no video frame.
    DisposableEffect(activeVideoPlayer) {
        val player = activeVideoPlayer
        fun report(rendering: Boolean) {
            currentOnVideoRenderingChanged.value(rendering)
        }
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                report(true)
            }

            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_READY -> report(true)
                    Player.STATE_BUFFERING,
                    Player.STATE_IDLE -> report(false)
                }
            }
        }
        player.addListener(listener)
        report(player.playbackState == Player.STATE_READY && player.playWhenReady)
        onDispose { player.removeListener(listener) }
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
            videoPlayerA.release()
            videoPlayerB.release()
            audioPlayerA.release()
            audioPlayerB.release()
        }
    }

    LaunchedEffect(currentFillerSong.id, showGeneratedIntro) {
        if (!currentFillerSong.generated || !showGeneratedIntro) {
            generatedIntroVisible = false
            return@LaunchedEffect
        }
        while (!activeVideoPlayer.isPlaying) {
            delay(50)
        }
        generatedIntroVisible = true
        delay(GENERATED_INTRO_TOTAL_MS - 2 * GENERATED_INTRO_FADE_MS)
        generatedIntroVisible = false
    }

    fun beginScratchTransition(picked: Song) {
        if (scratchTransitioning) return
        scratchTransitioning = true
        playbackJob?.cancel()
        val currentVideo = activeVideoPlayer
        val audioPlayers = listOf(audioPlayerA, audioPlayerB)
        val initialVolumes = audioPlayers.map { it.volume }
        scope.launch {
            try {
                VinylScratch.play()
                val scrubSteps = (VinylScratch.DURATION_MS / 50L).toInt().coerceAtLeast(1)
                val stepMs = (VinylScratch.DURATION_MS / scrubSteps).coerceAtLeast(1L)
                for (step in 1..scrubSteps) {
                    val progress = step.toFloat() / scrubSteps
                    val speed = scratchPlaybackSpeed(progress)
                    val fade = scratchVolumeFade(progress)
                    currentVideo.setPlaybackSpeed(speed)
                    audioPlayers.forEachIndexed { index, player ->
                        if (player.isPlaying) {
                            player.setPlaybackParameters(PlaybackParameters(speed, speed))
                            player.volume = initialVolumes[index] * fade
                        }
                    }
                    delay(stepMs)
                }
                audioPlayers.forEach { player ->
                    runCatching {
                        player.volume = 0f
                        player.pause()
                    }
                }
                runCatching { currentVideo.pause() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                PlaybackLogger.event("vinyl_scratch_error", "error" to (e.message ?: "unknown"))
            }
            onPickSong(picked)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (scratchTransitioning) return@onPreviewKeyEvent true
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
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyCode) {
                        KeyEvent.KEYCODE_BACK -> {
                            onBack()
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
            .focusable(enabled = scratchTransitioning),
    ) {
        // Video surface — transparent so the skin backdrop shows through when
        // there is no video frame yet.
        val currentVideoPlayer = activeVideoPlayer
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx)
                    .inflate(R.layout.view_transparent_video, null, false) as PlayerView).apply {
                    player = currentVideoPlayer
                    useController = false
                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                }
            },
            update = { view ->
                view.player = currentVideoPlayer
            },
            modifier = Modifier.fillMaxSize(),
        )

        TransitionOverlay(
            trigger = segmentTransitionTrigger,
            config = transitionConfig,
            ready = true,
            modifier = Modifier.fillMaxSize(),
        )

        // AI-generated intro overlay — non-interactive and display-only.
        if (currentFillerSong.generated && showGeneratedIntro) {
            AnimatedVisibility(
                visible = generatedIntroVisible,
                enter = fadeIn(tween(GENERATED_INTRO_FADE_MS)),
                exit = fadeOut(tween(GENERATED_INTRO_FADE_MS)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(24.dp),
            ) {
                GeneratedIntroOverlay()
            }
        }

        // Filler-mode badge — top-left HUD
        AnimatedVisibility(
            visible = !searchOpen && !scratchTransitioning,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(24.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(skin.cardShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                skin.surface.copy(alpha = 0.90f),
                                skin.backgroundTop.copy(alpha = 0.86f),
                            ),
                        ),
                    )
                    .skinPulsingBorder(
                        skin = skin,
                        width = 1.5.dp,
                        durationMs = 4_500,
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SkinArtwork(skin = skin, modifier = Modifier.size(42.dp))
                Column {
                    SkinChip(text = "NOW PLAYING", color = skin.accent, skin = skin)
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = currentFillerSong.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = skin.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 420.dp),
                    )
                }
            }
        }

        // Pick-next-song prompt
        AnimatedVisibility(
            visible = !searchOpen && !scratchTransitioning,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(36.dp),
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .clip(skin.cardShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                skin.surface.copy(alpha = 0.95f),
                                skin.backgroundBottom.copy(alpha = 0.92f),
                            ),
                        ),
                    )
                    .skinPulsingBorder(
                        skin = skin,
                        width = 2.dp,
                        durationMs = 3_600,
                    )
                    .padding(horizontal = 32.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SkinArtwork(skin = skin, modifier = Modifier.size(58.dp))
                    Text(
                        text = "Pick your next song",
                        style = MaterialTheme.typography.headlineMedium,
                        color = skin.onSurface,
                    )
                    SkinEqualizer(
                        modifier = Modifier
                            .width(34.dp)
                            .height(28.dp),
                        skin = skin,
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { searchOpen = true },
                        colors = ButtonDefaults.colors(
                            containerColor = skin.secondary,
                            contentColor = skin.onSecondary,
                        ),
                        modifier = Modifier.focusRequester(promptFocusRequester),
                    ) {
                        Text("Search for a song")
                    }
                    Button(
                        onClick = { beginScratchTransition(currentFillerSong) },
                        colors = ButtonDefaults.colors(
                            containerColor = skin.primary,
                            contentColor = skin.onPrimary,
                        ),
                    ) {
                        Text("Sing this song")
                    }
                }
                if (isStartScreen) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        onLibraryClick?.let { openLibrary ->
                            Button(
                                onClick = openLibrary,
                                colors = ButtonDefaults.colors(
                                    containerColor = skin.primaryContainer,
                                    contentColor = skin.onPrimaryContainer,
                                ),
                            ) {
                                Text("Browse library")
                            }
                        }
                        onSettingsClick?.let { openSettings ->
                            Button(
                                onClick = openSettings,
                                colors = ButtonDefaults.colors(
                                    containerColor = skin.surfaceElevated,
                                    contentColor = skin.onSurface,
                                ),
                            ) {
                                Text("Settings")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (isStartScreen) {
                        "Use the D-pad to choose • OK or Search finds a song • Back opens the library"
                    } else {
                        "Use the D-pad to choose • Search finds a song • Back returns to the library"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = skin.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Search panel — selecting a song starts it immediately
        if (searchOpen) {
            PlayerSearchPanel(
                songs = songs,
                currentSong = currentFillerSong,
                queue = emptyList(),
                baseUrl = baseUrl,
                onQueueSong = { picked ->
                    searchOpen = false
                    keyboardController?.hide()
                    beginScratchTransition(picked)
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
                allowCurrentSelection = true,
            )
        }
    }
}
