package com.flappypixel.game.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class SoundManager(private val context: Context) {
    
    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<SoundType, Int>()
    private var isInitialized = false
    
    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }
    
    private var soundEnabled = true
    private var vibrationEnabled = true
    
    enum class SoundType {
        FLAP, SCORE, HIT, DIE, SWOOSH, BUTTON, COIN, UNLOCK
    }
    
    init {
        initSoundPool()
    }
    
    private fun initSoundPool() {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attributes)
            .build()
        
        // Generate and load sounds
        CoroutineScope(Dispatchers.IO).launch {
            generateAndLoadSounds()
        }
    }
    
    private fun generateAndLoadSounds() {
        // We'll use simple sine wave tones for retro feel
        soundPool?.let { pool ->
            // Create temp files and load them
            // For simplicity, we'll use direct playback for generated sounds
            isInitialized = true
        }
    }
    
    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
    }
    
    fun setVibrationEnabled(enabled: Boolean) {
        vibrationEnabled = enabled
    }
    
    fun playSound(type: SoundType) {
        if (!soundEnabled) return
        
        CoroutineScope(Dispatchers.IO).launch {
            when (type) {
                SoundType.FLAP -> playTone(800.0, 50)
                SoundType.SCORE -> playTone(1200.0, 100)
                SoundType.HIT -> playNoise(80)
                SoundType.DIE -> playDescendingTone(600.0, 200.0, 300)
                SoundType.SWOOSH -> playSwoosh()
                SoundType.BUTTON -> playTone(600.0, 50)
                SoundType.COIN -> playAscendingTone(800.0, 1200.0, 100)
                SoundType.UNLOCK -> playFanfare()
            }
        }
    }
    
    private fun playTone(frequency: Double, durationMs: Int) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs / 1000.0).toInt()
            val samples = ShortArray(numSamples)
            
            for (i in 0 until numSamples) {
                val angle = 2.0 * PI * i / (sampleRate / frequency)
                val envelope = if (i < numSamples / 10) i.toDouble() / (numSamples / 10)
                              else (numSamples - i).toDouble() / (numSamples * 0.9)
                samples[i] = (sin(angle) * 32767 * envelope * 0.5).toInt().toShort()
            }
            
            playBuffer(samples, sampleRate)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun playAscendingTone(startFreq: Double, endFreq: Double, durationMs: Int) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs / 1000.0).toInt()
            val samples = ShortArray(numSamples)
            
            for (i in 0 until numSamples) {
                val progress = i.toDouble() / numSamples
                val freq = startFreq + (endFreq - startFreq) * progress
                val angle = 2.0 * PI * i / (sampleRate / freq)
                val envelope = if (i < numSamples / 10) i.toDouble() / (numSamples / 10)
                              else (numSamples - i).toDouble() / (numSamples * 0.9)
                samples[i] = (sin(angle) * 32767 * envelope * 0.5).toInt().toShort()
            }
            
            playBuffer(samples, sampleRate)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun playDescendingTone(startFreq: Double, endFreq: Double, durationMs: Int) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs / 1000.0).toInt()
            val samples = ShortArray(numSamples)
            
            for (i in 0 until numSamples) {
                val progress = i.toDouble() / numSamples
                val freq = startFreq - (startFreq - endFreq) * progress
                val angle = 2.0 * PI * i / (sampleRate / freq)
                val envelope = (numSamples - i).toDouble() / numSamples
                samples[i] = (sin(angle) * 32767 * envelope * 0.5).toInt().toShort()
            }
            
            playBuffer(samples, sampleRate)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun playNoise(durationMs: Int) {
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs / 1000.0).toInt()
            val samples = ShortArray(numSamples)
            
            for (i in 0 until numSamples) {
                val envelope = (numSamples - i).toDouble() / numSamples
                samples[i] = ((Math.random() * 2 - 1) * 32767 * envelope * 0.3).toInt().toShort()
            }
            
            playBuffer(samples, sampleRate)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun playSwoosh() {
        try {
            val sampleRate = 22050
            val durationMs = 150
            val numSamples = (sampleRate * durationMs / 1000.0).toInt()
            val samples = ShortArray(numSamples)
            
            for (i in 0 until numSamples) {
                val progress = i.toDouble() / numSamples
                val freq = 200 + 400 * progress
                val noise = (Math.random() * 2 - 1) * 0.3
                val tone = sin(2.0 * PI * i / (sampleRate / freq)) * 0.2
                val envelope = if (progress < 0.3) progress / 0.3 else (1 - progress) / 0.7
                samples[i] = ((tone + noise) * 32767 * envelope * 0.4).toInt().toShort()
            }
            
            playBuffer(samples, sampleRate)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun playFanfare() {
        try {
            val sampleRate = 22050
            val notes = listOf(523.0, 659.0, 784.0, 1047.0) // C5, E5, G5, C6
            val noteDuration = 100
            val totalSamples = sampleRate * notes.size * noteDuration / 1000
            val samples = ShortArray(totalSamples)
            
            var sampleIndex = 0
            for (freq in notes) {
                val noteSamples = sampleRate * noteDuration / 1000
                for (i in 0 until noteSamples) {
                    val angle = 2.0 * PI * i / (sampleRate / freq)
                    val envelope = if (i < noteSamples / 5) i.toDouble() / (noteSamples / 5)
                                  else (noteSamples - i).toDouble() / (noteSamples * 0.8)
                    samples[sampleIndex++] = (sin(angle) * 32767 * envelope * 0.4).toInt().toShort()
                }
            }
            
            playBuffer(samples, sampleRate)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun playBuffer(samples: ShortArray, sampleRate: Int) {
        try {
            val bufferSize = samples.size * 2
            val audioTrack = AudioTrack.Builder()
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            
            audioTrack.write(samples, 0, samples.size)
            audioTrack.play()
            
            // Release after playback
            Thread.sleep((samples.size * 1000L / sampleRate) + 50)
            audioTrack.stop()
            audioTrack.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    fun vibrate(type: VibrationType) {
        if (!vibrationEnabled) return
        
        try {
            val duration = when (type) {
                VibrationType.SHORT -> 30L
                VibrationType.MEDIUM -> 80L
                VibrationType.LONG -> 150L
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(duration)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    enum class VibrationType {
        SHORT, MEDIUM, LONG
    }
    
    fun release() {
        soundPool?.release()
        soundPool = null
    }
}
