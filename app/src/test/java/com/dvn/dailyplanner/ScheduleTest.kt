package com.dvn.dailyplanner

import com.dvn.dailyplanner.domain.Schedule
import com.dvn.dailyplanner.domain.WakeSession
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduleTest {
    private val zone = ZoneId.of("Asia/Seoul")
    private fun at(text: String): ZonedDateTime = LocalDateTime.parse(text).atZone(zone)
    private fun ms(text: String) = at(text).toInstant().toEpochMilli()

    @Test
    fun `아직 안 지난 시각은 오늘, 지났거나 같으면 내일`() {
        assertEquals(at("2026-12-29T07:00"), Schedule.nextOccurrence(at("2026-12-29T06:59"), 420))
        assertEquals(at("2026-12-30T07:00"), Schedule.nextOccurrence(at("2026-12-29T07:00"), 420))
        assertEquals(at("2027-01-01T07:00"), Schedule.nextOccurrence(at("2026-12-31T23:00"), 420))
    }

    @Test
    fun `취침 알림은 3시간 전이고 자정을 넘겨도 맞다`() {
        assertEquals(20 * 60, Schedule.bedNoticeMinutes(23 * 60))
        assertEquals(21 * 60 + 30, Schedule.bedNoticeMinutes(30))
    }

    @Test
    fun `여섯 번째 알람은 첫 알람 25분 뒤`() {
        val base = ms("2026-12-29T07:00")
        assertEquals(base, Schedule.attemptAt(base, 1))
        assertEquals(ms("2026-12-29T07:25"), Schedule.attemptAt(base, 6))
    }

    @Test
    fun `재부팅하면 아직 안 지난 회차부터 이어진다`() {
        val session = WakeSession(ms("2026-12-29T07:00"), 1)
        assertEquals(2, Schedule.nextAttempt(session, ms("2026-12-29T07:01")))
        assertEquals(4, Schedule.nextAttempt(session, ms("2026-12-29T07:12")))
        assertNull(Schedule.nextAttempt(session, ms("2026-12-29T07:25")))
        assertNull(Schedule.nextAttempt(session.copy(attempt = 6), ms("2026-12-29T07:01")))
    }

    @Test
    fun `오래된 취침 기록은 쓰지 않는다`() {
        val wake = ms("2026-12-29T07:10")
        assertEquals(ms("2026-12-28T23:10"), Schedule.matchedBedtime(ms("2026-12-28T23:10"), wake))
        assertNull(Schedule.matchedBedtime(ms("2026-12-27T23:10"), wake))
        assertNull(Schedule.matchedBedtime(ms("2026-12-29T08:00"), wake))
        assertNull(Schedule.matchedBedtime(null, wake))
    }

    @Test
    fun `직접 입력한 취침 시각은 기상 직전 날짜로 잡힌다`() {
        val wake = ms("2026-12-29T07:00")
        assertEquals(ms("2026-12-28T23:00"), Schedule.bedBefore(wake, 23 * 60, zone))
        assertEquals(ms("2026-12-29T01:00"), Schedule.bedBefore(wake, 60, zone))
    }
}
