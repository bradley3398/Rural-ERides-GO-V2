package com.example.hardware

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Lightweight real-time procedural PCM audio engine for Volt County 3D.
 * Synthesizes pitch-shifted electric FOC/hub motor whine, wind rush at speed,
 * gravel/wet road tire hiss, and regenerative braking tone using Android's
 * native AudioTrack with zero external audio files or runtime permissions.
 */
class VoltCountyPevAudioEngine {
    private val sampleRate = 22050
    private val running = AtomicBoolean(false)
    private val muted = AtomicBoolean(false)

    @Volatile private var speedMph: Float = 0f
    @Volatile private var throttle: Float = 0f
    @Volatile private var brake: Float = 0f
    @Volatile private var boost: Boolean = false
    @Volatile private var roughSurface: Boolean = false

    private var renderThread: Thread? = null

    fun setTelemetry(
        speedMph: Float,
        throttle: Float,
        brake: Float,
        boost: Boolean,
        roughSurface: Boolean
    ) {
        this.speedMph = speedMph.coerceIn(0f, 110f)
        this.throttle = throttle.coerceIn(0f, 1f)
        this.brake = brake.coerceIn(0f, 1f)
        this.boost = boost
        this.roughSurface = roughSurface
    }

    fun setMuted(isMuted: Boolean) {
        muted.set(isMuted)
    }

    fun start() {
        if (isTestEnvironment()) return
        if (!running.compareAndSet(false, true)) return

        val thread = Thread({
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                if (minBuf <= 0) {
                    running.set(false)
                    return@Thread
                }
                val chunkSamples = 512
                val bufferBytes = maxOf(minBuf, chunkSamples * 4)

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
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                val pcm = ShortArray(chunkSamples)
                var phase1 = 0.0
                var phase2 = 0.0
                var phaseSub = 0.0
                var phaseRegen = 0.0
                var noiseLp = 0f
                var gravelBp = 0f
                var lcg = 0x1234567

                var smoothSpeed = 0f
                var smoothThrottle = 0f
                var smoothBrake = 0f
                var smoothGain = 0f

                val twoPi = 2.0 * PI
                val invSr = 1.0 / sampleRate

                while (running.get()) {
                    val targetGain = if (muted.get()) 0f else 1f
                    val tSpeed = speedMph
                    val tThrot = throttle
                    val tBrake = brake
                    val isBoost = boost
                    val isRough = roughSurface

                    for (i in 0 until chunkSamples) {
                        smoothSpeed += (tSpeed - smoothSpeed) * 0.0025f
                        smoothThrottle += (tThrot - smoothThrottle) * 0.006f
                        smoothBrake += (tBrake - smoothBrake) * 0.008f
                        smoothGain += (targetGain - smoothGain) * 0.004f

                        if (smoothGain < 0.001f) {
                            pcm[i] = 0
                            continue
                        }

                        val speedNorm = (smoothSpeed / 65f).coerceIn(0f, 1.4f)

                        // FOC / Sine-wave electric motor harmonics
                        val baseFreq = 95.0 + smoothSpeed * 7.8 + (if (isBoost) 45.0 else 0.0)
                        val harmonicFreq = baseFreq * 2.015
                        val subFreq = 46.0 + smoothSpeed * 1.45

                        phase1 += twoPi * baseFreq * invSr
                        phase2 += twoPi * harmonicFreq * invSr
                        phaseSub += twoPi * subFreq * invSr
                        if (phase1 > twoPi) phase1 -= twoPi
                        if (phase2 > twoPi) phase2 -= twoPi
                        if (phaseSub > twoPi) phaseSub -= twoPi

                        val motorDrive = (0.04f + smoothThrottle * 0.20f + (if (isBoost) 0.12f else 0f)) *
                            (0.22f + speedNorm * 0.85f).coerceAtMost(1.1f)
                        val motorSig = (
                            sin(phase1).toFloat() * 0.56f +
                                sin(phase2).toFloat() * 0.28f +
                                sin(phaseSub).toFloat() * 0.22f
                            ) * motorDrive

                        // Regenerative braking high-pitched whine when slowing down
                        val regenFreq = 420.0 + smoothSpeed * 11.0
                        phaseRegen += twoPi * regenFreq * invSr
                        if (phaseRegen > twoPi) phaseRegen -= twoPi
                        val regenSig = if (smoothBrake > 0.05f && smoothSpeed > 2f) {
                            sin(phaseRegen).toFloat() * smoothBrake * (speedNorm.coerceAtMost(1f)) * 0.14f
                        } else {
                            0f
                        }

                        // Fast LCG white noise for wind rush & tire/gravel roll
                        lcg = lcg * 1664525 + 1013904223
                        val white = ((lcg ushr 16) and 0x7FFF) / 16383.5f - 1.0f

                        // Low-pass wind rush
                        val windAlpha = (0.04f + speedNorm * 0.16f).coerceIn(0.03f, 0.26f)
                        noiseLp += (white - noiseLp) * windAlpha
                        val windVol = (speedNorm * speedNorm * 0.24f).coerceAtMost(0.32f)
                        val windSig = noiseLp * windVol

                        // Gravel / wet surface crunch
                        val hpNoise = white - noiseLp
                        gravelBp += (hpNoise - gravelBp) * 0.35f
                        val surfaceGain = if (isRough) 0.16f else 0.045f
                        val tireSig = gravelBp * surfaceGain * (speedNorm.coerceAtMost(1.2f))

                        val mixed = ((motorSig + regenSig + windSig + tireSig) * smoothGain)
                            .coerceIn(-0.85f, 0.85f)
                        pcm[i] = (mixed * 24000f).toInt().coerceIn(-32767, 32767).toShort()
                    }

                    val written = track.write(pcm, 0, chunkSamples)
                    if (written < 0) break
                }
            } catch (_: Throwable) {
                // Fail silently on unsupported audio devices or emulators without audio HAL
            } finally {
                runCatching {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                }
                running.set(false)
            }
        }, "VoltCountyPevAudio")
        thread.isDaemon = true
        renderThread = thread
        thread.start()
    }

    fun stop() {
        running.set(false)
        renderThread?.interrupt()
        renderThread = null
    }

    private fun isTestEnvironment(): Boolean {
        val fp = Build.FINGERPRINT?.lowercase() ?: ""
        return fp.contains("robolectric") || abs(sampleRate) <= 0
    }
}
