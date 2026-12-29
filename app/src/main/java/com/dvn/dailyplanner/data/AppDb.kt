package com.dvn.dailyplanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [SleepRecord::class, Meal::class], version = 2, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun sleep(): SleepDao
    abstract fun meal(): MealDao

    companion object {
        const val NAME = "daily.db"

        fun open(context: Context): AppDb =
            Room.databaseBuilder(context, AppDb::class.java, NAME)
                .addMigrations(ADD_MEAL)
                .build()

        private val ADD_MEAL = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `meal` (`id` INTEGER PRIMARY KEY AUTOINCREMENT " +
                        "NOT NULL, `eatenAt` INTEGER NOT NULL, `memo` TEXT NOT NULL)",
                )
            }
        }
    }
}
