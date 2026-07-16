package com.waterejector.ui.engine

import android.media.*
import kotlinx.coroutines.*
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

class Engine {
    @Volatile var isPlaying = false; private set
    @Volatile var isPaused = false; private set
    @Volatile private var currentFrequency = 165f
    @Volatile private var currentWave = WaveType.SINE
    @Volatile private var mode = PlayMode.FIXED
    @Volatile private var volume = 1f
    @Volatile private var fadingOut = false
    @Volatile private var phaseShift = 0.0

    private var track: AudioTrack? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    var onFrequencyChanged: ((Float) -> Unit)? = null
    var onTelemetryUpdate: ((TelemetryData) -> Unit)? = null
    fun playMode(hz: Int, w: WaveType, m: PlayMode) = start(hz.toFloat().coerceIn(20f, 500f), w, m)

    fun setFrequency(hz: Int) { currentFrequency = hz.toFloat().coerceIn(20f, 500f) }
    fun setVolume(v: Float) { volume = v.coerceIn(0f, 1f) }
    fun setPhase(deg: Float) { phaseShift = deg * (PI / 180.0) }
    fun pause() { track?.pause(); isPaused = true }
    fun resume() { track?.play(); isPaused = false }
    fun stop() { if (isPlaying) fadingOut = true }

    private fun start(hz: Float, w: WaveType, m: PlayMode) {
        if (isPlaying && !fadingOut) return
        currentFrequency = hz; currentWave = w; mode = m
        isPlaying = true; isPaused = false; fadingOut = false
        scope.launch { audioLoop() }
    }

    private fun resetState() { track = null; isPlaying = false; isPaused = false; fadingOut = false }

    private fun audioLoop() {
        val rate = 44100
        val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(rate / 10)
        val buf = ShortArray(minBuf)

        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(buf.size * 2).setTransferMode(AudioTrack.MODE_STREAM).build()
            if (track?.state != AudioTrack.STATE_INITIALIZED) { track?.release(); resetState(); return }
            track?.play()
        } catch (e: Exception) { resetState(); return }

        var angle = 0.0; var fade = 0f; var samples = 0L; var totalEnergy = 0f
        val fadeStep = 1f / (rate * 0.15f)
        var lastFreq = -1f

        while (isPlaying) {
            if (isPaused) { Thread.sleep(50); continue }
            var bufSq = 0.0

            for (i in buf.indices) {
                val t = samples.toDouble() / rate
                var f = currentFrequency.toDouble()
                var ampMult = 1.0

                // Math Models & Dynamic Frequencies
                when (mode) {
                    PlayMode.SWEEP_EXP_UP -> f = 100.0 * (3.0).pow((t % 1.5) / 1.5)
                    PlayMode.SWEEP_EXP_DOWN -> f = 300.0 * (1.0 / 3.0).pow((t % 1.5) / 1.5)
                    PlayMode.SWEEP_CYCLE -> f = if (t % 3.0 < 1.5) 100.0 * (3.0).pow((t % 3.0) / 1.5) else 300.0 * (1.0 / 3.0).pow(((t % 3.0) - 1.5) / 1.5)
                    PlayMode.PULSE -> if (t % 0.8 >= 0.5) ampMult = 0.0
                    PlayMode.AM_MODULATION -> ampMult = 1.0 + 0.5 * sin(10.0 * PI * t)
                    PlayMode.FM_MODULATION -> f += 10.0 * sin(4.0 * PI * t)
                    PlayMode.DAMPED_OSCILLATION -> ampMult = exp(-4.0 * (t % 1.0))
                    PlayMode.CHIRP -> f = 100.0 + 100.0 * (t % 2.0)
                    else -> {}
                }

                // Waveform Generation
                var waveAmp = 0.0
                if (mode == PlayMode.BEAT_FREQUENCY) {
                    waveAmp = (sin(2.0 * PI * 165.0 * t) + sin(2.0 * PI * 170.0 * t)) / 2.0
                    currentFrequency = 165f
                } else if (mode == PlayMode.MULTI_TONE) {
                    waveAmp = (sin(2.0 * PI * 150.0 * t) + sin(2.0 * PI * 165.0 * t) + sin(2.0 * PI * 180.0 * t)) / 3.0
                    currentFrequency = 165f
                } else {
                    angle = (angle + 2.0 * PI * f / rate) % (2.0 * PI)
                    val rad = angle + phaseShift
                    waveAmp = when (currentWave) { WaveType.SINE -> sin(rad); WaveType.COSINE -> cos(rad); WaveType.SIN_COS -> (sin(rad) + cos(rad)) / sqrt(2.0) }
                    currentFrequency = f.toFloat()
                }

                // Hann Window Envelope
                if (fadingOut) fade = (fade - fadeStep).coerceAtLeast(0f) else fade = (fade + fadeStep).coerceAtMost(1f)
                if (fade <= 0f && fadingOut) isPlaying = false
                val finalAmp = waveAmp * ampMult * volume * (0.5 * (1.0 - cos(PI * fade)))

                bufSq += finalAmp * finalAmp
                buf[i] = (finalAmp * Short.MAX_VALUE).toInt().toShort()
                samples++
            }

            track?.write(buf, 0, buf.size)

            // Telemetry & UI Sync
            if (abs(currentFrequency - lastFreq) >= 1f) { lastFreq = currentFrequency; onFrequencyChanged?.invoke(currentFrequency) }
            val rms = sqrt(bufSq / buf.size).toFloat()
            totalEnergy += bufSq.toFloat()
            onTelemetryUpdate?.invoke(TelemetryData(rms, if (rms > 0) 20f * log10(rms / 1e-5f) else 0f, totalEnergy))
        }
        track?.run { pause(); flush(); stop(); release() }
        resetState()
    }
}