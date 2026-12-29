package com.dvn.dailyplanner.alarm

import com.dvn.dailyplanner.data.Settings
import com.dvn.dailyplanner.data.SleepDao
import com.dvn.dailyplanner.data.SleepRecord
import com.dvn.dailyplanner.data.Store
import com.dvn.dailyplanner.domain.Schedule
import com.dvn.dailyplanner.domain.WakeSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 실제 모닝콜의 진행과 기록. 테스트 모드는 이 클래스를 호출하지 않는다. */
class WakeFlow(
    private val store: Store,
    private val scheduler: AlarmScheduler,
    private val dao: SleepDao,
    private val scope: CoroutineScope,
) {
    /** 알람이 울린 순간. 앱이 죽어도 이어지도록 다음 회차를 먼저 예약한다. */
    fun onAlarmFired(baseMillis: Long, attempt: Int) {
        store.saveSession(WakeSession(baseMillis, attempt))
        if (attempt < Schedule.MAX_ATTEMPTS) scheduler.scheduleAttempt(baseMillis, attempt + 1)
        else scheduler.scheduleNextWake(store.settings.value)
    }

    /** 챌린지 통과 = 기상 */
    fun onPassed(wakeMillis: Long) {
        val session = store.session.value ?: return
        val bedAt = Schedule.matchedBedtime(store.bedPressedAt.value, wakeMillis)
        closeSession()
        scope.launch {
            dao.save(SleepRecord(dateOf(session.baseMillis), bedAt, wakeMillis))
        }
    }

    /** 마지막 회차까지 통과하지 못함 = 기상 미확인 */
    fun onExhausted() {
        val session = store.session.value ?: return
        val bedAt = Schedule.matchedBedtime(store.bedPressedAt.value, session.baseMillis)
        closeSession()
        scope.launch {
            val date = dateOf(session.baseMillis)
            if (dao.find(date)?.wakeAt == null) dao.save(SleepRecord(date, bedAt, null))
        }
    }

    fun updateSettings(settings: Settings) {
        store.saveSettings(settings)
        if (store.session.value == null) scheduler.scheduleNextWake(settings)
        scheduler.scheduleBedNotice(settings)
    }

    /** 재부팅, 업데이트, 시각 변경 뒤와 앱 실행 때 예약을 다시 맞춘다. */
    fun restore() {
        scheduler.scheduleBedNotice(store.settings.value)
        val session = store.session.value
        if (session == null) {
            scheduler.scheduleNextWake(store.settings.value)
            return
        }
        // 지금 울리거나 푸는 중이면 서비스가 마무리한다.
        if (AlarmRuntime.state.value?.test == false) return
        val next = Schedule.nextAttempt(session, System.currentTimeMillis())
        if (next != null) scheduler.scheduleAttempt(session.baseMillis, next) else onExhausted()
    }

    fun saveManual(date: LocalDate, bedAt: Long?, wakeAt: Long) {
        scope.launch { dao.save(SleepRecord(date.toString(), bedAt, wakeAt)) }
    }

    private fun closeSession() {
        store.saveSession(null)
        store.saveBedPressedAt(null)
        scheduler.scheduleNextWake(store.settings.value)
    }

    private fun dateOf(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
}
