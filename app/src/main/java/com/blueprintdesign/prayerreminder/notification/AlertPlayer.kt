package com.blueprintdesign.prayerreminder.notification

import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.blueprintdesign.prayerreminder.common.rawRes
import com.blueprintdesign.prayerreminder.domain.model.RingTone
import com.blueprintdesign.prayerreminder.domain.model.VibrationPattern
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Plays one short bundled tone on the alarm stream and/or one vibration waveform. Used by the
 * reminder service and by the preview buttons. Never loops, so an alert can't ring for long.
 */
@Singleton
class AlertPlayer @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var player: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var doneCallback: (() -> Unit)? = null
    private val finishRunnable = Runnable { finish() }

    /**
     * @param onDone called once on the main thread when both sound and vibration have ended
     * (or immediately if there is nothing to play).
     */
    fun play(tone: RingTone?, pattern: VibrationPattern?, onDone: () -> Unit = {}) {
        stop()
        doneCallback = onDone
        var durationMs = 0L
        if (pattern != null) {
            vibrate(pattern)
            durationMs = pattern.totalDurationMs
        }
        if (tone != null) {
            durationMs = maxOf(durationMs, playTone(tone))
        }
        handler.postDelayed(finishRunnable, durationMs + END_MARGIN_MS)
    }

    fun stop() {
        handler.removeCallbacks(finishRunnable)
        releasePlayer()
        vibrator()?.cancel()
        doneCallback = null
    }

    private fun finish() {
        val callback = doneCallback
        stop()
        callback?.invoke()
    }

    /** @return the tone's duration in ms, or 0 if it couldn't be played. */
    private fun playTone(tone: RingTone): Long {
        val sessionId = audioManager.generateAudioSessionId()
        val mp = MediaPlayer.create(context, tone.rawRes, NotificationChannels.alarmAudioAttributes(), sessionId)
            ?: return 0L
        mp.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
        mp.setOnCompletionListener { releasePlayer() }
        player = mp
        requestFocus()
        mp.start()
        return mp.duration.toLong().coerceAtLeast(0L)
    }

    private fun requestFocus() {
        // Music and podcasts duck briefly instead of stopping.
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(NotificationChannels.alarmAudioAttributes())
            .build()
        focusRequest = request
        audioManager.requestAudioFocus(request)
    }

    private fun releasePlayer() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    private fun vibrate(pattern: VibrationPattern) {
        val vibrator = vibrator() ?: return
        if (!vibrator.hasVibrator()) return
        val amplitudes = if (vibrator.hasAmplitudeControl()) {
            pattern.amplitudes
        } else {
            IntArray(pattern.amplitudes.size) { if (pattern.amplitudes[it] > 0) 255 else 0 }
        }
        val effect = VibrationEffect.createWaveform(pattern.timings, amplitudes, -1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION") // The AudioAttributes overload is the only option before API 33.
            vibrator.vibrate(effect, NotificationChannels.alarmAudioAttributes())
        }
    }

    private fun vibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }

    private companion object {
        const val END_MARGIN_MS = 300L
    }
}
