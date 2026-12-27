package com.tkdlabs.karaoke.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes a multi-second DJ-style vinyl record scratch with a slowing
 * turntable feel and plays it through a preloaded static AudioTrack. No
 * external audio asset is bundled.
 */
object VinylScratch {
    const val DURATION_MS = 3_000L
    private const val ACCEL_END = 0.18f
    private const val SAMPLE_RATE = 48_000
    private const val TWO_PI = Math.PI * 2.0
    private const val MASTER_GAIN = 0.38f

    private val lock = Any()
    private var readyTrack: AudioTrack? = null
    private var activeTrack: AudioTrack? = null
    private var prewarmStarted = false

    /** Synthesize and preload the scratch clip early so the first pick has no delay. */
    fun prewarm() {
        synchronized(lock) {
            if (prewarmStarted) return
            prewarmStarted = true
        }
        Thread {
            try {
                val pcm = synthesize()
                val track = createTrack(pcm.size * 2) ?: return@Thread
                val written = track.write(pcm, 0, pcm.size)
                if (written > 0) {
                    synchronized(lock) {
                        readyTrack?.let { runCatching { it.release() } }
                        readyTrack = track
                    }
                } else {
                    runCatching { track.release() }
                    PlaybackLogger.event("vinyl_scratch_prewarm_error", "write_result" to written)
                }
            } catch (e: Exception) {
                PlaybackLogger.event("vinyl_scratch_prewarm_error", "error" to (e.message ?: "unknown"))
            }
        }.apply {
            isDaemon = true
            name = "VinylScratchPrewarm"
        }.start()
    }

    fun play() {
        val selected = synchronized(lock) { readyTrack }
        if (selected == null) {
            playSynthesized()
            return
        }
        try {
            val previous = synchronized(lock) {
                val prev = activeTrack
                activeTrack = selected
                prev
            }
            if (previous != null && previous !== selected) {
                runCatching { previous.stop() }
            }
            runCatching { selected.stop() }
            selected.reloadStaticData()
            selected.play()
            PlaybackLogger.event("vinyl_scratch_play", "duration_ms" to DURATION_MS, "preloaded" to true)
        } catch (e: Exception) {
            PlaybackLogger.event("vinyl_scratch_error", "error" to (e.message ?: "unknown"))
            playSynthesized()
        }
    }

    private fun playSynthesized() {
        Thread {
            try {
                val pcm = synthesize()
                val track = createTrack(pcm.size * 2) ?: return@Thread
                val written = track.write(pcm, 0, pcm.size)
                if (written <= 0) {
                    PlaybackLogger.event("vinyl_scratch_error", "write_result" to written)
                    runCatching { track.release() }
                    return@Thread
                }
                synchronized(lock) {
                    activeTrack?.let { previous ->
                        runCatching { previous.stop() }
                        if (previous !== readyTrack) runCatching { previous.release() }
                    }
                    activeTrack = track
                }
                track.play()
                PlaybackLogger.event("vinyl_scratch_play", "duration_ms" to DURATION_MS, "preloaded" to false)
                Thread.sleep(DURATION_MS + 120L)
                synchronized(lock) {
                    if (activeTrack === track) activeTrack = null
                }
                runCatching { track.stop() }
                runCatching { track.release() }
            } catch (e: Exception) {
                PlaybackLogger.event("vinyl_scratch_error", "error" to (e.message ?: "unknown"))
            }
        }.apply {
            isDaemon = true
            name = "VinylScratch"
        }.start()
    }

    private fun createTrack(bufferBytes: Int): AudioTrack? {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()
        val minBuffer = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val bufferSize = maxOf(minBuffer, bufferBytes)
        return runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull()
    }

