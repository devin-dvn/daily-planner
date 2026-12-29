package com.dvn.dailyplanner.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** 식사 한 번. [memo]에 먹은 음식과 양을 자유롭게 적는다. */
@Entity(tableName = "meal")
data class Meal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eatenAt: Long,
    val memo: String,
)

@Dao
interface MealDao {
    @Query("SELECT * FROM meal WHERE eatenAt >= :from ORDER BY eatenAt DESC")
    fun since(from: Long): Flow<List<Meal>>

    @Upsert
    suspend fun save(meal: Meal)

    @Delete
    suspend fun delete(meal: Meal)
}
