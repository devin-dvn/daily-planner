package com.dvn.dailyplanner

import com.dvn.dailyplanner.domain.PlanRule
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanRuleTest {
    private val tuesday = LocalDate.of(2026, 12, 29)
    private val tueThu = PlanRule.bit(DayOfWeek.TUESDAY) or PlanRule.bit(DayOfWeek.THURSDAY)

    @Test
    fun `한 번짜리는 그날만, 반복은 시작일과 종료일 사이의 고른 요일만 해당한다`() {
        assertTrue(PlanRule.occurs(tuesday, tuesday, null, PlanRule.ONCE))
        assertFalse(PlanRule.occurs(tuesday.plusDays(7), tuesday, null, PlanRule.ONCE))
        assertTrue(PlanRule.occurs(tuesday.plusDays(2), tuesday, null, tueThu))
        assertFalse(PlanRule.occurs(tuesday.plusDays(1), tuesday, null, tueThu))
        assertFalse(PlanRule.occurs(tuesday.minusDays(7), tuesday, null, tueThu))
        assertFalse(PlanRule.occurs(tuesday.plusDays(7), tuesday, tuesday.plusDays(6), tueThu))
    }

    @Test
    fun `반복 요일 이름`() {
        assertEquals("한 번", PlanRule.label(PlanRule.ONCE))
        assertEquals("매일", PlanRule.label(PlanRule.EVERY_DAY))
        assertEquals("화·목", PlanRule.label(tueThu))
    }
}