    private fun synthesize(): ShortArray {
        val random = Random(0x5C2A7C4FL)
        val totalSamples = (SAMPLE_RATE * DURATION_MS / 1000L).toInt()
        val noiseL = FloatArray(totalSamples) { random.nextFloat() * 2f - 1f }
        val noiseR = FloatArray(totalSamples) { random.nextFloat() * 2f - 1f }
        val mixL = FloatArray(totalSamples)
        val mixR = FloatArray(totalSamples)

        // A few scratch strokes whose spacing widens as the record slows down,
        // scaled to fill the full clip regardless of the configured duration.
        val durationMs = DURATION_MS.toFloat()
        val strokeStartsMs = floatArrayOf(0.00f, 0.14f, 0.32f, 0.56f).map { it * durationMs }
        val strokeDurationsMs = floatArrayOf(0.115f, 0.16f, 0.22f, 0.36f).map { it * durationMs }
        val strokePans = floatArrayOf(-0.35f, 0.32f, -0.22f, 0.18f)
        val strokeGains = floatArrayOf(1f, 0.93f, 0.86f, 0.78f)

        var lowL = 0f
        var lowR = 0f
        var smoothL = 0f
        var smoothR = 0f
        var tonePhase = 0.0

        for (i in 0 until totalSamples) {
            val ms = i * 1000f / SAMPLE_RATE
            val t = (ms / DURATION_MS).coerceIn(0f, 1f)

            var envelope = 0f
            var activeStroke = 0
            var strokeProgress = 0f
            for (stroke in strokeStartsMs.indices) {
                val localMs = ms - strokeStartsMs[stroke]
                if (localMs >= 0f && localMs < strokeDurationsMs[stroke]) {
                    val u = localMs / strokeDurationsMs[stroke]
                    val e = sin(PI * u).toFloat().let { it * it }
                    if (e > envelope) {
                        envelope = e
                        activeStroke = stroke
                        strokeProgress = u
                    }
                }
            }

            // Brief wind-up, then spin-down, for both filter cutoff and tone pitch.
            val windUp = t < ACCEL_END
            val sweep = if (windUp) {
                val u = t / ACCEL_END
                0.85f + 0.55f * sin(PI * u / 2.0).toFloat()
            } else {
                val u = ((t - ACCEL_END) / (1f - ACCEL_END)).coerceIn(0f, 1f)
                1.40f - 1.12f * u.pow(1.25f)
            }

            // Moving high-pass noise creates the needle/friction scratch character.
            val strokePitch = 1f - 0.24f * strokeProgress
            val cutoff = (2700f * sweep * strokePitch + 420f).coerceIn(320f, 6500f)
            val alpha = (1.0 - exp(-TWO_PI * cutoff / SAMPLE_RATE)).toFloat().coerceIn(0.001f, 0.95f)
            lowL += alpha * (noiseL[i] - lowL)
            lowR += alpha * (noiseR[i] - lowR)
            val highL = noiseL[i] - lowL
            val highR = noiseR[i] - lowR
            smoothL += 0.55f * (highL - smoothL)
            smoothR += 0.55f * (highR - smoothR)

            val scratch = envelope * strokeGains[activeStroke] * MASTER_GAIN
            val pan = strokePans[activeStroke]
            val panL = 0.5f * (1f - pan)
            val panR = 0.5f * (1f + pan)

            // Turntable tone winds up briefly, then falls as the record slows down.
            val toneFreq = if (windUp) {
                val u = t / ACCEL_END
                150.0 * (420.0 / 150.0).pow(u.toDouble())
            } else {
                val u = ((t - ACCEL_END) / (1f - ACCEL_END)).coerceIn(0f, 1f)
                420.0 * (45.0 / 420.0).pow(u.toDouble())
            }
            tonePhase += TWO_PI * toneFreq / SAMPLE_RATE
            val toneEnv = if (windUp) {
                0.55f + 0.45f * (t / ACCEL_END)
            } else {
                ((1f - t) / (1f - ACCEL_END)).coerceIn(0f, 1f)
            }
            val tone = (
                sin(tonePhase) * 0.58 +
                    sin(tonePhase * 2.0) * 0.18 +
                    sin(tonePhase * 3.0) * 0.08
                ).toFloat() * toneEnv * 0.17f

            val click = if (ms < 14f) {
                (1f - ms / 14f) * sin(TWO_PI * 95.0 * ms / 1000.0).toFloat() * 0.12f
            } else {
                0f
            }

            mixL[i] += smoothL * scratch * (1.1f + 0.4f * panL) + tone * (0.7f + 0.3f * panL) + click
            mixR[i] += smoothR * scratch * (1.1f + 0.4f * panR) + tone * (0.7f + 0.3f * panR) + click
        }

        val pcm = ShortArray(totalSamples * 2)
        val fadeInSamples = (SAMPLE_RATE * 0.006).toInt().coerceAtLeast(1)
        val fadeOutSamples = (SAMPLE_RATE * 0.12).toInt().coerceAtLeast(1)
        for (i in 0 until totalSamples) {
            val fadeIn = if (i < fadeInSamples) i.toFloat() / fadeInSamples else 1f
            val fadeOut = if (i > totalSamples - fadeOutSamples) {
                (totalSamples - i).toFloat() / fadeOutSamples
            } else {
                1f
            }
            val fade = fadeIn * fadeOut
            val left = (mixL[i] * fade).coerceIn(-1f, 1f)
            val right = (mixR[i] * fade).coerceIn(-1f, 1f)
            pcm[i * 2] = (left * Short.MAX_VALUE).toInt().toShort()
            pcm[i * 2 + 1] = (right * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }
}
