package com.dvn.dailyplanner

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dvn.dailyplanner.data.AppDb
import com.dvn.dailyplanner.data.Plan
import com.dvn.dailyplanner.data.PlanRepo
import com.dvn.dailyplanner.data.Sector
import com.dvn.dailyplanner.domain.PlanRule
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PlanRepoTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(), AppDb::class.java,
    ).build()
    private val repo = PlanRepo(db)
    private val d1 = LocalDate.of(2026, 12, 29)

    @After
    fun close() = db.close()

    private fun plan(repeat: Int, title: String = "공부") = Plan(
        sector = Sector.PROJECT, category = "개인 공부", title = title,
        startDate = d1.toString(), repeatDays = repeat,
    )

    /** "제목" 또는 완료했으면 "제목✓" */
    private suspend fun titles(date: LocalDate) =
        repo.on(date).first().map { it.plan.title + if (it.done) "✓" else "" }

    @Test
    fun `반복 일정을 중간에 고쳐도 지난 내용과 완료 기록은 남는다`() = runBlocking {
        repo.save(plan(PlanRule.EVERY_DAY), d1)
        val saved = repo.on(d1).first().single().plan
        repo.setDone(saved.id, d1, true)
        repo.setDone(saved.id, d1.plusDays(2), true)

        repo.save(saved.copy(title = "영어"), d1.plusDays(2))
        assertEquals(listOf("공부✓"), titles(d1))
        assertEquals(listOf("공부"), titles(d1.plusDays(1)))
        assertEquals(listOf("영어✓"), titles(d1.plusDays(2)))
        assertEquals(listOf("영어"), titles(d1.plusDays(30)))
    }

    @Test
    fun `하루만 삭제와 이후 모두 삭제`() = runBlocking {
        repo.save(plan(PlanRule.EVERY_DAY), d1)
        val saved = repo.on(d1).first().single().plan
        repo.setDone(saved.id, d1, true)

        repo.skip(saved, d1.plusDays(1))
        assertEquals(emptyList<String>(), titles(d1.plusDays(1)))
        assertEquals(listOf("공부"), titles(d1.plusDays(2)))

        repo.delete(saved, d1.plusDays(3))
        assertEquals(listOf("공부✓"), titles(d1))
        assertEquals(listOf("공부"), titles(d1.plusDays(2)))
        assertEquals(emptyList<String>(), titles(d1.plusDays(3)))

        repo.delete(saved, d1)
        assertEquals(emptyList<String>(), titles(d1))
    }

    @Test
    fun `한 번짜리 일정은 날짜를 옮기면 완료 표시도 따라간다`() = runBlocking {
        repo.save(plan(PlanRule.ONCE), d1)
        val saved = repo.on(d1).first().single().plan
        repo.setDone(saved.id, d1, true)
        repo.save(saved.copy(startDate = d1.plusDays(1).toString()), d1)
        assertEquals(emptyList<String>(), titles(d1))
        assertEquals(listOf("공부✓"), titles(d1.plusDays(1)))

        repo.setDone(saved.id, d1.plusDays(1), false)
        assertEquals(listOf("공부"), titles(d1.plusDays(1)))
    }

    @Test
    fun `탭에는 앞으로 남은 일정만 보인다`() = runBlocking {
        repo.save(plan(PlanRule.ONCE, "지난 일"), d1)
        repo.save(plan(PlanRule.EVERY_DAY, "매일"), d1)
        repo.save(plan(PlanRule.ONCE, "예정").copy(startDate = d1.plusDays(5).toString()), d1)
        val active = repo.active(Sector.PROJECT, d1.plusDays(1)).first().map { it.title }
        assertEquals(listOf("매일", "예정"), active)
    }
}
