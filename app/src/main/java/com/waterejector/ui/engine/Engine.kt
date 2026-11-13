package com.waterejector.ui.engine

import android.media.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*
import kotlin.math.*

enum class WaveType { SINE, COSINE, SIN_COS }
enum class PlayMode { FIXED, SWEEP_EXP_UP, SWEEP_EXP_DOWN, SWEEP_CYCLE, PULSE, AM_MODULATION, FM_MODULATION, BEAT_FREQUENCY, DAMPED_OSCILLATION, MULTI_TONE, CHIRP }
enum class Preset(val label: String, val hz: Int) {
    L80("80 Hz", 80), L100("100 Hz", 100), L120("120 Hz", 120), L140("140 Hz", 140),
    S150("150 Hz", 150), S160("160 Hz", 160), S165("165 Hz ⭐ Recommended", 165),
    S170("170 Hz", 170), S180("180 Hz", 180), H190("190 Hz", 190), H200("200 Hz", 200),
    H220("220 Hz", 220), H250("250 Hz", 250), H300("300 Hz", 300)
}

data class TelemetryData(val rms: Float, val spl: Float, val energy: Float)
enum class EngineState { IDLE, PLAYING, PAUSED, STOPPING, DESTROYED }

class Engine {
    private var state = EngineState.IDLE
    private val stateMutex = Mutex()
    private var currentFrequency = 165f
    private var currentWave = WaveType.SINE
    private var mode = PlayMode.FIXED
    private var volume = 1f
    private var phaseShift = 0.0
    private var track: AudioTrack? = null
    private var scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // Protected by stateMutex when reading/writing
    private var playbackJob: Job? = null

    val isPlaying get() = state == EngineState.PLAYING || state == EngineState.PAUSED
    val isPaused get() = state == EngineState.PAUSED

    var onFrequencyChanged: ((Float) -> Unit)? = null
    var onTelemetryUpdate: ((TelemetryData) -> Unit)? = null

    fun setFrequency(hz: Int) { currentFrequency = hz.toFloat().coerceIn(20f, 500f) }
    fun setVolume(v: Float) { volume = v.coerceIn(0f, 1f) }
    fun setPhase(deg: Float) { phaseShift = deg * (PI / 180.0) }

    fun playMode(hz: Int, w: WaveType, m: PlayMode) {
        scope.launch {
            val jobToJoin = stateMutex.withLock {
                if (state == EngineState.DESTROYED) return@launch

                currentFrequency = hz.toFloat().coerceIn(20f, 500f)
                currentWave = w
                mode = m

                if (state == EngineState.PLAYING || state == EngineState.PAUSED) {
                    state = EngineState.STOPPING
                }
                playbackJob
            }

            jobToJoin?.join()

            stateMutex.withLock {
                if (state == EngineState.DESTROYED) return@launch
                state = EngineState.PLAYING
                playbackJob = scope.launch {
                    audioLoop()
                }
            }
        }
    }

    fun pause() {
        scope.launch {
            stateMutex.withLock {
                if (state == EngineState.PLAYING) {
                    track?.pause()
                    state = EngineState.PAUSED
                }
            }
        }
    }

    fun resume() {
        scope.launch {
            stateMutex.withLock {
                // AudioTrack.STATE_INITIALIZED represents the init-state, not play-state
                if (state == EngineState.PAUSED && track?.state == AudioTrack.STATE_INITIALIZED) {
                    track?.play()
                    state = EngineState.PLAYING
                }
            }
        }
    }

    suspend fun stopInternal() {
        val jobToJoin = stateMutex.withLock {
            if (state == EngineState.PLAYING || state == EngineState.PAUSED) {
                state = EngineState.STOPPING
            }
            playbackJob
        }
        jobToJoin?.join()
    }

    fun stop() {
        scope.launch {
            stopInternal()
        }
    }

    fun destroy() {
        scope.launch {
            stopInternal()

            stateMutex.withLock {
                state = EngineState.DESTROYED
                val t = track
                try {
                    t?.pause()
                    t?.stop()
                    t?.flush()
                    t?.release()
                } catch (e: Exception) {}
                track = null
                playbackJob = null
            }

            scope.cancel()
            // In case the engine is reused after destruction (not recommended, but safe)
            scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        }
    }

