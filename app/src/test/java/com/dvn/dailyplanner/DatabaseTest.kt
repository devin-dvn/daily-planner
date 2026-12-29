package com.dvn.dailyplanner

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.dvn.dailyplanner.data.AppDb
import com.dvn.dailyplanner.data.Meal
import com.dvn.dailyplanner.data.SleepRecord
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class DatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `이전 버전에서 업데이트해도 수면 기록이 남고 식사를 기록할 수 있다`() = runBlocking {
        val file = context.getDatabasePath(AppDb.NAME)
        file.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use {
            it.execSQL(
                "CREATE TABLE `sleep` (`date` TEXT NOT NULL, `bedAt` INTEGER, " +
                    "`wakeAt` INTEGER, PRIMARY KEY(`date`))",
            )
            it.execSQL("INSERT INTO sleep VALUES ('2026-12-29', 1000, 2000)")
            it.version = 1
        }

        val db = AppDb.open(context)
        assertEquals(SleepRecord("2026-12-29", 1000, 2000), db.sleep().find("2026-12-29"))

        db.meal().save(Meal(eatenAt = 100, memo = "어제"))
        db.meal().save(Meal(eatenAt = 500, memo = "밥 한 공기"))
        val saved = db.meal().since(200).first().single()
        assertEquals("밥 한 공기", saved.memo)

        db.meal().save(saved.copy(memo = "밥 반 공기"))
        assertEquals("밥 반 공기", db.meal().since(200).first().single().memo)

        db.meal().delete(saved)
        assertEquals(listOf("어제"), db.meal().since(0).first().map { it.memo })
        db.close()
    }
}
