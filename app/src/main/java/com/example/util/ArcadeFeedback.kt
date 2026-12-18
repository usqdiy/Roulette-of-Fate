package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

/**
 * Offline synthesized sound ticks, celebratory chime, and crisp haptics.
 * Completely identical regardless of spin mode.
 */
class ArcadeFeedback(context: Context) {
    private val appContext = context.applicationContext

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val tickPcm: ShortArray = buildTone(frequencyHz = 920.0, durationMs = 22, amplitude = 0.25)
    private val drawTickPcm: ShortArray = buildTone(frequencyHz = 660.0, durationMs = 18, amplitude = 0.18)
    private val winChimePcm: ShortArray = buildChordSequence(
        notes = listOf(523.25 to 90, 659.25 to 90, 783.99 to 110, 1046.50 to 260)
    )

    fun vibrateTick(enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(10L)
        }
    }

    fun vibrateWin(enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 45, 50, 75), -1))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(110L)
        }
    }

    suspend fun playSliceTick(enabled: Boolean) {
        if (!enabled) return
        playPcm(tickPcm)
    }

    suspend fun playDrawTick(enabled: Boolean) {
        if (!enabled) return
        playPcm(drawTickPcm)
    }

    suspend fun playWinChime(enabled: Boolean) {
        if (!enabled) return
        playPcm(winChimePcm)
    }

    private suspend fun playPcm(samples: ShortArray) = withContext(Dispatchers.Default) {
        try {
            val byteSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize.coerceAtLeast(AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L) / SAMPLE_RATE + 40L
            kotlinx.coroutines.delay(sleepMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Gracefully ignore audio hardware limitations in headless environments
        }
    }

    private fun buildTone(frequencyHz: Double, durationMs: Int, amplitude: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        return ShortArray(count) { i ->
            val env = (1.0 - i.toDouble() / count.toDouble()).let { it * it }
            val value = sin(2.0 * PI * frequencyHz * i / SAMPLE_RATE) * amplitude * env
            (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun buildChordSequence(notes: List<Pair<Double, Int>>): ShortArray {
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.second) / 1000 }
        val output = ShortArray(totalSamples)
        var offset = 0
        for ((freq, ms) in notes) {
            val count = (SAMPLE_RATE * ms) / 1000
            for (i in 0 until count) {
                val progress = i.toDouble() / count.toDouble()
                val env = (1.0 - progress * 0.75) * kotlin.math.min(1.0, i / 120.0)
                val v = sin(2.0 * PI * freq * i / SAMPLE_RATE) * 0.30 * env
                output[offset + i] = (v * Short.MAX_VALUE).toInt().toShort()
            }
            offset += count
        }
        return output
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}
