package com.tkdlabs.karaoke

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tkdlabs.karaoke.data.KaraokeApi
import com.tkdlabs.karaoke.data.Settings
import com.tkdlabs.karaoke.data.Song
import com.tkdlabs.karaoke.ui.FillerPlayerScreen
import com.tkdlabs.karaoke.ui.PlayerScreen
import com.tkdlabs.karaoke.ui.SettingsScreen
import com.tkdlabs.karaoke.ui.SongGridScreen
import com.tkdlabs.karaoke.ui.SongsState
import com.tkdlabs.karaoke.ui.StartScreen
import com.tkdlabs.karaoke.ui.TransitionOverlay
import com.tkdlabs.karaoke.ui.theme.KaraokeTheme
import com.tkdlabs.karaoke.ui.theme.SkinBackdrop
import com.tkdlabs.karaoke.ui.theme.SkinCatalog
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = Settings(applicationContext)

        setContent {
            val skinId by settings.skinId.collectAsState(initial = Settings.DEFAULT_SKIN_ID)
            val skin = remember(skinId) { SkinCatalog.byId(skinId) }
            KaraokeTheme(skin) {
                val navController = rememberNavController()
                val storedUrl by settings.backendUrl.collectAsState(initial = Settings.DEFAULT_URL)
                val baseUrl = remember(storedUrl) { Settings.normalizeBackendUrl(storedUrl) }
                val defaultVocalIndex by settings.defaultVocalIndex.collectAsState(initial = Settings.DEFAULT_VOCAL_INDEX)
                val defaultLyricsMode by settings.defaultLyricsMode.collectAsState(initial = Settings.DEFAULT_LYRICS_MODE)
                val defaultLyricsSource by settings.defaultLyricsSource.collectAsState(initial = Settings.DEFAULT_LYRICS_SOURCE)
                val showGeneratedIntro by settings.showGeneratedIntro.collectAsState(initial = Settings.DEFAULT_SHOW_GENERATED_INTRO)
                val startCountdownSeconds by settings.startCountdownSeconds.collectAsState(initial = Settings.DEFAULT_START_COUNTDOWN_SECONDS)
                val fillerSongId by settings.fillerSongId.collectAsState(initial = Settings.DEFAULT_FILLER_SONG_ID)
                val transitionConfig by settings.transitionConfig.collectAsState(initial = Settings.DEFAULT_TRANSITION_CONFIG)
                var songsState by remember { mutableStateOf<SongsState>(SongsState.Loading) }
                var currentSong by remember { mutableStateOf<Song?>(null) }
                var fillerActive by remember { mutableStateOf(false) }
                var activeFillerSong by remember { mutableStateOf<Song?>(null) }
                var queue by remember { mutableStateOf<List<Song>>(emptyList()) }
                var vocalIndex by remember { mutableIntStateOf(Settings.DEFAULT_VOCAL_INDEX) }
                var pitch by remember { mutableIntStateOf(0) }
                var transitionTrigger by remember { mutableIntStateOf(0) }
                var transitionReady by remember { mutableStateOf(false) }
                var transitionCancelled by remember { mutableStateOf(false) }
                var playbackStartAllowed by remember { mutableStateOf(true) }
                var videoRendering by remember { mutableStateOf(false) }
                var songsRetryKey by remember { mutableIntStateOf(0) }
                val scope = rememberCoroutineScope()
                val playableSongs = remember(songsState) {
                    (songsState as? SongsState.Success)
                        ?.songs
                        ?.filter { it.isPlayable }
                        .orEmpty()
                }
                val configuredFillerSong = remember(playableSongs, fillerSongId) {
                    fillerSongId
                        ?.takeUnless { it == Settings.RANDOM_FILLER_SONG_ID }
                        ?.let { id -> playableSongs.firstOrNull { it.id == id } }
                }
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val homeFillerActive = currentRoute == "home" &&
                    songsState is SongsState.Success &&
                    when (fillerSongId) {
                        null -> false
                        Settings.RANDOM_FILLER_SONG_ID -> playableSongs.isNotEmpty()
                        else -> configuredFillerSong != null
                    }
                val videoScreenActive = currentRoute == "player" || homeFillerActive
                val backdropAnimated = !videoScreenActive || !videoRendering
                LaunchedEffect(currentRoute) {
                    videoRendering = false
                }

                // Build the API client only when a backend URL has been configured.
                val api: KaraokeApi? = remember(baseUrl) {
                    baseUrl?.let { url ->
                        val moshi = Moshi.Builder()
                            .addLast(KotlinJsonAdapterFactory())
                            .build()
                        Retrofit.Builder()
                            .baseUrl("$url/")
                            .addConverterFactory(MoshiConverterFactory.create(moshi))
                            .build()
                            .create(KaraokeApi::class.java)
                    }
                }

                // Load songs when the backend URL changes. Keying on the Retrofit
                // proxy is unsafe: its Object.equals is not reflexive, so Compose
                // would treat the key as changed on every recomposition.
                LaunchedEffect(baseUrl, songsRetryKey) {
                    if (api == null) {
                        songsState = SongsState.Setup
                        return@LaunchedEffect
                    }
                    songsState = SongsState.Loading
                    songsState = try {
                        SongsState.Success(api.listSongs())
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        SongsState.Error(e.message ?: "Unknown error")
                    }
                }

                val playSelectedSong: (Song) -> Unit = { song ->
                    currentSong = song
                    fillerActive = false
                    activeFillerSong = null
                    queue = emptyList()
                    vocalIndex = defaultVocalIndex
                    pitch = 0
                    transitionCancelled = false
                    playbackStartAllowed = false
                    transitionReady = false
                    videoRendering = false
                    transitionTrigger += 1
                    navController.navigate("player")
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    SkinBackdrop(
                        modifier = Modifier.fillMaxSize(),
                        animated = backdropAnimated,
                    )
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            StartScreen(
                                state = songsState,
                                baseUrl = baseUrl ?: "",
                                fillerSongId = fillerSongId,
                                playableSongs = playableSongs,
                                transitionConfig = transitionConfig,
                                showGeneratedIntro = showGeneratedIntro,
                                defaultVocalIndex = defaultVocalIndex,
                                onVideoRenderingChanged = { videoRendering = it },
                                onRetry = { songsRetryKey += 1 },
                                onSongSelected = playSelectedSong,
                                onSettingsClick = {
                                    navController.navigate("settings")
                                },
                                onLibraryClick = {
                                    navController.navigate("grid")
                                },
                            )
                        }

                        composable("grid") {
                            SongGridScreen(
                                state = songsState,
                                baseUrl = baseUrl ?: "",
                                onRetry = { songsRetryKey += 1 },
                                onSongSelected = playSelectedSong,
                                onSettingsClick = {
                                    navController.navigate("settings")
                                },
                            )
                        }

                        composable("player") {
                            val song = currentSong
                            val client = api
                            val filler = activeFillerSong
                            when {
                                fillerActive && filler != null && client != null -> {
                                    FillerPlayerScreen(
                                        song = filler,
                                        baseUrl = baseUrl ?: "",
                                        songs = playableSongs,
                                        randomizeSongs = fillerSongId == Settings.RANDOM_FILLER_SONG_ID,
                                        transitionConfig = transitionConfig,
                                        showGeneratedIntro = showGeneratedIntro,
                                        vocalIndex = vocalIndex,
                                        onPickSong = { picked ->
                                            // Keep pitch and vocal level from the previous queue
                                            // when continuing straight into singing from filler.
                                            fillerActive = false
                                            activeFillerSong = null
                                            currentSong = picked
                                            queue = emptyList()
                                            transitionCancelled = false
                                            playbackStartAllowed = false
                                            transitionReady = false
                                            videoRendering = false
                                            transitionTrigger += 1
                                        },
                                        onBack = {
                                            fillerActive = false
                                            activeFillerSong = null
                                            currentSong = null
                                            queue = emptyList()
                                            transitionCancelled = true
                                            transitionReady = true
                                            navController.popBackStack()
                                        },
                                        onVideoRenderingChanged = { videoRendering = it },
                                    )
                                }
                                song != null && client != null -> {
                                    key(song.id) {
                                        PlayerScreen(
                                            song = song,
                                            baseUrl = baseUrl ?: "",
                                            api = client,
                                            songs = playableSongs,
                                            queue = queue,
                                            vocalIndex = vocalIndex,
                                            pitch = pitch,
                                            onVocalIndexChange = { vocalIndex = it },
                                            onPitchChange = { pitch = it },
                                            defaultLyricsMode = defaultLyricsMode,
                                            nativeLyrics = defaultLyricsSource == 1,
                                            showGeneratedIntro = showGeneratedIntro,
                                            startAllowed = playbackStartAllowed,
                                            onVideoRenderingChanged = { videoRendering = it },
                                            onQueueSong = { queued ->
                                                if (queued.id != song.id && queue.none { it.id == queued.id }) {
                                                    queue = queue + queued
                                                }
                                            },
                                            onRemoveQueued = { index ->
                                                queue = queue.filterIndexed { i, _ -> i != index }
                                            },
                                            onClearQueue = { queue = emptyList() },
                                            onSkipToNext = {
                                                val next = queue.firstOrNull()
                                                if (next != null) {
                                                    transitionCancelled = false
                                                    playbackStartAllowed = false
                                                    transitionReady = false
                                                    videoRendering = false
                                                    transitionTrigger += 1
                                                    pitch = 0
                                                    currentSong = next
                                                    queue = queue.drop(1)
                                                }
                                            },
                                            onSongEnded = {
                                                val next = queue.firstOrNull()
                                                if (next != null) {
                                                    transitionCancelled = false
                                                    playbackStartAllowed = false
                                                    transitionReady = false
                                                    videoRendering = false
                                                    transitionTrigger += 1
                                                    pitch = 0
                                                    currentSong = next
                                                    queue = queue.drop(1)
                                                } else {
                                                    val chosenFiller = if (fillerSongId == Settings.RANDOM_FILLER_SONG_ID) {
                                                        val candidates = playableSongs
                                                            .filter { it.id != song.id }
                                                            .ifEmpty { playableSongs }
                                                        candidates.randomOrNull()
                                                    } else {
                                                        configuredFillerSong
                                                    }
                                                    if (chosenFiller != null) {
                                                        activeFillerSong = chosenFiller
                                                        fillerActive = true
                                                        currentSong = null
                                                        queue = emptyList()
                                                        videoRendering = false
                                                        transitionReady = true
                                                    } else {
                                                        fillerActive = false
                                                        activeFillerSong = null
                                                        currentSong = null
                                                        queue = emptyList()
                                                        transitionReady = true
                                                        navController.popBackStack()
                                                    }
                                                }
                                            },
                                            onReady = {
                                                transitionReady = true
                                            },
                                            onBack = {
                                                fillerActive = false
                                                activeFillerSong = null
                                                currentSong = null
                                                queue = emptyList()
                                                transitionCancelled = true
                                                transitionReady = true
                                                navController.popBackStack()
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        composable("settings") {
                            SettingsScreen(
                                currentUrl = baseUrl ?: "",
                                currentSkinId = skinId,
                                currentVocalIndex = defaultVocalIndex,
                                currentLyricsMode = defaultLyricsMode,
                                currentLyricsSource = defaultLyricsSource,
                                playableSongs = playableSongs,
                                currentFillerSongId = fillerSongId,
                                currentShowGeneratedIntro = showGeneratedIntro,
                                currentStartCountdownSeconds = startCountdownSeconds,
                                onSaveUrl = { newUrl ->
                                    scope.launch { settings.setBackendUrl(newUrl) }
                                },
                                onSaveSkinId = { newSkinId ->
                                    scope.launch { settings.setSkinId(newSkinId) }
                                },
                                onSaveVocalIndex = { index ->
                                    scope.launch { settings.setDefaultVocalIndex(index) }
                                },
                                onSaveLyricsMode = { mode ->
                                    scope.launch { settings.setDefaultLyricsMode(mode) }
                                },
                                onSaveLyricsSource = { index ->
                                    scope.launch { settings.setDefaultLyricsSource(index) }
                                },
                                onSaveFillerSongId = { id ->
                                    scope.launch { settings.setFillerSongId(id) }
                                },
                                onSaveShowGeneratedIntro = { enabled ->
                                    scope.launch { settings.setShowGeneratedIntro(enabled) }
                                },
                                onSaveStartCountdownSeconds = { seconds ->
                                    scope.launch { settings.setStartCountdownSeconds(seconds) }
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }

                    TransitionOverlay(
                        trigger = transitionTrigger,
                        ready = transitionReady,
                        config = transitionConfig,
                        countdownSeconds = startCountdownSeconds,
                        cancelled = transitionCancelled,
                        onCountdownFinished = { playbackStartAllowed = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
