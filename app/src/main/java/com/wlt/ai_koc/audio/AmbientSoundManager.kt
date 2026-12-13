package com.wlt.ai_koc.audio
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientSoundType(val label: String) {
    NONE("Sessiz"),
    RAIN("Yağmur"),
    LIBRARY("Kütüphane"),
    LOFI("Lo-Fi")
}

class AmbientSoundManager(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) {
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun play(type: AmbientSoundType) {
        stop()
        if (type == AmbientSoundType.NONE) return

        val sampleRate = 22050
        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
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
            .setBufferSizeInBytes(bufferSize * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        track.play()

        playJob = scope.launch {
            val samples = ShortArray(sampleRate / 5) // 200ms bloklar
            var phase = 0.0
            var lastSample = 0.0

            while (isActive) {
                for (i in samples.indices) {
                    val raw = when (type) {
                        AmbientSoundType.NONE -> 0.0
                        AmbientSoundType.RAIN -> {
                            val white = Random.nextDouble(-1.0, 1.0)
                            lastSample = 0.85 * lastSample + 0.15 * white
                            lastSample * 0.22
                        }
                        AmbientSoundType.LIBRARY -> {
                            val softNoise = Random.nextDouble(-1.0, 1.0)
                            lastSample = 0.96 * lastSample + 0.04 * softNoise
                            val hum = sin(2.0 * PI * 110.0 * phase / sampleRate) * 0.015
                            (lastSample * 0.08) + hum
                        }
                        AmbientSoundType.LOFI -> {
                            val chord1 = sin(2.0 * PI * 220.0 * phase / sampleRate) * 0.035
                            val chord2 = sin(2.0 * PI * 261.63 * phase / sampleRate) * 0.030
                            val chord3 = sin(2.0 * PI * 329.63 * phase / sampleRate) * 0.025
                            val warmth = sin(2.0 * PI * 110.0 * phase / sampleRate) * 0.030
                            (chord1 + chord2 + chord3 + warmth) * 0.45
                        }
                    }
                    phase += 1.0
                    samples[i] = (raw.coerceIn(-0.5, 0.5) * Short.MAX_VALUE).toInt().toShort()
                }
                track.write(samples, 0, samples.size)
                delay(10)
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        audioTrack?.let {
            try {
                if (it.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    it.stop()
                }
                it.release()
            } catch (_: Exception) {
            }
        }
        audioTrack = null
    }
}