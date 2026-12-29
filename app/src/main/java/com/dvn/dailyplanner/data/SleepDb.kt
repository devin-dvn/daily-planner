package com.dvn.dailyplanner.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** 하루치 수면 기록. [wakeAt]이 null이면 '기상 미확인'이다. */
@Entity(tableName = "sleep")
data class SleepRecord(
    /** 기상한 날짜 (yyyy-MM-dd) */
    @PrimaryKey val date: String,
    val bedAt: Long?,
    val wakeAt: Long?,
)

@Dao
interface SleepDao {
    @Query("SELECT * FROM sleep ORDER BY date DESC LIMIT 7")
    fun recent(): Flow<List<SleepRecord>>

    @Query("SELECT * FROM sleep WHERE date = :date")
    suspend fun find(date: String): SleepRecord?

    @Upsert
    suspend fun save(record: SleepRecord)
}

@Database(entities = [SleepRecord::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun sleep(): SleepDao
}
