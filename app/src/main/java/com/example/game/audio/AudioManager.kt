package com.example.game.audio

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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% original procedural audio synthesizer for Metro Dash.
 * Generates upbeat neon-arcade background music and zero-latency PCM sound effects offline.
 */
class AudioManager(private val context: Context) {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicVolume: Float = 0.55f
    @Volatile var sfxVolume: Float = 0.85f

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null
    private var coinStreak = 0
    private var lastCoinTimeMs = 0L

    private val sfxJump: ShortArray by lazy { synthSweep(260.0, 680.0, 0.16, 0.45, squareMix = 0.25) }
    private val sfxSlide: ShortArray by lazy { synthNoiseSweep(0.14, 0.30, lowPass = true) }
    private val sfxLane: ShortArray by lazy { synthSweep(320.0, 480.0, 0.08, 0.28, squareMix = 0.12) }
    private val sfxFootstep: ShortArray by lazy { synthPercussion(115.0, 0.045, 0.16) }
    private val sfxPowerUp: ShortArray by lazy { synthArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.075, 0.42) }
    private val sfxHoverboard: ShortArray by lazy { synthSweep(180.0, 820.0, 0.26, 0.48, squareMix = 0.35) }
    private val sfxShieldBreak: ShortArray by lazy { synthArpeggio(doubleArrayOf(640.0, 420.0, 260.0), 0.08, 0.50) }
    private val sfxCrash: ShortArray by lazy { synthCrash(0.32, 0.65) }
    private val sfxTap: ShortArray by lazy { synthSweep(540.0, 660.0, 0.05, 0.25, squareMix = 0.1) }
    private val sfxVictory: ShortArray by lazy { synthArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.5), 0.09, 0.45) }

    fun updateSettings(musicOn: Boolean, sfxOn: Boolean, musicVol: Float, sfxVol: Float) {
        musicEnabled = musicOn
        sfxEnabled = sfxOn
        musicVolume = musicVol.coerceIn(0f, 1f)
        sfxVolume = sfxVol.coerceIn(0f, 1f)
        if (!musicEnabled) {
            stopMusic()
        } else if (musicJob == null) {
            startMusic()
        }
    }

    fun startMusic() {
        if (!musicEnabled || musicJob?.isActive == true) return
        musicJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }
            musicTrack = track
            try {
                track.play()
                // Energetic original 16-step synthwave/arcade loop (132 BPM)
                val bassNotes = doubleArrayOf(
                    130.81, 130.81, 164.81, 196.00,
                    146.83, 146.83, 174.61, 220.00,
                    110.00, 110.00, 130.81, 164.81,
                    146.83, 196.00, 174.61, 164.81
                )
                val leadNotes = doubleArrayOf(
                    523.25, 0.0, 659.25, 783.99,
                    587.33, 659.25, 523.25, 0.0,
                    440.00, 523.25, 659.25, 783.99,
                    880.00, 783.99, 659.25, 587.33
                )
                val stepSamples = (sampleRate * 0.114).toInt() // 16th note feel
                val buffer = ShortArray(stepSamples)
                var step = 0
                var phaseBass = 0.0
                var phaseLead = 0.0

                while (isActive && musicEnabled) {
                    val bassFreq = bassNotes[step % bassNotes.size]
                    val leadFreq = leadNotes[step % leadNotes.size]
                    val vol = (musicVolume * 0.22f).coerceIn(0f, 0.35f)
                    val isKick = step % 4 == 0
                    val isHat = step % 2 == 1

                    for (i in 0 until stepSamples) {
                        val t = i.toDouble() / stepSamples
                        val envBass = exp(-3.5 * t)
                        val envLead = exp(-5.2 * t)
                        phaseBass += 2.0 * PI * bassFreq / sampleRate
                        val bassSig = (sin(phaseBass) * 0.7 + if (sin(phaseBass) > 0) 0.25 else -0.25) * envBass

                        var leadSig = 0.0
                        if (leadFreq > 0.0) {
                            phaseLead += 2.0 * PI * leadFreq / sampleRate
                            leadSig = sin(phaseLead) * 0.55 * envLead
                        }

                        var drum = 0.0
                        if (isKick) {
                            val kickFreq = 120.0 * exp(-18.0 * t) + 38.0
                            drum += sin(2.0 * PI * kickFreq * (i.toDouble() / sampleRate)) * exp(-9.0 * t) * 0.75
                        }
                        if (isHat) {
                            drum += (Random.nextDouble() * 2.0 - 1.0) * exp(-22.0 * t) * 0.16
                        }

                        val mixed = ((bassSig * 0.45 + leadSig * 0.38 + drum * 0.35) * vol)
                            .coerceIn(-0.95, 0.95)
                        buffer[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                    step++
                }
            } catch (_: Throwable) {
                // Safe exit if audio device paused
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {}
                if (musicTrack == track) musicTrack = null
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicTrack?.stop()
            musicTrack?.release()
        } catch (_: Throwable) {}
        musicTrack = null
    }

    fun playJump() = playPcm(sfxJump)
    fun playSlide() = playPcm(sfxSlide)
    fun playLaneSwitch() = playPcm(sfxLane)
    fun playFootstep() = playPcm(sfxFootstep, 0.55f)
    fun playPowerUp() {
        playPcm(sfxPowerUp)
        vibrate(25L)
    }
    fun playHoverboard() {
        playPcm(sfxHoverboard)
        vibrate(35L)
    }
    fun playShieldBreak() {
        playPcm(sfxShieldBreak)
        vibrate(60L)
    }
    fun playCrash() {
        playPcm(sfxCrash)
        vibrate(110L)
    }
    fun playButtonTap() = playPcm(sfxTap, 0.7f)
    fun playVictory() = playPcm(sfxVictory)

    fun playCoin() {
        if (!sfxEnabled) return
        val now = System.currentTimeMillis()
        coinStreak = if (now - lastCoinTimeMs < 550L) (coinStreak + 1).coerceAtMost(10) else 0
        lastCoinTimeMs = now
        val pitchScale = 1.0 + coinStreak * 0.055
        playPcm(synthSweep(880.0 * pitchScale, 1320.0 * pitchScale, 0.085, 0.36, squareMix = 0.08))
    }

    private fun playPcm(pcm: ShortArray, gainMultiplier: Float = 1f) {
        if (!sfxEnabled) return
        val effectiveVol = (sfxVolume * gainMultiplier).coerceIn(0f, 1f)
        if (effectiveVol <= 0.01f) return
        scope.launch {
            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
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
                track.setVolume(effectiveVol)
                track.play()
                delay(((pcm.size.toFloat() / sampleRate) * 1000f).toLong() + 45L)
            } catch (_: Throwable) {
                // Ignore audio hardware busy states
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {}
            }
        }
    }

    private fun vibrate(ms: Long) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        } catch (_: Throwable) {}
    }

    private fun synthSweep(
        startHz: Double,
        endHz: Double,
        durationSec: Double,
        amplitude: Double,
        squareMix: Double = 0.0
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val sine = sin(phase)
            val sq = if (sine >= 0.0) 1.0 else -1.0
            val env = (1.0 - t) * (1.0 - exp(-28.0 * t))
            val sample = ((sine * (1.0 - squareMix) + sq * squareMix) * env * amplitude).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthArpeggio(notes: DoubleArray, noteSec: Double, amplitude: Double): ShortArray {
        val perNote = (sampleRate * noteSec).toInt().coerceAtLeast(1)
        val out = ShortArray(perNote * notes.size)
        for (n in notes.indices) {
            var phase = 0.0
            for (i in 0 until perNote) {
                val t = i.toDouble() / perNote
                phase += 2.0 * PI * notes[n] / sampleRate
                val env = exp(-3.2 * t)
                val sig = (sin(phase) * 0.75 + sin(phase * 2.0) * 0.25) * env * amplitude
                out[n * perNote + i] = (sig.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    private fun synthNoiseSweep(durationSec: Double, amplitude: Double, lowPass: Boolean): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val raw = Random.nextDouble() * 2.0 - 1.0
            val filtered = if (lowPass) {
                prev = prev * 0.78 + raw * 0.22
                prev
            } else raw
            val env = sin(PI * t)
            out[i] = ((filtered * env * amplitude).coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthPercussion(freq: Double, durationSec: Double, amplitude: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = exp(-14.0 * t)
            val s = sin(2.0 * PI * (freq * (1.0 - 0.5 * t)) * (i.toDouble() / sampleRate)) * env * amplitude
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthCrash(durationSec: Double, amplitude: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var low = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val noise = Random.nextDouble() * 2.0 - 1.0
            low = low * 0.65 + noise * 0.35
            val thud = sin(2.0 * PI * (95.0 * exp(-6.0 * t)) * (i.toDouble() / sampleRate))
            val env = exp(-5.0 * t)
            val mixed = ((low * 0.55 + thud * 0.65) * env * amplitude).coerceIn(-1.0, 1.0)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun release() {
        stopMusic()
    }
}
