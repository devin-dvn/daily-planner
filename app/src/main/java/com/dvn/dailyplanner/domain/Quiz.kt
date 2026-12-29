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

    /** 소리로 읽을 문장 */
    fun speech(index: Int): String {
        val n = terms[index]
        return when {
            index == 0 -> Quiz.korean(n)
            n < 0 -> "빼기 ${Quiz.korean(-n)}"
            else -> "더하기 ${Quiz.korean(n)}"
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

    /** 1~999를 한글로 적는다. 음성 엔진마다 숫자를 다르게 읽는 것을 막는다. */
    fun korean(n: Int): String {
        require(n in 1..999)
        val digits = " 일이삼사오육칠팔구"
        fun part(digit: Int, unit: String) = when (digit) {
            0 -> ""
            1 -> unit
            else -> "${digits[digit]}$unit"
        }
        val ones = n % 10
        return part(n / 100, "백") + part(n / 10 % 10, "십") + if (ones == 0) "" else "${digits[ones]}"
    }

    /** 표시 간격이 짧을수록 빨리 읽는다. */
    fun speechRate(intervalMs: Int): Float = when {
        intervalMs < 1500 -> 1.8f
        intervalMs < 2000 -> 1.5f
        intervalMs < 2500 -> 1.25f
        else -> 1f
    }
}
