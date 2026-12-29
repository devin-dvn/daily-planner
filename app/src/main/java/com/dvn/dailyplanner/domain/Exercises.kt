package com.dvn.dailyplanner.domain

/** 유산소는 시간(분), 근력은 횟수×세트로 목표를 잡는다. */
object Exercises {
    const val CARDIO = "유산소"
    const val STRENGTH = "근력"

    val cardio = listOf("걷기", "달리기", "자전거", "수영", "줄넘기", "계단 오르기", "등산")
    val strength = listOf(
        "윗몸일으키기", "팔굽혀펴기", "스쿼트", "런지", "턱걸이", "버피", "덤벨 컬", "벤치프레스", "데드리프트",
    )
}

object Projects {
    val categories = listOf("개인 공부", "업무", "기타")
}
