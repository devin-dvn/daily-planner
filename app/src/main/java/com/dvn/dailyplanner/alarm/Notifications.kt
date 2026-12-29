package com.dvn.dailyplanner.alarm

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dvn.dailyplanner.MainActivity
import com.dvn.dailyplanner.R
import com.dvn.dailyplanner.domain.Schedule

object Notifications {
    const val ID_ALARM = 1
    private const val ID_BED = 2
    private const val CHANNEL_ALARM = "alarm"
    private const val CHANNEL_BED = "bed"
    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun createChannels(context: Context) {
        // 모닝콜 소리와 진동은 AlarmService가 직접 낸다.
        val alarm = NotificationChannelCompat.Builder(
            CHANNEL_ALARM, NotificationManagerCompat.IMPORTANCE_HIGH,
        ).setName("모닝콜").setSound(null, null).setVibrationEnabled(false).build()
        val bed = NotificationChannelCompat.Builder(
            CHANNEL_BED, NotificationManagerCompat.IMPORTANCE_HIGH,
        ).setName("취침 예고").build()
        NotificationManagerCompat.from(context).createNotificationChannelsCompat(listOf(alarm, bed))
    }

    fun alarm(context: Context, test: Boolean, attempt: Int): Notification {
        val open = PendingIntent.getActivity(
            context, 10, Intent(context, AlarmActivity::class.java), FLAGS,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(if (test) "챌린지 테스트 중" else "모닝콜 $attempt/${Schedule.MAX_ATTEMPTS}회차")
            .setContentText("눌러서 열기")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(open)
        if (test) {
            val end = PendingIntent.getService(
                context, 11, AlarmService.intent(context, AlarmService.ACTION_STOP), FLAGS,
            )
            builder.addAction(0, "테스트 종료", end)
        } else {
            builder.setFullScreenIntent(open, true)
        }
        return builder.build()
    }

    fun showBedNotice(context: Context, bedMinutes: Int) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        val open = PendingIntent.getActivity(
            context, 12, Intent(context, MainActivity::class.java), FLAGS,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_BED)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("취침 3시간 전입니다")
            .setContentText("오늘 취침 예정 시간은 ${Schedule.toTime(bedMinutes)}입니다.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            manager.notify(ID_BED, notification)
        } catch (_: SecurityException) {
            // 확인 직후 권한이 꺼진 경우
        }
    }
}
