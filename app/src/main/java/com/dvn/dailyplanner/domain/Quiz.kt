package com.dvn.dailyplanner.domain

import kotlin.random.Random

/** 부호가 붙은 숫자들. 전부 더한 값이 정답이다. */
data class QuizProblem(val terms: List<Int>) {
    val answer: Int get() = terms.sum()

    fun label(index: Int): String {
        val n = terms[index]
        return when {
            index == 0 -> "$n"
            n < 0 -> "−${-n}"
            else -> "+$n"
        }
    }
}

object Quiz {
    const val DEFAULT_COUNT = 10
    val COUNT_RANGE = 3..15

    const val DEFAULT_INTERVAL_MS = 2000
    const val INTERVAL_STEP_MS = 500
    val INTERVAL_RANGE_MS = 1000..5000

    /** 3자리 자연수 [count]개. 계산 도중에도 음수가 되지 않는다. */
    fun generate(count: Int, random: Random = Random.Default): QuizProblem {
        require(count >= 1)
        val terms = mutableListOf(random.nextInt(100, 1000))
        var total = terms.first()
        repeat(count - 1) {
            val term = if (total >= 100 && random.nextBoolean()) {
                -random.nextInt(100, minOf(999, total) + 1)
            } else {
                random.nextInt(100, 1000)
            }
            terms += term
            total += term
        }
        return QuizProblem(terms)
    }
}
