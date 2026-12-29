package com.dvn.dailyplanner.alarm

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.dvn.dailyplanner.app
import com.dvn.dailyplanner.ui.AlarmScreen
import com.dvn.dailyplanner.ui.DailyTheme

/** 잠금 화면 위에 뜨는 모닝콜·챌린지 화면 */
class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT < 27) {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        setContent {
            val state by AlarmRuntime.state.collectAsState()
            val settings by app.store.settings.collectAsState()
            LaunchedEffect(state == null) { if (state == null) finish() }
            DailyTheme(dark = true) {
                state?.let { ring ->
                    AlarmScreen(
                        state = ring,
                        settings = settings,
                        onStop = { send(AlarmService.ACTION_STOP) },
                        onChallenge = { send(AlarmService.ACTION_CHALLENGE) },
                        onPass = { send(AlarmService.ACTION_PASS) },
                        onAbandon = { send(AlarmService.ACTION_RESUME) },
                        onClose = { AlarmRuntime.state.value = null },
                    )
                }
            }
        }
    }

    /** 문제를 풀다가 나가거나 화면을 끄면 다시 울린다. */
    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        when (AlarmRuntime.state.value?.phase) {
            RingPhase.CHALLENGE -> send(AlarmService.ACTION_RESUME)
            RingPhase.PASSED -> AlarmRuntime.state.value = null
            else -> Unit
        }
    }

    private fun send(action: String) {
        startService(AlarmService.intent(this, action))
    }
}
