package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.ToneGenerator
import android.media.AudioManager
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight, safe procedural engine hum and SFX synthesizer.
 * Gracefully no-ops if audio hardware is unavailable (e.g. headless emulators).
 */
class EngineSoundManager {
    @Volatile private var running = false
    @Volatile private var enabled = true
    @Volatile private var rpm = 0.14f
    @Volatile private var active = false
    private var audioThread: Thread? = null
    private var toneGenerator: ToneGenerator? = null

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun start() {
        if (running) return
        running = true
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 38)
        } catch (_: Throwable) {
            toneGenerator = null
        }

        audioThread = thread(start = true, isDaemon = true, name = "EngineAudio") {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@thread

            val bufSize = maxOf(minBuf, 2048)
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
                        AudioFormatBuilderCompat.build(sampleRate)
                    )
                    .setBufferSizeInBytes(bufSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track.play()

                val pcm = ShortArray(512)
                var phase1 = 0.0
                var phase2 = 0.0
                while (running) {
                    if (!enabled || !active) {
                        pcm.fill(0)
                        track.write(pcm, 0, pcm.size)
                        Thread.sleep(24)
                        continue
                    }
                    val targetFreq = 52.0 + rpm.coerceIn(0.1f, 1.0f) * 145.0
                    val amp = (650 + rpm * 1200).toDouble()
                    val inc1 = 2.0 * PI * targetFreq / sampleRate
                    val inc2 = 2.0 * PI * (targetFreq * 2.01) / sampleRate
                    for (i in pcm.indices) {
                        phase1 += inc1
                        phase2 += inc2
                        val s = sin(phase1) * 0.65 + sin(phase2) * 0.25 + sin(phase1 * 0.5) * 0.15
                        pcm[i] = (s * amp).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
                // Silent fallback if audio device is unavailable
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun update(currentRpm: Float, isRunning: Boolean) {
        rpm = currentRpm
        active = isRunning
    }

    fun playEvent(event: DrivingEvent.EventType) {
        if (!enabled) return
        try {
            when (event) {
                DrivingEvent.EventType.HORN -> toneGenerator?.startTone(ToneGenerator.TONE_SUP_DIAL, 190)
                DrivingEvent.EventType.CRASH -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 180)
                DrivingEvent.EventType.SCRAPE -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
                DrivingEvent.EventType.NEAR_MISS -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 85)
                DrivingEvent.EventType.SHIFT -> toneGenerator?.startTone(ToneGenerator.TONE_CDMA_PIP, 38)
                DrivingEvent.EventType.GO -> toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 160)
                DrivingEvent.EventType.FINISH -> toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 320)
                DrivingEvent.EventType.FAIL -> toneGenerator?.startTone(ToneGenerator.TONE_SUP_ERROR, 260)
            }
        } catch (_: Throwable) {
        }
    }

    fun release() {
        running = false
        active = false
        try {
            audioThread?.interrupt()
            audioThread = null
            toneGenerator?.release()
            toneGenerator = null
        } catch (_: Throwable) {
        }
    }
}

private object AudioFormatBuilderCompat {
    fun build(sampleRate: Int): AudioFormat = AudioFormat.Builder()
        .setSampleRate(sampleRate)
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
        .build()
}
