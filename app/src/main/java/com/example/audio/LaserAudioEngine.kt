package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class LaserAudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun playLaserShot(baseFreqHz: Float, suppressed: Boolean) {
        vibrate(durationMs = 28L, amplitude = if (suppressed) 80 else 170)
        scope.launch {
            val endFreq = (baseFreqHz * 0.24f).coerceAtLeast(90f)
            val durationMs = if (suppressed) 85 else 130
            playSweep(
                startHz = if (suppressed) baseFreqHz * 0.72f else baseFreqHz,
                endHz = endFreq,
                durationMs = durationMs,
                volume = if (suppressed) 0.16f else 0.32f,
            )
        }
    }

    fun playHitConfirm() {
        vibrate(durationMs = 18L, amplitude = 120)
        scope.launch {
            playSweep(startHz = 1350f, endHz = 1850f, durationMs = 65, volume = 0.26f)
        }
    }

    fun playElimination() {
        vibrate(durationMs = 75L, amplitude = 220)
        scope.launch {
            playSweep(startHz = 520f, endHz = 110f, durationMs = 210, volume = 0.35f)
            playSweep(startHz = 880f, endHz = 1480f, durationMs = 110, volume = 0.28f)
        }
    }

    fun playPowerUp() {
        vibrate(durationMs = 55L, amplitude = 160)
        scope.launch {
            playSweep(startHz = 440f, endHz = 1320f, durationMs = 190, volume = 0.30f)
        }
    }

    fun playDamageTaken() {
        vibrate(durationMs = 95L, amplitude = 255)
        scope.launch {
            playSweep(startHz = 190f, endHz = 70f, durationMs = 180, volume = 0.36f)
        }
    }

    fun playLootOpen() {
        vibrate(durationMs = 60L, amplitude = 180)
        scope.launch {
            playSweep(startHz = 523f, endHz = 659f, durationMs = 110, volume = 0.26f)
            playSweep(startHz = 659f, endHz = 1046f, durationMs = 220, volume = 0.30f)
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Ignore hardware vibration restrictions
        }
    }

    private fun playSweep(startHz: Float, endHz: Float, durationMs: Int, volume: Float) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return
        val pcm = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count.toFloat()
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 3.8f)
            val sample = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = sample.toShort()
        }
        try {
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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 30L)
            track.stop()
            track.release()
        } catch (_: Exception) {
            // Gracefully skip if audio device unavailable in container
        }
    }
}
