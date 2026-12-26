package com.tkdlabs.karaoke.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes short bar-chime cascades in memory and plays them through
 * preloaded AudioTrack instances so playback starts together with the visual
 * sparkle transition.
 */
object TransitionChimes {
    private const val SAMPLE_RATE = 48_000
    private const val DURATION_MS = 2_400
    private const val TWO_PI = Math.PI * 2.0
    private const val MASTER_GAIN = 0.34f
    private const val STRIKE_COUNT = 12
    private const val ATTACK_SECONDS = 0.0015
    private const val TAIL_SECONDS = 1.15
    private const val PREWARM_COUNT = 3

    // High C-major pentatonic notes (C7 through E8) for a bright sparkle.
    private val NOTE_FREQUENCIES = doubleArrayOf(
        2093.00, // C7
        2349.32, // D7
        2637.02, // E7
        3135.96, // G7
        3520.00, // A7
        4186.01, // C8
        4698.64, // D8
        5274.04, // E8
    )

    // Inharmonic bar/tubular-bell partial ratios, amplitudes, and decay times.
    private val PARTIAL_RATIOS = doubleArrayOf(1.0, 2.756, 5.404, 8.933)
    private val PARTIAL_AMPS = doubleArrayOf(0.52, 0.26, 0.12, 0.05)
    private val PARTIAL_DECAYS = doubleArrayOf(0.55, 0.25, 0.12, 0.06)

    private val lock = Any()
    private var activeTrack: AudioTrack? = null
    private val preloadedTracks = mutableListOf<AudioTrack>()
    private var prewarmStarted = false

    /** Render and preload chime variants early so the first transition has no audio delay. */
    fun prewarm() {
        synchronized(lock) {
            if (prewarmStarted) return
            prewarmStarted = true
        }
        Thread {
            for (index in 0 until PREWARM_COUNT) {
                try {
                    val pcm = synthesize(seed = 0x51A7C41FL + index * 7919L)
                    val track = createTrack(pcm.size * 2) ?: continue
                    val written = track.write(pcm, 0, pcm.size)
                    if (written > 0) {
                        synchronized(lock) {
                            preloadedTracks += track
                        }
                    } else {
                        track.release()
                    }
                } catch (e: Exception) {
                    PlaybackLogger.event("chime_prewarm_error", "error" to (e.message ?: "unknown"))
                }
            }
        }.apply {
            isDaemon = true
            name = "TransitionChimesPrewarm"
        }.start()
    }

    fun play(seed: Long) {
        val selected = synchronized(lock) {
            if (preloadedTracks.isEmpty()) {
                null
            } else {
                val index = ((seed and Long.MAX_VALUE) % preloadedTracks.size).toInt()
                preloadedTracks[index]
            }
        }
        if (selected == null) {
            playSynthesized(seed)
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
            PlaybackLogger.event("chime_play", "duration_ms" to DURATION_MS, "preloaded" to true)
        } catch (e: Exception) {
            PlaybackLogger.event("chime_error", "error" to (e.message ?: "unknown"))
        }
    }

    private fun playSynthesized(seed: Long) {
        Thread {
            try {
                val pcm = synthesize(seed)
                val track = createTrack(pcm.size * 2) ?: return@Thread
                val written = track.write(pcm, 0, pcm.size)
                if (written <= 0) {
                    PlaybackLogger.event("chime_error", "write_result" to written)
                    track.release()
                    return@Thread
                }
                synchronized(lock) {
                    activeTrack?.let { previous ->
                        runCatching { previous.stop() }
                        runCatching { previous.release() }
                    }
                    activeTrack = track
                }
                track.play()
                PlaybackLogger.event("chime_play", "duration_ms" to DURATION_MS, "preloaded" to false)
                Thread.sleep(DURATION_MS + 120L)
                synchronized(lock) {
                    if (activeTrack === track) activeTrack = null
                }
                runCatching { track.stop() }
                runCatching { track.release() }
            } catch (e: Exception) {
                PlaybackLogger.event("chime_error", "error" to (e.message ?: "unknown"))
            }
        }.apply {
            isDaemon = true
            name = "TransitionChimes"
        }.start()
    }

    private fun createTrack(bufferBytes: Int): AudioTrack? {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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

    private fun synthesize(seed: Long): ShortArray {
        val random = Random(seed)
        val totalSamples = SAMPLE_RATE * DURATION_MS / 1000
        val mixLeft = FloatArray(totalSamples)
        val mixRight = FloatArray(totalSamples)
        val attackSamples = (SAMPLE_RATE * ATTACK_SECONDS).toInt().coerceAtLeast(1)
        val maxTailSamples = (SAMPLE_RATE * TAIL_SECONDS).toInt()

        var onsetMs = 0f
        repeat(STRIKE_COUNT) {
            val baseFrequency = NOTE_FREQUENCIES[random.nextInt(NOTE_FREQUENCIES.size)]
            val frequency = baseFrequency * (1.0 + (random.nextDouble() - 0.5) * 0.008)
            val velocity = 0.55f + random.nextFloat() * 0.45f
            val pan = (random.nextFloat() - 0.5f) * 1.2f
            val leftGain = 0.5f * (1f - pan)
            val rightGain = 0.5f * (1f + pan)
            val onsetSample = (onsetMs * SAMPLE_RATE / 1000f).toInt()
            val tailSamples = min(totalSamples - onsetSample, maxTailSamples)
            if (tailSamples <= 0) return@repeat

            for (partial in PARTIAL_RATIOS.indices) {
                val partialFrequency = frequency * PARTIAL_RATIOS[partial]
                if (partialFrequency >= SAMPLE_RATE * 0.48) continue

                val omega = TWO_PI * partialFrequency / SAMPLE_RATE
                val twoCos = 2.0 * cos(omega)
                var previous2 = 0.0
                var previous1 = sin(omega)
                var envelope = PARTIAL_AMPS[partial] * velocity * MASTER_GAIN
                val decayFactor = exp(-1.0 / (SAMPLE_RATE * PARTIAL_DECAYS[partial]))

                for (i in 0 until tailSamples) {
                    val y = previous1
                    val next = twoCos * previous1 - previous2
                    previous2 = previous1
                    previous1 = next

                    val attack = if (i < attackSamples) i.toFloat() / attackSamples else 1f
                    val value = (y * envelope * attack).toFloat()
                    mixLeft[onsetSample + i] += value * leftGain
                    mixRight[onsetSample + i] += value * rightGain
                    envelope *= decayFactor
                }
            }
            onsetMs += 45f + random.nextFloat() * 75f
        }

        val pcm = ShortArray(totalSamples * 2)
        val fadeSamples = (SAMPLE_RATE * 0.22).toInt()
        val fadeStart = totalSamples - fadeSamples
        for (i in 0 until totalSamples) {
            val fade = if (i > fadeStart) {
                1f - (i - fadeStart).toFloat() / fadeSamples
            } else {
                1f
            }
            val left = (mixLeft[i] * fade).coerceIn(-1f, 1f)
            val right = (mixRight[i] * fade).coerceIn(-1f, 1f)
            pcm[i * 2] = (left * Short.MAX_VALUE).toInt().toShort()
            pcm[i * 2 + 1] = (right * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }
}
