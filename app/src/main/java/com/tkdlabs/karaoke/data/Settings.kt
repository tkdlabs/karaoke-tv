package com.tkdlabs.karaoke.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.net.URI

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class Settings(private val context: Context) {
    private val backendUrlKey = stringPreferencesKey("backend_url")
    private val skinIdKey = stringPreferencesKey("skin_id")
    private val defaultVocalIndexKey = intPreferencesKey("default_vocal_index")
    private val defaultLyricsModeKey = intPreferencesKey("default_lyrics_mode")
    private val lyricsSourceKey = intPreferencesKey("lyrics_source")
    private val showGeneratedIntroKey = booleanPreferencesKey("show_generated_intro")
    private val startCountdownSecondsKey = intPreferencesKey("start_countdown_seconds")
    private val fillerSongIdKey = stringPreferencesKey("filler_song_id")
    private val transitionSparksKey = booleanPreferencesKey("hidden_transition_sparks")
    private val transitionCrossfadeKey = booleanPreferencesKey("hidden_transition_crossfade")
    private val transitionDurationMsKey = intPreferencesKey("hidden_transition_duration_ms")
    private val transitionSparkleVariantKey = stringPreferencesKey("hidden_transition_sparkle_variant")
    private val transitionChimesKey = booleanPreferencesKey("hidden_transition_chimes")

    val backendUrl: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[backendUrlKey] ?: DEFAULT_URL
    }

    val skinId: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[skinIdKey]?.takeIf { it in SKIN_IDS } ?: DEFAULT_SKIN_ID
    }

    val defaultVocalIndex: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[defaultVocalIndexKey] ?: DEFAULT_VOCAL_INDEX
    }

    val defaultLyricsMode: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[defaultLyricsModeKey] ?: DEFAULT_LYRICS_MODE
    }

    val defaultLyricsSource: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[lyricsSourceKey] ?: DEFAULT_LYRICS_SOURCE
    }

    val showGeneratedIntro: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[showGeneratedIntroKey] ?: DEFAULT_SHOW_GENERATED_INTRO
    }

    val startCountdownSeconds: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[startCountdownSecondsKey]
            ?.takeIf { it in COUNTDOWN_OPTIONS }
            ?: DEFAULT_START_COUNTDOWN_SECONDS
    }

    val fillerSongId: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[fillerSongIdKey]
    }

    val transitionConfig: Flow<TransitionConfig> = context.dataStore.data.map { prefs ->
        TransitionConfig(
            sparks = prefs[transitionSparksKey] ?: DEFAULT_TRANSITION_CONFIG.sparks,
            crossfade = prefs[transitionCrossfadeKey] ?: DEFAULT_TRANSITION_CONFIG.crossfade,
            durationMs = (prefs[transitionDurationMsKey] ?: DEFAULT_TRANSITION_CONFIG.durationMs)
                .coerceIn(MIN_TRANSITION_DURATION_MS, MAX_TRANSITION_DURATION_MS),
            sparkleVariant = prefs[transitionSparkleVariantKey]
                ?.lowercase()
                ?.takeIf { it in SPARKLE_VARIANTS }
                ?: DEFAULT_TRANSITION_CONFIG.sparkleVariant,
            chimes = prefs[transitionChimesKey] ?: DEFAULT_TRANSITION_CONFIG.chimes,
        )
    }

    suspend fun setBackendUrl(url: String) {
        context.dataStore.edit { prefs -> prefs[backendUrlKey] = url }
    }

    suspend fun setSkinId(skinId: String) {
        if (skinId in SKIN_IDS) {
            context.dataStore.edit { prefs -> prefs[skinIdKey] = skinId }
        }
    }

    suspend fun setDefaultVocalIndex(index: Int) {
        context.dataStore.edit { prefs -> prefs[defaultVocalIndexKey] = index }
    }

    suspend fun setDefaultLyricsMode(mode: Int) {
        context.dataStore.edit { prefs -> prefs[defaultLyricsModeKey] = mode }
    }

    suspend fun setDefaultLyricsSource(index: Int) {
        context.dataStore.edit { prefs -> prefs[lyricsSourceKey] = index }
    }

    suspend fun setShowGeneratedIntro(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[showGeneratedIntroKey] = enabled }
    }

    suspend fun setStartCountdownSeconds(seconds: Int) {
        if (seconds in COUNTDOWN_OPTIONS) {
            context.dataStore.edit { prefs -> prefs[startCountdownSecondsKey] = seconds }
        }
    }

    suspend fun setFillerSongId(songId: String?) {
        context.dataStore.edit { prefs ->
            if (songId == null) prefs.remove(fillerSongIdKey)
            else prefs[fillerSongIdKey] = songId
        }
    }

    suspend fun setTransitionConfig(
        sparks: Boolean? = null,
        crossfade: Boolean? = null,
        durationMs: Int? = null,
        sparkleVariant: String? = null,
        chimes: Boolean? = null,
    ) {
        context.dataStore.edit { prefs ->
            if (sparks != null) prefs[transitionSparksKey] = sparks
            if (crossfade != null) prefs[transitionCrossfadeKey] = crossfade
            if (chimes != null) prefs[transitionChimesKey] = chimes
            if (durationMs != null) {
                prefs[transitionDurationMsKey] = durationMs.coerceIn(
                    MIN_TRANSITION_DURATION_MS,
                    MAX_TRANSITION_DURATION_MS,
                )
            }
            if (sparkleVariant != null) {
                val normalized = sparkleVariant.lowercase()
                if (normalized in SPARKLE_VARIANTS) {
                    prefs[transitionSparkleVariantKey] = normalized
                }
            }
        }
    }

    companion object {
        const val DEFAULT_URL = ""
        const val DEFAULT_SKIN_ID = "neon"
        val SKIN_IDS = listOf("neon", "arcade", "disco", "classic")
        const val DEFAULT_VOCAL_INDEX = 1 // Guide
        const val DEFAULT_LYRICS_MODE = 1 // Lyrics (original language)
        const val DEFAULT_LYRICS_SOURCE = 0 // Video overlay
        const val DEFAULT_SHOW_GENERATED_INTRO = true
        const val DEFAULT_START_COUNTDOWN_SECONDS = 3
        val COUNTDOWN_OPTIONS = listOf(3, 5, 10)
        val DEFAULT_FILLER_SONG_ID: String? = null // Filler disabled
        const val RANDOM_FILLER_SONG_ID = "__random__"
        const val MIN_TRANSITION_DURATION_MS = 400
        const val MAX_TRANSITION_DURATION_MS = 3000
        val SPARKLE_VARIANTS = listOf("alternate", "wave", "stars", "burst")
        val DEFAULT_TRANSITION_CONFIG = TransitionConfig()

        // Lyrics modes: 0=Off, 1=Lyrics, 2=Romanized (video overlay variants)
        val LYRICS_MODES = listOf(
            LyricsMode(0, "Off", "original"),
            LyricsMode(1, "Lyrics", "overlay_lyrics"),
            LyricsMode(2, "Romanized", "overlay_romanized"),
        )

        // Lyrics source: how lyrics are rendered in the player
        val LYRICS_SOURCES = listOf(
            LyricsSource(0, "Video overlay"),
            LyricsSource(1, "Native (LRC)"),
        )

        /**
         * Normalize a user-entered backend address into a canonical base URL.
         *
         * Accepts "host", "host:port", or a full http(s) URL and returns a value
         * without a trailing slash. Retrofit needs the trailing slash, so callers
         * append it when configuring the client.
         */
        fun normalizeBackendUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isBlank()) return null
            val withScheme = if (trimmed.contains("://")) trimmed else "http://$trimmed"
            return try {
                val uri = URI(withScheme)
                val scheme = uri.scheme?.lowercase()
                val validScheme = scheme == "http" || scheme == "https"
                val validUrl = validScheme &&
                    !uri.host.isNullOrBlank() &&
                    uri.query == null &&
                    uri.fragment == null
                if (validUrl) withScheme else null
            } catch (_: Exception) {
                null
            }
        }
    }
}

data class LyricsMode(val index: Int, val label: String, val videoVariant: String)
data class LyricsSource(val index: Int, val label: String)

data class TransitionConfig(
    val sparks: Boolean = true,
    val crossfade: Boolean = true,
    val durationMs: Int = 1100,
    val sparkleVariant: String = "alternate",
    val chimes: Boolean = true,
)
