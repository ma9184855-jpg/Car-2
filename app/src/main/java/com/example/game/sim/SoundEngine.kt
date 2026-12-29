package com.example.game.sim

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural engine, turbo nitro, tire screech, near-miss Doppler, and crash synthesizer.
 * Zero external audio assets needed — runs completely offline with clean AudioFocus handling.
 */
class SoundEngine(context: Context) {
    private val sampleRate = 22050
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var audioTrack: AudioTrack? = null
    @Volatile private var running = false
    private var workerThread: Thread? = null

    @Volatile private var speedNorm = 0f
    @Volatile private var rpmNorm = 0.2f
    @Volatile private var nitroOn = false
    @Volatile private var screeching = false
    @Volatile private var muted = true

    @Volatile private var crashTrigger = 0f
    @Volatile private var whooshTrigger = 0f
    @Volatile private var beepFreq = 0f
    @Volatile private var beepTrigger = 0f
    @Volatile private var fanfareTimer = 0f
    @Volatile var volume: Float = 0.85f

    fun start() {
        if (running) return
        requestFocus()
        running = true
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = AudioTrack.Builder()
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
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        track.play()

        workerThread = Thread({
            val chunk = ShortArray(512)
            var phase = 0.0
            var turboPhase = 0.0
            var lpNoise = 0f
            val rng = Random(911)
            while (running) {
                if (muted) {
                    chunk.fill(0)
                    track.write(chunk, 0, chunk.size)
                    try { Thread.sleep(24) } catch (_: InterruptedException) { break }
                    continue
                }
                val baseFreq = 58.0 + rpmNorm * 145.0 + speedNorm * 45.0
                val turboFreq = 680.0 + rpmNorm * 520.0
                val localNitro = nitroOn
                val localScreech = screeching
                var crash = crashTrigger
                var whoosh = whooshTrigger

                for (i in chunk.indices) {
                    phase += (2.0 * PI * baseFreq) / sampleRate
                    turboPhase += (2.0 * PI * turboFreq) / sampleRate
                    if (phase > 2.0 * PI) phase -= 2.0 * PI
                    if (turboPhase > 2.0 * PI) turboPhase -= 2.0 * PI

                    // Rich multi-harmonic sports engine rumble
                    var s = (sin(phase) * 0.42 + sin(phase * 2.0) * 0.24 + sin(phase * 3.0) * 0.14).toFloat()
                    s *= (0.18f + rpmNorm * 0.18f)

                    // Nitro turbine whine & air rush
                    if (localNitro) {
                        val n = (rng.nextFloat() * 2f - 1f)
                        lpNoise += (n - lpNoise) * 0.18f
                        s += (sin(turboPhase) * 0.08).toFloat() + lpNoise * 0.14f
                    }

                    // Tire screech bandpass noise
                    if (localScreech) {
                        val n = (rng.nextFloat() * 2f - 1f)
                        s += n * 0.09f * sin(turboPhase * 2.3).toFloat()
                    }

                    // Metallic crash impact decay
                    if (crash > 0.005f) {
                        val n = (rng.nextFloat() * 2f - 1f)
                        s += n * crash * 0.65f + sin(phase * 0.5).toFloat() * crash * 0.4f
                        crash *= 0.9990f
                    }

                    // High-speed near-miss Doppler whoosh
                    if (whoosh > 0.005f) {
                        val n = (rng.nextFloat() * 2f - 1f)
                        lpNoise += (n - lpNoise) * 0.24f
                        s += lpNoise * whoosh * 0.48f
                        whoosh *= 0.9993f
                    }

                    // Countdown / race start beep
                    if (beepTrigger > 0.01f) {
                        val bPhase = (phase * (beepFreq / baseFreq.coerceAtLeast(20.0)))
                        s += (sin(bPhase) * beepTrigger * 0.36).toFloat()
                        beepTrigger *= 0.9985f
                    }

                    // Victory fanfare chord burst
                    if (fanfareTimer > 0.01f) {
                        val chord = sin(phase * 2.0) * 0.14 + sin(phase * 2.5) * 0.12 + sin(phase * 3.0) * 0.10
                        s += (chord * fanfareTimer.coerceAtMost(1f)).toFloat()
                        fanfareTimer -= 1f / sampleRate
                    }

                    chunk[i] = (s.coerceIn(-0.92f, 0.92f) * volume * 28000f).toInt().toShort()
                }
                crashTrigger = crash
                whooshTrigger = whoosh
                track.write(chunk, 0, chunk.size)
            }
        }, "InfiniteDriveAudio").apply {
            isDaemon = true
            start()
        }
    }

    fun update(speedNorm: Float, rpmNorm: Float, nitroOn: Boolean, screeching: Boolean, muted: Boolean) {
        this.speedNorm = speedNorm
        this.rpmNorm = rpmNorm
        this.nitroOn = nitroOn
        this.screeching = screeching
        this.muted = muted
    }

    fun playCrash() {
        crashTrigger = 1.0f
    }

    fun playNearMiss() {
        whooshTrigger = 0.95f
    }

    fun playCountdownBeep(high: Boolean) {
        beepFreq = if (high) 880f else 440f
        beepTrigger = 1.0f
    }

    fun playFinishFanfare() {
        fanfareTimer = 1.25f
    }

    fun stop() {
        running = false
        workerThread?.interrupt()
        workerThread = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {}
        audioTrack = null
        abandonFocus()
    }

    private fun requestFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        }
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            focusRequest = null
        }
    }
}
