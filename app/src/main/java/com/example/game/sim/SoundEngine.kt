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
 * Low-latency procedural racing audio synthesizer:
 * - Multi-harmonic sports engine note with RPM scaling & gear-shift exhaust blip/pop
 * - Turbo nitro whine & compressed air rush
 * - Tire screeching during drifts/hard braking
 * - Metallic crash impact & near-miss Doppler whoosh
 * - Speed-sensitive wind / ambient environment bed
 * - Separate procedural electronic racing music pulse with independent music volume/mute
 * Runs 100% offline with zero external audio assets and proper AudioFocus handling.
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
    @Volatile private var musicMuted = false

    @Volatile private var crashTrigger = 0f
    @Volatile private var whooshTrigger = 0f
    @Volatile private var shiftTrigger = 0f
    @Volatile private var shiftPitchMult = 1.0f
    @Volatile private var beepFreq = 0f
    @Volatile private var beepTrigger = 0f
    @Volatile private var fanfareTimer = 0f

    @Volatile var volume: Float = 0.85f
    @Volatile var musicVolume: Float = 0.45f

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
            var windNoise = 0f
            var musicPhase = 0.0
            var beatTime = 0.0
            val bassNotes = doubleArrayOf(55.0, 55.0, 65.41, 73.42, 55.0, 82.41, 73.42, 61.74)
            val rng = Random(911)
            val invSr = 1.0 / sampleRate

            while (running) {
                val sfxOn = !muted && volume > 0.01f
                val musOn = !musicMuted && musicVolume > 0.01f && !muted
                if (!sfxOn && !musOn) {
                    chunk.fill(0)
                    track.write(chunk, 0, chunk.size)
                    try { Thread.sleep(24) } catch (_: InterruptedException) { break }
                    continue
                }

                val localSpeed = speedNorm
                val localRpm = rpmNorm
                val baseFreq = 56.0 + localRpm * 158.0 + localSpeed * 48.0
                val turboFreq = 690.0 + localRpm * 540.0
                val localNitro = nitroOn
                val localScreech = screeching
                var crash = crashTrigger
                var whoosh = whooshTrigger
                var shift = shiftTrigger
                val localShiftPitch = shiftPitchMult
                val sfxGain = if (sfxOn) volume else 0f
                val musGain = if (musOn) musicVolume else 0f

                for (i in chunk.indices) {
                    phase += (2.0 * PI * baseFreq) * invSr
                    turboPhase += (2.0 * PI * turboFreq) * invSr
                    if (phase > 2.0 * PI) phase -= 2.0 * PI
                    if (turboPhase > 2.0 * PI) turboPhase -= 2.0 * PI

                    var sfxSample = 0f
                    if (sfxOn) {
                        // Multi-harmonic exotic V10/V12 engine growl (fundamental + 2nd + 3rd + subtle 5th rasp)
                        var eng = (
                            sin(phase) * 0.40 +
                                sin(phase * 2.0) * 0.24 +
                                sin(phase * 3.0) * 0.14 +
                                sin(phase * 5.0) * 0.05 * localRpm
                            ).toFloat()
                        eng *= (0.16f + localRpm * 0.20f)
                        sfxSample += eng

                        // Subtle ambient speed-scaled wind / asphalt tire roar
                        val wn = rng.nextFloat() * 2f - 1f
                        windNoise += (wn - windNoise) * (0.06f + localSpeed * 0.10f)
                        sfxSample += windNoise * (0.025f + localSpeed * 0.085f)

                        // Gear shift exhaust pop / pneumatic blip
                        if (shift > 0.005f) {
                            val n = rng.nextFloat() * 2f - 1f
                            val pop = sin(phase * 1.5 * localShiftPitch).toFloat() * 0.34f + n * 0.28f
                            sfxSample += pop * shift * 0.45f
                            shift *= 0.9968f
                        }

                        // Nitro turbine whine & air rush
                        if (localNitro) {
                            val n = rng.nextFloat() * 2f - 1f
                            windNoise += (n - windNoise) * 0.18f
                            sfxSample += (sin(turboPhase) * 0.09).toFloat() + windNoise * 0.14f
                        }

                        // Tire screech bandpass squeal
                        if (localScreech) {
                            val n = rng.nextFloat() * 2f - 1f
                            sfxSample += n * 0.10f * sin(turboPhase * 2.25).toFloat()
                        }

                        // Metallic crash impact decay
                        if (crash > 0.005f) {
                            val n = rng.nextFloat() * 2f - 1f
                            sfxSample += n * crash * 0.68f + sin(phase * 0.5).toFloat() * crash * 0.42f
                            crash *= 0.9988f
                        }

                        // High-speed near-miss Doppler whoosh
                        if (whoosh > 0.005f) {
                            val n = rng.nextFloat() * 2f - 1f
                            windNoise += (n - windNoise) * 0.24f
                            sfxSample += windNoise * whoosh * 0.46f
                            whoosh *= 0.9992f
                        }

                        // Countdown / race start beep
                        if (beepTrigger > 0.01f) {
                            val bPhase = phase * (beepFreq / baseFreq.coerceAtLeast(20.0))
                            sfxSample += (sin(bPhase) * beepTrigger * 0.36).toFloat()
                            beepTrigger *= 0.9985f
                        }

                        // Victory fanfare chord burst
                        if (fanfareTimer > 0.01f) {
                            val chord = sin(phase * 2.0) * 0.14 + sin(phase * 2.5) * 0.12 + sin(phase * 3.0) * 0.10
                            sfxSample += (chord * fanfareTimer.coerceAtMost(1f)).toFloat()
                            fanfareTimer -= invSr.toFloat()
                        }
                    }

                    // Separate procedural racing synth music pulse (126 BPM)
                    var musSample = 0f
                    if (musOn) {
                        beatTime += invSr
                        val stepDur = 60.0 / (126.0 + localSpeed * 10.0) / 2.0 // 8th-note pulse
                        val stepIdx = (beatTime / stepDur).toInt()
                        val stepFrac = (beatTime % stepDur) / stepDur
                        val bassFreq = bassNotes[stepIdx % bassNotes.size]
                        musicPhase += (2.0 * PI * bassFreq) * invSr
                        if (musicPhase > 2.0 * PI) musicPhase -= 2.0 * PI

                        val env = ((1.0 - stepFrac).coerceIn(0.0, 1.0)).toFloat()
                        val kickEnv = if (stepIdx % 2 == 0) (1.0 - (stepFrac * 4.5).coerceAtMost(1.0)).toFloat() else 0f
                        val bass = (sin(musicPhase) * 0.52 + sin(musicPhase * 2.0) * 0.18).toFloat() * (0.28f + 0.52f * env * env)
                        val kick = sin(musicPhase * 0.95 * (0.5 + 1.2 * kickEnv)).toFloat() * kickEnv * 0.34f
                        val pad = (sin(musicPhase * 4.0) * 0.07 + sin(musicPhase * 6.0) * 0.05).toFloat()
                        musSample = (bass + kick + pad) * 0.34f
                    }

                    val mixed = (sfxSample * sfxGain + musSample * musGain).coerceIn(-0.94f, 0.94f)
                    chunk[i] = (mixed * 27000f).toInt().toShort()
                }
                crashTrigger = crash
                whooshTrigger = whoosh
                shiftTrigger = shift
                track.write(chunk, 0, chunk.size)
            }
        }, "InfiniteDriveAudio").apply {
            isDaemon = true
            start()
        }
    }

    fun update(
        speedNorm: Float,
        rpmNorm: Float,
        nitroOn: Boolean,
        screeching: Boolean,
        muted: Boolean,
        musicMuted: Boolean = this.musicMuted
    ) {
        this.speedNorm = speedNorm
        this.rpmNorm = rpmNorm
        this.nitroOn = nitroOn
        this.screeching = screeching
        this.muted = muted
        this.musicMuted = musicMuted
    }

    fun playCrash() {
        crashTrigger = 1.0f
    }

    fun playGearShift(upshift: Boolean) {
        shiftPitchMult = if (upshift) 1.28f else 0.78f
        shiftTrigger = 0.85f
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
