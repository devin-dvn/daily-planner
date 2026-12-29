package com.dvn.dailyplanner.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.dvn.dailyplanner.app

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.app
        when (intent.action) {
            ACTION_WAKE -> {
                // 서비스가 소리를 내기 전에 기기가 다시 잠드는 것을 막는다.
                val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dailyplanner:wake")
                    .acquire(10_000L)
                val attempt = intent.getIntExtra(EXTRA_ATTEMPT, 1)
                app.wakeFlow.onAlarmFired(
                    intent.getLongExtra(EXTRA_BASE, System.currentTimeMillis()), attempt,
                )
                ContextCompat.startForegroundService(
                    context, AlarmService.ringIntent(context, test = false, attempt = attempt),
                )
            }
            ACTION_BED -> {
                val settings = app.store.settings.value
                if (settings.bedEnabled) Notifications.showBedNotice(context, settings.bedMinutes)
                app.scheduler.scheduleBedNotice(settings)
            }
        }
    }

    companion object {
        const val ACTION_WAKE = "com.dvn.dailyplanner.WAKE"
        const val ACTION_BED = "com.dvn.dailyplanner.BED"
        const val EXTRA_BASE = "base"
        const val EXTRA_ATTEMPT = "attempt"
    }
}

/** 재부팅·업데이트·시각 변경으로 사라지거나 어긋난 예약을 복구한다. */
class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.app.wakeFlow.restore()
    }
}
