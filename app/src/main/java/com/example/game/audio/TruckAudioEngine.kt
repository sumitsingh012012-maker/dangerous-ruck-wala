package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class TruckAudioEngine {

    @Volatile private var running = false
    @Volatile private var muted = false
    @Volatile private var rpmTarget = 800f
    @Volatile private var throttleTarget = 0f
    @Volatile private var hornActive = false
    @Volatile private var brakeSqueal = false
    @Volatile private var reverseBeep = false
    @Volatile private var rainLevel = 0f
    @Volatile private var waterSplash = false
    @Volatile private var collisionGain = 0f
    @Volatile private var gearShiftPulse = 0f

    private var workerThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun setSoundEnabled(enabled: Boolean) {
        muted = !enabled
    }

    fun updateTelemetry(
        rpm: Float,
        throttle: Float,
        horn: Boolean,
        brakingHard: Boolean,
        reversing: Boolean,
        rainIntensity: Float,
        inWater: Boolean
    ) {
        rpmTarget = rpm.coerceIn(650f, 3600f)
        throttleTarget = throttle.coerceIn(0f, 1f)
        hornActive = horn
        brakeSqueal = brakingHard
        reverseBeep = reversing
        rainLevel = rainIntensity.coerceIn(0f, 1f)
        waterSplash = inWater
    }

    fun triggerCollision(intensity: Float = 1f) {
        collisionGain = intensity.coerceIn(0.2f, 1f)
    }

    fun triggerGearShift() {
        gearShiftPulse = 0.7f
    }

    fun start() {
        if (running) return
        running = true
        workerThread = thread(start = true, name = "TruckAudioEngine", isDaemon = true) {
            val sampleRate = 22050
            val bufferSamples = 512
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferSamples * 2)

            val track = try {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                running = false
                return@thread
            }

            audioTrack = track
            try {
                track.play()
            } catch (_: Throwable) {
                running = false
                return@thread
            }

            val pcm = ShortArray(bufferSamples)
            var phaseEngine = 0.0
            var phaseSub = 0.0
            var phaseHorn1 = 0.0
            var phaseHorn2 = 0.0
            var phaseBeep = 0.0
            var beepTimer = 0.0
            var smoothedRpm = 800.0
            val twoPi = 2.0 * PI

            while (running) {
                if (muted) {
                    pcm.fill(0)
                    try {
                        track.write(pcm, 0, pcm.size)
                        Thread.sleep(20)
                    } catch (_: Throwable) {
                        break
                    }
                    continue
                }

                val col = collisionGain
                if (collisionGain > 0f) collisionGain = (collisionGain - 0.08f).coerceAtLeast(0f)
                val shift = gearShiftPulse
                if (gearShiftPulse > 0f) gearShiftPulse = (gearShiftPulse - 0.12f).coerceAtLeast(0f)

                for (i in 0 until bufferSamples) {
                    smoothedRpm += (rpmTarget - smoothedRpm) * 0.002
                    val engineFreq = (smoothedRpm / 60.0) * 1.45 // diesel firing freq
                    phaseEngine += twoPi * engineFreq / sampleRate
                    phaseSub += twoPi * (engineFreq * 0.5) / sampleRate
                    if (phaseEngine > twoPi) phaseEngine -= twoPi
                    if (phaseSub > twoPi) phaseSub -= twoPi

                    // Diesel chug harmonic + turbo whine
                    val diesel = (sin(phaseEngine) * 0.55 +
                        sin(phaseEngine * 2.0) * 0.30 +
                        sin(phaseSub) * 0.45) * (0.14 + throttleTarget * 0.16)

                    // Rain / water noise
                    val white = Random.nextFloat() * 2f - 1f
                    val envNoise = white * (rainLevel * 0.06f + if (waterSplash) 0.14f else 0f)

                    // Indian dual-tone air horn
                    var hornSample = 0.0
                    if (hornActive) {
                        phaseHorn1 += twoPi * 349.2 / sampleRate
                        phaseHorn2 += twoPi * 440.0 / sampleRate
                        if (phaseHorn1 > twoPi) phaseHorn1 -= twoPi
                        if (phaseHorn2 > twoPi) phaseHorn2 -= twoPi
                        hornSample = (sin(phaseHorn1) + sin(phaseHorn2) * 0.9 + sin(phaseHorn1 * 2.0) * 0.25) * 0.20
                    }

                    // Reverse warning beeper
                    var revSample = 0.0
                    if (reverseBeep) {
                        beepTimer += 1.0 / sampleRate
                        if (beepTimer >= 0.7) beepTimer = 0.0
                        if (beepTimer < 0.28) {
                            phaseBeep += twoPi * 1150.0 / sampleRate
                            if (phaseBeep > twoPi) phaseBeep -= twoPi
                            revSample = sin(phaseBeep) * 0.10
                        }
                    } else {
                        beepTimer = 0.0
                    }

                    // Brake hiss / squeal
                    val brakeSample = if (brakeSqueal) white * 0.055f else 0f

                    // Impact thud & gear clunk
                    val impactSample = if (col > 0.01f) {
                        (Random.nextFloat() * 2f - 1f) * col * 0.45f
                    } else 0f
                    val shiftSample = if (shift > 0.01f) {
                        sin(phaseSub * 3.0).toFloat() * shift * 0.15f
                    } else 0f

                    val mixed = (diesel + envNoise + hornSample + revSample + brakeSample + impactSample + shiftSample)
                        .coerceIn(-0.95, 0.95)
                    pcm[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                }

                try {
                    track.write(pcm, 0, pcm.size)
                } catch (_: Throwable) {
                    break
                }
            }

            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
            audioTrack = null
        }
    }

    fun release() {
        running = false
        workerThread?.interrupt()
        workerThread = null
    }
}
