package com.dvn.dailyplanner.data

import android.content.Context
import com.dvn.dailyplanner.domain.Quiz
import com.dvn.dailyplanner.domain.WakeSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Settings(
    val wakeEnabled: Boolean = false,
    val wakeMinutes: Int = 7 * 60,
    val bedEnabled: Boolean = false,
    val bedMinutes: Int = 23 * 60,
    val quizCount: Int = Quiz.DEFAULT_COUNT,
    val quizIntervalMs: Int = Quiz.DEFAULT_INTERVAL_MS,
    /** 챌린지 숫자를 소리로 읽을지 */
    val speakNumbers: Boolean = true,
    /** 챌린지 테스트에서 알람음, 진동, 읽는 소리를 낼지. 실제 모닝콜에는 영향이 없다. */
    val testSound: Boolean = true,
)

/** 설정과 진행 상태. 앱이 종료돼도 유지돼야 하므로 바로 디스크에 쓴다. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("store", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<Settings> = _settings

    private val _session = MutableStateFlow(readSession())
    val session: StateFlow<WakeSession?> = _session

    /** '지금 취침'을 누른 시각 */
    private val _bedPressedAt = MutableStateFlow(readLong("bedPressedAt"))
    val bedPressedAt: StateFlow<Long?> = _bedPressedAt

    fun saveSettings(value: Settings) {
        prefs.edit()
            .putBoolean("wakeEnabled", value.wakeEnabled)
            .putInt("wakeMinutes", value.wakeMinutes)
            .putBoolean("bedEnabled", value.bedEnabled)
            .putInt("bedMinutes", value.bedMinutes)
            .putInt("quizCount", value.quizCount)
            .putInt("quizIntervalMs", value.quizIntervalMs)
            .putBoolean("speakNumbers", value.speakNumbers)
            .putBoolean("testSound", value.testSound)
            .commit()
        _settings.value = value
    }

    fun saveSession(value: WakeSession?) {
        val edit = prefs.edit()
        if (value == null) {
            edit.remove("sessionBase").remove("sessionAttempt")
        } else {
            edit.putLong("sessionBase", value.baseMillis).putInt("sessionAttempt", value.attempt)
        }
        edit.commit()
        _session.value = value
    }

    fun saveBedPressedAt(value: Long?) {
        val edit = prefs.edit()
        if (value == null) edit.remove("bedPressedAt") else edit.putLong("bedPressedAt", value)
        edit.commit()
        _bedPressedAt.value = value
    }

    private fun readSettings(): Settings {
        val d = Settings()
        return Settings(
            wakeEnabled = prefs.getBoolean("wakeEnabled", d.wakeEnabled),
            wakeMinutes = prefs.getInt("wakeMinutes", d.wakeMinutes),
            bedEnabled = prefs.getBoolean("bedEnabled", d.bedEnabled),
            bedMinutes = prefs.getInt("bedMinutes", d.bedMinutes),
            quizCount = prefs.getInt("quizCount", d.quizCount),
            quizIntervalMs = prefs.getInt("quizIntervalMs", d.quizIntervalMs),
            speakNumbers = prefs.getBoolean("speakNumbers", d.speakNumbers),
            testSound = prefs.getBoolean("testSound", d.testSound),
        )
    }

    private fun readSession(): WakeSession? =
        readLong("sessionBase")?.let { WakeSession(it, prefs.getInt("sessionAttempt", 1)) }

    private fun readLong(key: String): Long? =
        if (prefs.contains(key)) prefs.getLong(key, 0L) else null
}
