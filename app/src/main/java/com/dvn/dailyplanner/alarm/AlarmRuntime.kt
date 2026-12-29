package com.dvn.dailyplanner.alarm

import kotlinx.coroutines.flow.MutableStateFlow

enum class RingPhase { RINGING, CHALLENGE, PASSED }

data class RingState(val test: Boolean, val attempt: Int, val phase: RingPhase)

/** 지금 울리는 알람. 서비스가 바꾸고 화면이 따라간다. null이면 울리는 알람이 없다. */
object AlarmRuntime {
    val state = MutableStateFlow<RingState?>(null)
}
