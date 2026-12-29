package com.dvn.dailyplanner.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import com.dvn.dailyplanner.app
import com.dvn.dailyplanner.domain.Schedule

/** 알람음을 내고 [AlarmRuntime.state]를 바꾸는 유일한 곳 */
class AlarmService : Service() {
    private lateinit var sound: AlarmSound
    private val handler = Handler(Looper.getMainLooper())
    private var lastStartId = 0
    private val timeout = Runnable { stopRinging() }

    override fun onCreate() {
        super.onCreate()
        sound = AlarmSound(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        when (intent?.action) {
            ACTION_RING -> onRing(
                intent.getBooleanExtra(EXTRA_TEST, false),
                intent.getIntExtra(EXTRA_ATTEMPT, 1),
            )
            ACTION_CHALLENGE -> onChallenge()
            ACTION_RESUME -> onResumeRinging()
            ACTION_PASS -> onPass()
            else -> stopRinging()
        }
        return START_NOT_STICKY
    }

    private fun onRing(test: Boolean, attempt: Int) {
        val current = AlarmRuntime.state.value
        val realActive = current != null && !current.test && current.phase != RingPhase.PASSED
        if (test && realActive) {
            goForeground(current!!)
            return
        }
        if (!test && realActive && current?.phase == RingPhase.CHALLENGE) {
            // 문제를 푸는 중에 다음 회차가 되면 방해하지 않고 회차만 올린다.
            val next = current.copy(attempt = attempt)
            goForeground(next)
            AlarmRuntime.state.value = next
            return
        }
        ring(RingState(test, attempt, RingPhase.RINGING))
    }

    private fun ring(state: RingState) {
        goForeground(state)
        AlarmRuntime.state.value = state
        // 소리를 끄는 설정은 테스트에만 적용한다. 실제 모닝콜은 항상 울린다.
        if (state.test && !app.store.settings.value.testSound) sound.stop() else sound.start()
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, RING_TIMEOUT_MS)
    }

    /** 울리는 중에, 또는 스탑 뒤 조용한 5분 사이에 앱에서 챌린지를 시작한다. */
    private fun onChallenge() {
        val current = AlarmRuntime.state.value?.takeIf { it.phase != RingPhase.PASSED }
        val session = app.store.session.value
        val next = when {
            current != null -> current.copy(phase = RingPhase.CHALLENGE)
            session != null -> RingState(false, session.attempt, RingPhase.CHALLENGE)
            else -> null
        }
        if (next == null) {
            stopRinging()
            return
        }
        goForeground(next)
        handler.removeCallbacks(timeout)
        sound.stop()
        AlarmRuntime.state.value = next
    }

    private fun onResumeRinging() {
        val current = AlarmRuntime.state.value
        if (current?.phase == RingPhase.CHALLENGE) ring(current.copy(phase = RingPhase.RINGING))
    }

    private fun onPass() {
        val current = AlarmRuntime.state.value
        if (current?.phase != RingPhase.CHALLENGE) return
        if (!current.test) app.wakeFlow.onPassed(System.currentTimeMillis())
        AlarmRuntime.state.value = current.copy(phase = RingPhase.PASSED)
        shutDown()
    }

    /** 스탑 버튼 또는 시간 초과. 실제 모닝콜은 다음 회차가 이미 예약돼 있다. */
    private fun stopRinging() {
        val current = AlarmRuntime.state.value
        if (current != null && !current.test && current.phase != RingPhase.PASSED &&
            current.attempt >= Schedule.MAX_ATTEMPTS
        ) {
            app.wakeFlow.onExhausted()
        }
        AlarmRuntime.state.value = null
        shutDown()
    }

    private fun goForeground(state: RingState) {
        ServiceCompat.startForeground(
            this, Notifications.ID_ALARM,
            Notifications.alarm(this, state.test, state.attempt),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
    }

    private fun shutDown() {
        handler.removeCallbacks(timeout)
        sound.stop()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        // 막 도착한 다음 회차 요청까지 함께 끝내지 않도록 번호를 지정한다.
        stopSelf(lastStartId)
    }

    override fun onDestroy() {
        handler.removeCallbacks(timeout)
        sound.stop()
        super.onDestroy()
    }

    companion object {
        const val ACTION_RING = "ring"
        const val ACTION_CHALLENGE = "challenge"
        const val ACTION_RESUME = "resume"
        const val ACTION_PASS = "pass"
        const val ACTION_STOP = "stop"
        private const val EXTRA_TEST = "test"
        private const val EXTRA_ATTEMPT = "attempt"

        /** 간격(5분)보다 길게 잡아 다음 회차가 먼저 이어받게 한다. */
        private const val RING_TIMEOUT_MS = Schedule.ATTEMPT_GAP_MS + 30_000L

        fun intent(context: Context, action: String): Intent =
            Intent(context, AlarmService::class.java).setAction(action)

        fun ringIntent(context: Context, test: Boolean, attempt: Int): Intent =
            intent(context, ACTION_RING).putExtra(EXTRA_TEST, test).putExtra(EXTRA_ATTEMPT, attempt)
    }
}
