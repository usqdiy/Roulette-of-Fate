package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.domain.model.AppSettings
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * 소리와 진동. 소리는 앱 안에서 직접 만들어 파일이 필요 없다.
 * 칸이 100개여도 끊기지 않도록 재생기를 재사용하고 너무 촘촘한 틱은 건너뛴다.
 */
class ArcadeFeedback(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val executor = Executors.newSingleThreadExecutor()
    private val tickClip = Clip { tone(920.0, 22, 0.25) }
    private val winClip = Clip {
        chord(listOf(523.25 to 90, 659.25 to 90, 783.99 to 110, 1046.50 to 260))
    }
    private var lastTickAt = 0L

    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    fun tick(settings: AppSettings) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTickAt < 45L) return
        lastTickAt = now
        if (settings.soundEnabled) play(tickClip)
        if (settings.vibrationEnabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(10L)
            }
        }
    }

    fun win(settings: AppSettings) {
        if (settings.soundEnabled) play(winClip)
        if (settings.vibrationEnabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 45, 50, 75), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(110L)
            }
        }
    }

    private fun play(clip: Clip) {
        // 통화 중에는 소리를 내지 않는다.
        if (audioManager.mode != AudioManager.MODE_NORMAL) return
        try {
            executor.execute { runCatching { clip.play() } }
        } catch (_: RejectedExecutionException) {
            // 화면이 닫힌 뒤의 소리는 버린다.
        }
    }

    fun release() {
        executor.execute {
            tickClip.release()
            winClip.release()
        }
        executor.shutdown()
    }

    private class Clip(private val makeSamples: () -> ShortArray) {
        private var track: AudioTrack? = null

        fun play() {
            val ready = track?.also {
                it.stop()
                it.reloadStaticData()
            } ?: create().also { track = it }
            ready.play()
        }

        fun release() {
            track?.release()
            track = null
        }

        private fun create(): AudioTrack {
            val samples = makeSamples()
            return AudioTrack.Builder()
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
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
                .apply { write(samples, 0, samples.size) }
        }
    }

    private companion object {
        const val SAMPLE_RATE = 22050

        fun tone(frequencyHz: Double, durationMs: Int, amplitude: Double): ShortArray {
            val count = SAMPLE_RATE * durationMs / 1000
            return ShortArray(count) { i ->
                val fade = 1.0 - i.toDouble() / count
                (sin(2.0 * PI * frequencyHz * i / SAMPLE_RATE) * amplitude * fade * fade * Short.MAX_VALUE).toInt().toShort()
            }
        }

        fun chord(notes: List<Pair<Double, Int>>): ShortArray =
            notes.flatMap { (frequency, ms) ->
                val count = SAMPLE_RATE * ms / 1000
                List(count) { i ->
                    val envelope = (1.0 - i.toDouble() / count * 0.75) * min(1.0, i / 120.0)
                    (sin(2.0 * PI * frequency * i / SAMPLE_RATE) * 0.30 * envelope * Short.MAX_VALUE).toInt().toShort()
                }
            }.toShortArray()
    }
}
