package com.dvn.dailyplanner.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator

/** 기본 알람음과 진동을 반복한다. */
class AlarmSound(private val context: Context) {
    private var player: MediaPlayer? = null
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

    fun start() {
        stop()
        player = open(RingtoneManager.TYPE_ALARM) ?: open(RingtoneManager.TYPE_RINGTONE)
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 500), 0))
    }

    fun stop() {
        player?.release()
        player = null
        vibrator.cancel()
    }

    private fun open(type: Int): MediaPlayer? {
        val uri = RingtoneManager.getActualDefaultRingtoneUri(context, type)
            ?: RingtoneManager.getDefaultUri(type)
            ?: return null
        val mp = MediaPlayer()
        return try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            mp.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setDataSource(context, uri)
            mp.isLooping = true
            mp.prepare()
            mp.start()
            mp
        } catch (_: Exception) {
            mp.release()
            null
        }
    }
}
