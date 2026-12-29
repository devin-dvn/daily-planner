package com.dvn.dailyplanner

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.dvn.dailyplanner.alarm.AlarmActivity
import com.dvn.dailyplanner.alarm.AlarmRuntime
import com.dvn.dailyplanner.alarm.AlarmService
import com.dvn.dailyplanner.alarm.RingPhase
import com.dvn.dailyplanner.ui.DailyTheme
import com.dvn.dailyplanner.ui.MainScreen
import com.dvn.dailyplanner.ui.Warning
import java.time.LocalDate
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var warnings by mutableStateOf<List<Warning>>(emptyList())
    private var today by mutableStateOf(LocalDate.now())
    private val askNotification =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            warnings = findWarnings()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        app.wakeFlow.restore()
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= 33) {
            askNotification.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // 앱을 보는 중에 알람이 울리면(테스트 포함) 알람 화면을 바로 연다.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                AlarmRuntime.state.collect {
                    if (it != null && it.phase != RingPhase.PASSED) {
                        startActivity(Intent(this@MainActivity, AlarmActivity::class.java))
                    }
                }
            }
        }
        setContent {
            DailyTheme {
                MainScreen(
                    app = app,
                    today = today,
                    warnings = warnings,
                    onTest = {
                        startService(AlarmService.ringIntent(this, test = true, attempt = 1))
                    },
                    onChallengeNow = {
                        startService(AlarmService.intent(this, AlarmService.ACTION_CHALLENGE))
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        today = LocalDate.now()
        warnings = findWarnings()
    }

    /** 모닝콜을 놓치게 만드는 기기 설정을 찾는다. */
    private fun findWarnings(): List<Warning> = buildList {
        if (!NotificationManagerCompat.from(this@MainActivity).areNotificationsEnabled()) {
            add(
                Warning("알림이 꺼져 있어 모닝콜 화면과 취침 예고가 뜨지 않습니다.") {
                    open(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
                    )
                },
            )
        }
        if (Build.VERSION.SDK_INT >= 34) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!manager.canUseFullScreenIntent()) {
                add(
                    Warning("전체 화면 알림이 꺼져 있어 잠금 화면에 모닝콜이 크게 뜨지 않습니다.") {
                        open(
                            Intent(
                                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:$packageName"),
                            ),
                        )
                    },
                )
            }
        }
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audio.getStreamVolume(AudioManager.STREAM_ALARM) == 0) {
            add(
                Warning("알람 음량이 0이라 모닝콜 소리가 나지 않습니다.") {
                    open(Intent(Settings.ACTION_SOUND_SETTINGS))
                },
            )
        }
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}
