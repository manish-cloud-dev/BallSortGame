package com.ballsort.core.designsystem.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

@Singleton
class FeedbackController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val soundPool: SoundPool
    private val popSoundId: Int
    private val dropSoundId: Int
    private val errorSoundId: Int
    private val winSoundId: Int

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()

        popSoundId = loadTone("pop.wav", freqHz = 560.0, durationMs = 65)
        dropSoundId = loadTone("drop.wav", freqHz = 420.0, durationMs = 90)
        errorSoundId = loadTone("err.wav", freqHz = 190.0, durationMs = 140)
        winSoundId = loadTone("win.wav", freqHz = 780.0, durationMs = 260)
    }

    fun onSelect(sound: Boolean, haptics: Boolean) {
        if (sound) soundPool.play(popSoundId, 0.6f, 0.6f, 1, 0, 1.0f)
        if (haptics) vibrateTick()
    }

    fun onDrop(sound: Boolean, haptics: Boolean) {
        if (sound) soundPool.play(dropSoundId, 0.8f, 0.8f, 1, 0, 1.0f)
        if (haptics) vibrateTick()
    }

    fun onInvalid(sound: Boolean, haptics: Boolean) {
        if (sound) soundPool.play(errorSoundId, 0.7f, 0.7f, 1, 0, 1.0f)
        if (haptics) vibrateError()
    }

    fun onWin(sound: Boolean, haptics: Boolean) {
        if (sound) soundPool.play(winSoundId, 0.9f, 0.9f, 1, 0, 1.0f)
        if (haptics) vibrateWin()
    }

    private fun vibrateTick() {
        vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
    }

    private fun vibrateError() {
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 35, 45, 35), -1))
    }

    private fun vibrateWin() {
        vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
    }

    private fun loadTone(name: String, freqHz: Double, durationMs: Int): Int {
        val sampleRate = 22050
        val numSamples = (sampleRate * durationMs) / 1000
        val pcm = ByteArray(numSamples * 2)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 28.0)
            val sample = (sin(2.0 * PI * freqHz * t) * env * 24000.0).toInt().toShort()
            pcm[i * 2] = (sample.toInt() and 0xFF).toByte()
            pcm[i * 2 + 1] = ((sample.toInt() shr 8) and 0xFF).toByte()
        }
        val file = File(context.cacheDir, name)
        FileOutputStream(file).use { out ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray()).putInt(36 + pcm.size)
            header.put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            header.putInt(sampleRate).putInt(sampleRate * 2).putShort(2).putShort(16)
            header.put("data".toByteArray()).putInt(pcm.size)
            out.write(header.array())
            out.write(pcm)
        }
        return soundPool.load(file.absolutePath, 1)
    }
}
