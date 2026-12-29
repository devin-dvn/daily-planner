package com.dvn.dailyplanner.data

import androidx.room.withTransaction
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** 하루 화면에 보이는 일정 한 줄 */
data class DayPlan(val plan: Plan, val done: Boolean)

/** 반복 일정을 고치거나 지워도 지난 기록(수행률)이 달라지지 않게 한다. */
class PlanRepo(private val db: AppDb) {
    private val dao = db.plan()

    fun on(date: LocalDate): Flow<List<DayPlan>> =
        combine(dao.candidates(date.toString()), dao.days(date.toString())) { plans, days ->
            val status = days.associate { it.planId to it.done }
            plans.filter { it.occursOn(date) && status[it.id] != false }
                .map { DayPlan(it, status[it.id] == true) }
                .sortedWith(compareBy({ it.plan.timeMinutes ?: Int.MAX_VALUE }, { it.plan.id }))
        }

    fun active(sector: String, today: LocalDate): Flow<List<Plan>> =
        dao.active(sector, today.toString())

    suspend fun setDone(planId: Long, date: LocalDate, done: Boolean) {
        if (done) dao.saveDay(PlanDay(planId, date.toString(), true))
        else dao.clearDay(planId, date.toString())
    }

    /**
     * 새 일정을 넣거나 기존 일정을 고친다. 이미 시작한 반복 일정은 [from]부터만 바꾸고
     * 그 전날까지는 원래 내용으로 남긴다.
     */
    suspend fun save(plan: Plan, from: LocalDate) = db.withTransaction {
        val old = if (plan.id == 0L) null else dao.find(plan.id)
        when {
            old == null -> dao.insert(plan.copy(id = 0))

            old.repeating && from.toString() > old.startDate -> {
                dao.update(old.copy(endDate = from.minusDays(1).toString()))
                val next = dao.insert(plan.copy(id = 0, startDate = from.toString()))
                dao.moveDays(old.id, next, from.toString())
            }

            else -> {
                dao.update(plan)
                // 한 번짜리 일정의 날짜를 옮기면 완료 표시도 따라간다.
                if (!old.repeating && plan.startDate != old.startDate) {
                    dao.moveDate(plan.id, plan.startDate)
                }
            }
        }
        Unit
    }

    /** 반복 일정에서 [date] 하루만 지운다. */
    suspend fun skip(plan: Plan, date: LocalDate) =
        dao.saveDay(PlanDay(plan.id, date.toString(), false))

    /** 한 번짜리는 통째로, 반복 일정은 [from]부터 지운다. */
    suspend fun delete(plan: Plan, from: LocalDate) = db.withTransaction {
        if (plan.repeating && from.toString() > plan.startDate) {
            dao.update(plan.copy(endDate = from.minusDays(1).toString()))
            dao.clearDaysFrom(plan.id, from.toString())
        } else {
            dao.delete(plan.id)
            dao.clearDays(plan.id)
        }
    }
}
