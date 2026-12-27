package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.LauncherSettings
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class SystemSfxCue(val label: String) {
    DRAWER_OPEN("Drawer Open"),
    APP_LAUNCH("App Launch"),
    NOTIFICATION_PULSE("Alert Pulse")
}

object SystemSoundEngine {

    private val executor = Executors.newSingleThreadExecutor()
    private val lastPlayedMs = AtomicLong(0L)
    private const val SAMPLE_RATE = 44100

    @Volatile
    private var activeSettings: LauncherSettings = LauncherSettings()

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun updateSettings(settings: LauncherSettings) {
        activeSettings = settings
    }

    fun playCue(cue: SystemSfxCue, bypassCooldown: Boolean = false) {
        val ctx = appContext ?: return
        val settings = activeSettings
        if (settings.sfxMuted || settings.sfxVolume <= 0.01f) return

        val now = System.currentTimeMillis()
        if (!bypassCooldown && (now - lastPlayedMs.get()) < settings.sfxCooldownMs) {
            return
        }
        lastPlayedMs.set(now)

        if (settings.hapticsEnabled) {
            triggerHaptic(ctx, cue)
        }

        executor.execute {
            val playedCustom = playCustomOrBundledAudio(ctx, settings)
            if (!playedCustom) {
                playSynthesizedSystemSfx(cue, settings.sfxVolume)
            }
        }
    }

    private fun playCustomOrBundledAudio(context: Context, settings: LauncherSettings): Boolean {
        // 1. User-picked SAF custom audio URI (zero storage permission)
        val uriString = settings.customAudioUri
        if (!uriString.isNullOrBlank()) {
            val ok = runCatching {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(context, Uri.parse(uriString))
                    setVolume(settings.sfxVolume, settings.sfxVolume)
                    setOnCompletionListener { it.release() }
                    setOnErrorListener { player, _, _ ->
                        player.release()
                        true
                    }
                    prepare()
                    start()
                }
                mp.isPlaying
            }.getOrDefault(false)
            if (ok) return true
        }

        // 2. Bundled assets/audio/system_notify.mp3 override if shipped inside assets/
        return runCatching {
            val afd = context.assets.openFd("audio/system_notify.mp3")
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(settings.sfxVolume, settings.sfxVolume)
                setOnCompletionListener { it.release() }
                setOnErrorListener { player, _, _ ->
                    player.release()
                    true
                }
                prepare()
                start()
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Synthesizes a deep sub-bass boom + atmospheric shimmer hold + electric zap transient
     * in real time via PCM 16-bit AudioTrack — zero missing asset failures!
     */
    private fun playSynthesizedSystemSfx(cue: SystemSfxCue, volume: Float) {
        val durationSec = when (cue) {
            SystemSfxCue.DRAWER_OPEN -> 0.58
            SystemSfxCue.APP_LAUNCH -> 0.48
            SystemSfxCue.NOTIFICATION_PULSE -> 0.85
        }
        val numSamples = (SAMPLE_RATE * durationSec).toInt()
        val pcm = ShortArray(numSamples)
        val rng = Random(cue.ordinal * 997 + 42)

        val baseStartHz = when (cue) {
            SystemSfxCue.DRAWER_OPEN -> 78.0
            SystemSfxCue.APP_LAUNCH -> 92.0
            SystemSfxCue.NOTIFICATION_PULSE -> 68.0
        }
        val baseEndHz = when (cue) {
            SystemSfxCue.DRAWER_OPEN -> 32.0
            SystemSfxCue.APP_LAUNCH -> 36.0
            SystemSfxCue.NOTIFICATION_PULSE -> 28.0
        }

        var subPhase = 0.0
        var padPhase1 = 0.0
        var padPhase2 = 0.0
        var chimePhase = 0.0

        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val normT = t / durationSec

            // Deep sub-bass pitch drop boom
            val subFreq = baseEndHz + (baseStartHz - baseEndHz) * exp(-t * 9.5)
            subPhase += 2.0 * PI * subFreq / SAMPLE_RATE
            val subEnv = (1.0 - exp(-t * 140.0)) * exp(-t * 4.2)
            val sub = tanh(sin(subPhase) * 1.45) * subEnv * 0.72

            // Atmospheric dark fifth hold (subtle eerie violet sustain)
            val padFreq1 = if (cue == SystemSfxCue.NOTIFICATION_PULSE) 110.0 else 130.8
            val padFreq2 = padFreq1 * 1.498 // slight detuned fifth
            padPhase1 += 2.0 * PI * padFreq1 / SAMPLE_RATE
            padPhase2 += 2.0 * PI * padFreq2 / SAMPLE_RATE
            val padEnv = sin(normT * PI).coerceAtLeast(0.0) * (1.0 - exp(-t * 18.0))
            val pad = (sin(padPhase1) * 0.5 + sin(padPhase2) * 0.5) * padEnv * 0.16

            // Crisp holographic System ping/chime harmonic
            val chimeFreq = when (cue) {
                SystemSfxCue.DRAWER_OPEN -> 587.33 + 120.0 * normT
                SystemSfxCue.APP_LAUNCH -> 783.99 + 180.0 * normT
                SystemSfxCue.NOTIFICATION_PULSE -> 659.25 + if (t > 0.14) 220.0 else 0.0
            }
            chimePhase += 2.0 * PI * chimeFreq / SAMPLE_RATE
            val chimeEnv = exp(-t * (if (cue == SystemSfxCue.NOTIFICATION_PULSE) 3.8 else 7.5)) *
                (1.0 - exp(-t * 90.0))
            val chime = sin(chimePhase) * chimeEnv * 0.22

            // Electric zap crackle transient
            val zapEnv = if (t < 0.095) exp(-t * 48.0) else if (cue == SystemSfxCue.NOTIFICATION_PULSE && t in 0.15..0.24) exp(-(t - 0.15) * 42.0) else 0.0
            val zapNoise = (rng.nextDouble() * 2.0 - 1.0) * sin(2.0 * PI * 2400.0 * t)
            val zap = zapNoise * zapEnv * 0.28

            val mixed = ((sub + pad + chime + zap) * volume.toDouble()).coerceIn(-0.98, 0.98)
            pcm[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }

        val byteBufferSize = pcm.size * 2
        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteBufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.setNotificationMarkerPosition(pcm.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    runCatching { t?.release() }
                }

                override fun onPeriodicNotification(t: AudioTrack?) = Unit
            })
            track.play()
        }
    }

    private fun triggerHaptic(context: Context, cue: SystemSfxCue) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                val ms = when (cue) {
                    SystemSfxCue.DRAWER_OPEN -> 18L
                    SystemSfxCue.APP_LAUNCH -> 26L
                    SystemSfxCue.NOTIFICATION_PULSE -> 38L
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(ms)
                }
            }
        }
    }
}
