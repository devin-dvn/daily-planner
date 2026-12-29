package com.dvn.dailyplanner.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.dvn.dailyplanner.MainActivity
import com.dvn.dailyplanner.data.Settings
import com.dvn.dailyplanner.domain.Schedule
import java.time.ZonedDateTime

class AlarmScheduler(private val context: Context) {
    private val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** 다음 정규 모닝콜(1회차)을 예약한다. 꺼져 있으면 예약을 지운다. */
    fun scheduleNextWake(settings: Settings) {
        if (!settings.wakeEnabled) {
            manager.cancel(wakeIntent(0L, 1))
            return
        }
        val at = Schedule.nextOccurrence(ZonedDateTime.now(), settings.wakeMinutes)
        scheduleAttempt(at.toInstant().toEpochMilli(), 1)
    }

    /** 모닝콜 예약은 항상 하나뿐이다. 새로 예약하면 이전 예약을 대체한다. */
    fun scheduleAttempt(baseMillis: Long, attempt: Int) {
        val show = PendingIntent.getActivity(
            context, REQUEST_SHOW, Intent(context, MainActivity::class.java), FLAGS,
        )
        manager.setAlarmClock(
            AlarmManager.AlarmClockInfo(Schedule.attemptAt(baseMillis, attempt), show),
            wakeIntent(baseMillis, attempt),
        )
    }

    fun scheduleBedNotice(settings: Settings) {
        val intent = PendingIntent.getBroadcast(
            context, REQUEST_BED,
            Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.ACTION_BED), FLAGS,
        )
        if (!settings.bedEnabled) {
            manager.cancel(intent)
            return
        }
        val at = Schedule.nextOccurrence(
            ZonedDateTime.now(), Schedule.bedNoticeMinutes(settings.bedMinutes),
        )
        manager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), intent,
        )
    }

    private fun wakeIntent(baseMillis: Long, attempt: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQUEST_WAKE,
            Intent(context, AlarmReceiver::class.java)
                .setAction(AlarmReceiver.ACTION_WAKE)
                .putExtra(AlarmReceiver.EXTRA_BASE, baseMillis)
                .putExtra(AlarmReceiver.EXTRA_ATTEMPT, attempt),
            FLAGS,
        )

    private companion object {
        const val REQUEST_WAKE = 1
        const val REQUEST_BED = 2
        const val REQUEST_SHOW = 3
        const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
