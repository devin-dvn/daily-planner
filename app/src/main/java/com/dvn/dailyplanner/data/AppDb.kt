package com.dvn.dailyplanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SleepRecord::class, Meal::class, Plan::class, PlanDay::class, CustomExercise::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDb : RoomDatabase() {
    abstract fun sleep(): SleepDao
    abstract fun meal(): MealDao
    abstract fun plan(): PlanDao

    companion object {
        const val NAME = "daily.db"

        fun open(context: Context): AppDb =
            Room.databaseBuilder(context, AppDb::class.java, NAME)
                .addMigrations(ADD_MEAL, ADD_PLAN)
                .build()

        private val ADD_MEAL = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `meal` (`id` INTEGER PRIMARY KEY AUTOINCREMENT " +
                        "NOT NULL, `eatenAt` INTEGER NOT NULL, `memo` TEXT NOT NULL)",
                )
            }
        }

        private val ADD_PLAN = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `plan` (`id` INTEGER PRIMARY KEY AUTOINCREMENT " +
                        "NOT NULL, `sector` TEXT NOT NULL, `category` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT, " +
                        "`repeatDays` INTEGER NOT NULL, `timeMinutes` INTEGER, " +
                        "`targetMinutes` INTEGER, `targetReps` INTEGER, `targetSets` INTEGER, " +
                        "`memo` TEXT NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `plan_day` (`planId` INTEGER NOT NULL, " +
                        "`date` TEXT NOT NULL, `done` INTEGER NOT NULL, PRIMARY KEY(`planId`, `date`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `exercise` (`name` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, PRIMARY KEY(`name`))",
                )
            }
        }
    }
}
