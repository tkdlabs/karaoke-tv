package com.tkdlabs.karaoke.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes a short bar-chime cascade in memory and plays it through
 * AudioTrack. No external audio asset is required.
 */
object TransitionChimes {
    private const val SAMPLE_RATE = 44_100
    private const val DURATION_MS = 3_000
    private const val TWO_PI = Math.PI * 2.0
    private const val MASTER_GAIN = 0.42f

    // High C-major pentatonic notes (C6 through D7).
    private val NOTE_FREQUENCIES = doubleArrayOf(
        1046.50,
        1174.66,
        1318.51,
        1567.98,
        1760.00,
        2093.00,
        2349.32,
    )

    // Inharmonic bar/tubular-bell partial ratios, amplitudes, and decay times.
    private val PARTIAL_RATIOS = doubleArrayOf(1.0, 2.756, 5.404, 8.933)
    private val PARTIAL_AMPS = doubleArrayOf(0.58, 0.27, 0.11, 0.05)
    private val PARTIAL_DECAYS = doubleArrayOf(0.78, 0.36, 0.18, 0.09)

    private val lock = Any()
    private var activeTrack: AudioTrack? = null

    fun play(seed: Long) {
        Thread {
            try {
                val pcm = synthesize(seed)
                val track = createTrack(pcm.size * 2) ?: return@Thread
                synchronized(lock) {
                    activeTrack?.let { previous ->
                        runCatching { previous.stop() }
                        runCatching { previous.release() }
                    }
                    activeTrack = track
                }

                val written = track.write(pcm, 0, pcm.size)
                if (written <= 0) {
                    PlaybackLogger.event("chime_error", "write_result" to written)
                    finishTrack(track)
                    return@Thread
                }
                val durationMs = pcm.size / 2 * 1000L / SAMPLE_RATE
                track.play()
                PlaybackLogger.event("chime_play", "duration_ms" to durationMs)
                Thread.sleep(durationMs + 120L)
                finishTrack(track)
            } catch (e: Exception) {
                PlaybackLogger.event("chime_error", "error" to (e.message ?: "unknown"))
            }
        }.apply {
            isDaemon = true
            name = "TransitionChimes"
        }.start()
    }

    private fun finishTrack(track: AudioTrack) {
        synchronized(lock) {
            if (activeTrack === track) activeTrack = null
        }
        runCatching { track.stop() }
        runCatching { track.release() }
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
        val attackSamples = SAMPLE_RATE * 0.002

        var onsetMs = 0f
        repeat(8) {
            val baseFrequency = NOTE_FREQUENCIES[random.nextInt(NOTE_FREQUENCIES.size)]
            val frequency = baseFrequency * (1.0 + (random.nextDouble() - 0.5) * 0.006)
            val velocity = 0.55f + random.nextFloat() * 0.45f
            val pan = (random.nextFloat() - 0.5f) * 1.1f
            val leftGain = 0.5f * (1f - pan)
            val rightGain = 0.5f * (1f + pan)
            val onsetSample = (onsetMs * SAMPLE_RATE / 1000f).toInt()
            val tailSamples = min(totalSamples - onsetSample, (SAMPLE_RATE * 1.9).toInt())

            for (i in 0 until tailSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                var sample = 0.0
                for (partial in PARTIAL_RATIOS.indices) {
                    val partialFrequency = frequency * PARTIAL_RATIOS[partial]
                    if (partialFrequency >= SAMPLE_RATE * 0.45) continue
                    val amplitude = PARTIAL_AMPS[partial] * exp(-t / PARTIAL_DECAYS[partial])
                    sample += amplitude * sin(TWO_PI * partialFrequency * t)
                }
                val attack = min(1.0, i / attackSamples).toFloat()
                val value = (sample * attack * velocity * MASTER_GAIN).toFloat()
                mixLeft[onsetSample + i] += value * leftGain
                mixRight[onsetSample + i] += value * rightGain
            }
            onsetMs += 85f + random.nextFloat() * 65f
        }

        val pcm = ShortArray(totalSamples * 2)
        val fadeSamples = (SAMPLE_RATE * 0.25).toInt()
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
