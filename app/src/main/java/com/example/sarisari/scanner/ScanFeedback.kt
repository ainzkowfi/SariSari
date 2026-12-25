package com.example.sarisari.scanner

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.sin

class ScanFeedback(context: Context) {
    // Pre-synthesized crisp 1850 Hz POS beep on STREAM_MUSIC / USAGE_MEDIA so it stays audible
    // even when notification sounds are muted, with ToneGenerator fallback.
    private val beepTrack: AudioTrack? = createStaticBeepTrack()

    private val toneGenerator: ToneGenerator? = if (beepTrack == null) {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 100)
        } catch (_: RuntimeException) {
            null
        }
    } else {
        null
    }

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun playSuccess(beepEnabled: Boolean = true, vibrationEnabled: Boolean = true) {
        if (beepEnabled) {
            playBeep()
        }
        if (vibrationEnabled) {
            playVibration()
        }
    }

    private fun playBeep() {
        val track = beepTrack
        if (track != null) {
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.reloadStaticData()
                track.play()
                return
            } catch (_: Exception) {
                // Fall back to ToneGenerator below if AudioTrack fails
            }
        }
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 95)
        } catch (_: Exception) {
            // Ignore audio errors on devices/emulators without audio sinks
        }
    }

    private fun playVibration() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(45L)
            }
        } catch (_: Exception) {
            // Ignore devices without vibrator hardware
        }
    }

    fun release() {
        try {
            beepTrack?.stop()
        } catch (_: Exception) {
            // Ignore stop errors if track was never played
        }
        try {
            beepTrack?.release()
        } catch (_: Exception) {
            // Safe teardown
        }
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
            // Safe teardown
        }
    }

    private fun createStaticBeepTrack(): AudioTrack? {
        return try {
            val sampleRate = 44100
            val durationMs = 95
            val numSamples = (sampleRate * durationMs) / 1000
            val frequencyHz = 1850.0
            val fadeSamples = (sampleRate * 6) / 1000 // 6ms ramp prevents clicks/pops
            val samples = ShortArray(numSamples) { i ->
                val envelope = when {
                    i < fadeSamples -> i.toFloat() / fadeSamples
                    i > numSamples - fadeSamples -> (numSamples - i).toFloat() / fadeSamples
                    else -> 1f
                }
                val angle = 2.0 * PI * frequencyHz * i / sampleRate
                (sin(angle) * Short.MAX_VALUE * 0.7f * envelope).toInt().toShort()
            }
            val bufferBytes = samples.size * 2
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
                .apply {
                    write(samples, 0, samples.size)
                }
        } catch (_: Exception) {
            null
        }
    }
}
