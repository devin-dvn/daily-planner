package com.dvn.dailyplanner.domain

import java.time.DayOfWeek
import java.time.LocalDate

/** 일정이 어느 날에 해당하는지 계산한다. 반복 요일은 월요일이 1인 비트 묶음이고 0이면 한 번뿐이다. */
object PlanRule {
    const val ONCE = 0
    const val EVERY_DAY = 0b1111111
    private val NAMES = listOf("월", "화", "수", "목", "금", "토", "일")

    fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun occurs(date: LocalDate, start: LocalDate, end: LocalDate?, repeatDays: Int): Boolean =
        if (repeatDays == ONCE) {
            date == start
        } else {
            !date.isBefore(start) && (end == null || !date.isAfter(end)) &&
                repeatDays and bit(date.dayOfWeek) != 0
        }

    fun label(repeatDays: Int): String = when (repeatDays) {
        ONCE -> "한 번"
        EVERY_DAY -> "매일"
        else -> DayOfWeek.entries.filter { repeatDays and bit(it) != 0 }
            .joinToString("·") { dayName(it) }
    }

    fun dayName(day: DayOfWeek): String = NAMES[day.value - 1]
}
