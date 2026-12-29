package com.dvn.dailyplanner

import com.dvn.dailyplanner.domain.Quiz
import com.dvn.dailyplanner.domain.QuizProblem
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizTest {
    @Test
    fun `모든 난이도에서 3자리 수만 나오고 도중에 음수가 되지 않는다`() {
        val random = Random(1)
        var plus = 0
        var minus = 0
        for (count in Quiz.COUNT_RANGE) repeat(5_000) {
            val problem = Quiz.generate(count, random)
            assertEquals(count, problem.terms.size)
            assertTrue(problem.terms.all { abs(it) in 100..999 })
            var total = 0
            problem.terms.forEach { total += it; assertTrue(total >= 0) }
            assertEquals(total, problem.answer)
            assertTrue("$total".length <= 5)
            plus += problem.terms.drop(1).count { it > 0 }
            minus += problem.terms.count { it < 0 }
        }
        assertTrue(minus > plus / 3)
    }

    @Test
    fun `첫 숫자는 부호 없이, 나머지는 부호를 붙여 보여준다`() {
        val problem = QuizProblem(listOf(352, 127, -208))
        assertEquals(listOf("352", "+127", "−208"), List(3, problem::label))
        assertEquals(271, problem.answer)
        assertEquals(
            listOf("삼백오십이", "더하기 백이십칠", "빼기 이백팔"),
            List(3, problem::speech),
        )
    }

    @Test
    fun `숫자를 한글로 바르게 읽는다`() {
        assertEquals("백", Quiz.korean(100))
        assertEquals("백십일", Quiz.korean(111))
        assertEquals("육백십", Quiz.korean(610))
        assertEquals("구백구십구", Quiz.korean(999))
        assertEquals(900, (100..999).map(Quiz::korean).toSet().size)
    }
}
