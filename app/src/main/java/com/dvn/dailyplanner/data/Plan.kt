package com.dvn.dailyplanner.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.dvn.dailyplanner.domain.Exercises
import com.dvn.dailyplanner.domain.PlanRule
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

object Sector {
    const val EXERCISE = "EXERCISE"
    const val PROJECT = "PROJECT"

    fun label(sector: String): String = if (sector == EXERCISE) "운동" else "프로젝트"
}

/** 일정 하나. 반복 일정은 한 줄로 저장하고 날짜별 상태는 [PlanDay]에 둔다. 날짜는 yyyy-MM-dd */
@Entity(tableName = "plan")
data class Plan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sector: String,
    /** 운동은 유산소·근력, 프로젝트는 개인 공부·업무 등 */
    val category: String,
    val title: String,
    val startDate: String,
    /** 반복 일정의 마지막 날. null이면 계속 */
    val endDate: String? = null,
    val repeatDays: Int = PlanRule.ONCE,
    val timeMinutes: Int? = null,
    val targetMinutes: Int? = null,
    val targetReps: Int? = null,
    val targetSets: Int? = null,
    val memo: String = "",
) {
    val repeating: Boolean get() = repeatDays != PlanRule.ONCE

    fun occursOn(date: LocalDate): Boolean =
        PlanRule.occurs(date, LocalDate.parse(startDate), endDate?.let(LocalDate::parse), repeatDays)

    fun targetLabel(): String? = when {
        category == Exercises.STRENGTH && targetReps != null && targetSets != null ->
            "${targetReps}회 × ${targetSets}세트"
        targetMinutes != null -> "${targetMinutes}분"
        else -> null
    }
}

/** 어느 날의 일정 상태. [done]이 false면 그날만 삭제한 것이다. */
@Entity(tableName = "plan_day", primaryKeys = ["planId", "date"])
data class PlanDay(val planId: Long, val date: String, val done: Boolean)

/** 사용자가 직접 추가한 운동 */
@Entity(tableName = "exercise")
data class CustomExercise(@PrimaryKey val name: String, val category: String)

@Dao
interface PlanDao {
    @Query(
        "SELECT * FROM `plan` WHERE startDate <= :date AND " +
            "((repeatDays = 0 AND startDate = :date) OR " +
            "(repeatDays != 0 AND (endDate IS NULL OR endDate >= :date)))",
    )
    fun candidates(date: String): Flow<List<Plan>>

    @Query("SELECT * FROM plan_day WHERE date = :date")
    fun days(date: String): Flow<List<PlanDay>>

    /** [today] 이후에 남아 있는 일정 */
    @Query(
        "SELECT * FROM `plan` WHERE sector = :sector AND " +
            "((repeatDays = 0 AND startDate >= :today) OR " +
            "(repeatDays != 0 AND (endDate IS NULL OR endDate >= :today))) " +
            "ORDER BY repeatDays = 0, startDate, timeMinutes IS NULL, timeMinutes, id",
    )
    fun active(sector: String, today: String): Flow<List<Plan>>

    @Query("SELECT * FROM `plan` WHERE id = :id")
    suspend fun find(id: Long): Plan?

    @Insert
    suspend fun insert(plan: Plan): Long

    @Update
    suspend fun update(plan: Plan)

    @Query("DELETE FROM `plan` WHERE id = :id")
    suspend fun delete(id: Long)

    @Upsert
    suspend fun saveDay(day: PlanDay)

    @Query("DELETE FROM plan_day WHERE planId = :id AND date = :date")
    suspend fun clearDay(id: Long, date: String)

    @Query("DELETE FROM plan_day WHERE planId = :id")
    suspend fun clearDays(id: Long)

    @Query("DELETE FROM plan_day WHERE planId = :id AND date >= :from")
    suspend fun clearDaysFrom(id: Long, from: String)

    @Query("UPDATE plan_day SET planId = :to WHERE planId = :id AND date >= :from")
    suspend fun moveDays(id: Long, to: Long, from: String)

    @Query("UPDATE plan_day SET date = :date WHERE planId = :id")
    suspend fun moveDate(id: Long, date: String)

    @Query("SELECT * FROM exercise ORDER BY name")
    fun customExercises(): Flow<List<CustomExercise>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addExercise(exercise: CustomExercise)

    @Delete
    suspend fun deleteExercise(exercise: CustomExercise)
}
