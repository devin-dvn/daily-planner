package com.dvn.dailyplanner.domain

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** 진행 중인 모닝콜. [attempt]는 마지막으로 울린 회차(1부터). */
data class WakeSession(val baseMillis: Long, val attempt: Int)

object Schedule {
    const val MAX_ATTEMPTS = 6
    const val ATTEMPT_GAP_MS = 5 * 60_000L
    const val BED_NOTICE_MINUTES = 180
    private const val DAY_MINUTES = 24 * 60
    private const val MAX_SLEEP_MS = 16 * 60 * 60_000L

    fun toTime(minutes: Int): LocalTime = LocalTime.of(minutes / 60, minutes % 60)

    /** [now] 이후 처음으로 [minutes](자정부터의 분)가 되는 시각 */
    fun nextOccurrence(now: ZonedDateTime, minutes: Int): ZonedDateTime {
        val time = toTime(minutes)
        val today = now.toLocalDate().atTime(time).atZone(now.zone)
        return if (today.isAfter(now)) today
        else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
    }

    /** 취침 3시간 전 시각(자정부터의 분). 자정을 넘는 취침 시간도 처리한다. */
    fun bedNoticeMinutes(bedMinutes: Int): Int =
        Math.floorMod(bedMinutes - BED_NOTICE_MINUTES, DAY_MINUTES)

    fun attemptAt(baseMillis: Long, attempt: Int): Long =
        baseMillis + (attempt - 1) * ATTEMPT_GAP_MS

    /** 재부팅 등으로 예약이 사라졌을 때 이어서 울릴 회차. 모두 지났으면 null */
    fun nextAttempt(session: WakeSession, nowMillis: Long): Int? =
        (session.attempt + 1..MAX_ATTEMPTS).firstOrNull {
            attemptAt(session.baseMillis, it) > nowMillis
        }

    /** 취침 버튼을 누른 시각이 이번 기상과 짝이 맞으면 돌려준다. */
    fun matchedBedtime(bedMillis: Long?, wakeMillis: Long): Long? =
        bedMillis?.takeIf { wakeMillis - it in 1..MAX_SLEEP_MS }

    /** 직접 입력한 취침 시각을 [wakeMillis] 직전의 해당 시각으로 바꾼다. */
    fun bedBefore(wakeMillis: Long, bedMinutes: Int, zone: ZoneId): Long {
        val wake = Instant.ofEpochMilli(wakeMillis).atZone(zone)
        val sameDay = wake.toLocalDate().atTime(toTime(bedMinutes)).atZone(zone)
        val bed = if (sameDay.isBefore(wake)) sameDay
        else wake.toLocalDate().minusDays(1).atTime(toTime(bedMinutes)).atZone(zone)
        return bed.toInstant().toEpochMilli()
    }
}