    private suspend fun audioLoop() {
        val rate = 44100
        val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(rate / 10)
        val buf = ShortArray(minBuf * 2)

        stateMutex.withLock {
            val t = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(buf.size * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()

            if (t.state != AudioTrack.STATE_INITIALIZED) {
                t.release()
                state = EngineState.IDLE
                return
            }
            t.play()
            track = t
        }

        var angle = 0.0
        var fade = 0f
        var samples = 0L
        val fadeStep = 1f / (rate * 0.15f)
        var lastFreq = -1f
        var emaEnergy = 0f

        while (currentCoroutineContext().isActive) {
            val s = stateMutex.withLock { state }

            if (s == EngineState.STOPPING && fade <= 0f) break
            if (s == EngineState.PAUSED) {
                delay(50)
                continue
            }
            if (s == EngineState.IDLE || s == EngineState.DESTROYED) break

            var bufSq = 0.0
            var uiFreq = currentFrequency
            val localTrack = stateMutex.withLock { track } ?: break

            for (i in buf.indices) {
                val t = samples.toDouble() / rate
                var f = currentFrequency.toDouble()
                var ampMult = 1.0

                when (mode) {
                    PlayMode.SWEEP_EXP_UP -> f = 100.0 * 3.0.pow((t % 1.5) / 1.5)
                    PlayMode.SWEEP_EXP_DOWN -> f = 300.0 * (1.0 / 3.0).pow((t % 1.5) / 1.5)
                    PlayMode.SWEEP_CYCLE -> f = if (t % 3.0 < 1.5) 100.0 * 3.0.pow((t % 3.0) / 1.5) else 300.0 * (1.0 / 3.0).pow(((t % 3.0) - 1.5) / 1.5)
                    PlayMode.PULSE -> if (t % 0.8 >= 0.5) ampMult = 0.0
                    PlayMode.AM_MODULATION -> ampMult = 1.0 + 0.5 * sin(10.0 * PI * t)
                    PlayMode.FM_MODULATION -> f += 10.0 * sin(4.0 * PI * t)
                    PlayMode.DAMPED_OSCILLATION -> ampMult = exp(-4.0 * (t % 1.0))
                    PlayMode.CHIRP -> f = 100.0 + 100.0 * (t % 2.0)
                    else -> {}
                }

                val waveAmp = when (mode) {
                    PlayMode.BEAT_FREQUENCY -> {
                        uiFreq = 165f
                        (sin(2.0 * PI * 165.0 * t) + sin(2.0 * PI * 170.0 * t)) / 2.0
                    }
                    PlayMode.MULTI_TONE -> {
                        uiFreq = 165f
                        (sin(2.0 * PI * 150.0 * t) + sin(2.0 * PI * 165.0 * t) + sin(2.0 * PI * 180.0 * t)) / 3.0
                    }
                    else -> {
                        angle = (angle + 2.0 * PI * f / rate) % (2.0 * PI)
                        val r = angle + phaseShift
                        uiFreq = f.toFloat()
                        when (currentWave) {
                            WaveType.SINE -> sin(r)
                            WaveType.COSINE -> cos(r)
                            WaveType.SIN_COS -> (sin(r) + cos(r)) / sqrt(2.0)
                        }
                    }
                }

                fade = if (s == EngineState.STOPPING) {
                    (fade - fadeStep).coerceAtLeast(0f)
                } else {
                    (fade + fadeStep).coerceAtMost(1f)
                }

                val finalAmp = waveAmp * ampMult * volume * (0.5 * (1.0 - cos(PI * fade)))
                bufSq += finalAmp * finalAmp
                buf[i] = (finalAmp * Short.MAX_VALUE).toInt().toShort()
                samples++
            }

            try {
                val w = localTrack.write(buf, 0, buf.size)
                if (w == AudioTrack.ERROR_DEAD_OBJECT) {
                    stateMutex.withLock {
                        track?.release()
                        track = null
                    }
                    continue
                }
                if (w < 0) break
            } catch (e: Exception) {
                break
            }

            val rms = sqrt(bufSq / buf.size).toFloat()
            emaEnergy = (emaEnergy * 0.95f) + (bufSq.toFloat() * 0.05f)

            withContext(Dispatchers.Main.immediate) {
                if (abs(uiFreq - lastFreq) >= 1f) {
                    lastFreq = uiFreq
                    onFrequencyChanged?.invoke(uiFreq)
                }
                onTelemetryUpdate?.invoke(TelemetryData(rms, if (rms > 0) 20f * log10(rms / 1e-5f) else 0f, emaEnergy))
            }
        }

        stateMutex.withLock {
            if (state != EngineState.DESTROYED) state = EngineState.IDLE
            val t = track
            try {
                t?.pause()
                t?.stop()
                t?.flush()
                t?.release()
            } catch (e: Exception) {}
            track = null
        }
    }
}