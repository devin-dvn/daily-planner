package com.dvn.dailyplanner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dvn.dailyplanner.alarm.AlarmRuntime
import com.dvn.dailyplanner.alarm.NumberSpeaker
import com.dvn.dailyplanner.alarm.RingPhase
import com.dvn.dailyplanner.alarm.RingState
import com.dvn.dailyplanner.data.Settings
import com.dvn.dailyplanner.domain.Quiz
import com.dvn.dailyplanner.domain.Schedule
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val READY_MS = 1_500L
private const val WRONG_MS = 2_500L
private const val IDLE_MS = 60_000L
private const val MAX_DIGITS = 5
private val CLOCK = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun AlarmScreen(
    state: RingState,
    settings: Settings,
    onStop: () -> Unit,
    onChallenge: () -> Unit,
    onPass: () -> Unit,
    onAbandon: () -> Unit,
    onClose: () -> Unit,
) {
    // 뒤로 가기로 알람을 피하지 못하게 한다.
    BackHandler {
        when (state.phase) {
            RingPhase.RINGING -> if (state.test) onStop()
            RingPhase.CHALLENGE -> if (state.test) onStop() else onAbandon()
            RingPhase.PASSED -> onClose()
        }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.test) TestBar(onStop = if (state.phase == RingPhase.PASSED) onClose else onStop)
            when (state.phase) {
                RingPhase.RINGING -> Ringing(state, onStop, onChallenge)
                RingPhase.CHALLENGE -> Challenge(
                    settings = settings,
                    speak = settings.speakNumbers && (!state.test || settings.testSound),
                    onPass = onPass,
                    onAbandon = onAbandon,
                )
                RingPhase.PASSED -> Passed(state.test, onClose)
            }
        }
    }
}

@Composable
private fun TestBar(onStop: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("테스트 중 · 기록되지 않음", color = MaterialTheme.colorScheme.primary)
        TextButton(onClick = onStop) { Text("종료") }
    }
}

@Composable
private fun ColumnScope.Ringing(state: RingState, onStop: () -> Unit, onChallenge: () -> Unit) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(1_000L)
        }
    }
    val last = state.attempt >= Schedule.MAX_ATTEMPTS
    Center {
        Text(now.format(CLOCK), fontSize = 88.sp, fontWeight = FontWeight.Bold)
        Text(
            if (state.test) "모닝콜 테스트" else "모닝콜 ${state.attempt}/${Schedule.MAX_ATTEMPTS}회차",
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Button(onClick = onChallenge, modifier = Modifier.fillMaxWidth().height(72.dp)) {
        Text("일어남 챌린지", fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
    OutlinedButton(
        onClick = onStop,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(60.dp),
    ) { Text("스탑", fontSize = 18.sp) }
    Text(
        when {
            state.test -> "실제 모닝콜에서 스탑을 누르면 다음 회차에 다시 울립니다."
            last -> "마지막 알람입니다. 스탑을 누르면 기상 미확인으로 남습니다."
            else -> "스탑을 누르면 다음 회차에 다시 울립니다. (5분 간격)"
        },
        modifier = Modifier.padding(top = 12.dp),
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ColumnScope.Challenge(
    settings: Settings,
    speak: Boolean,
    onPass: () -> Unit,
    onAbandon: () -> Unit,
) {
    val context = LocalContext.current
    val speaker = remember(speak) { if (speak) NumberSpeaker(context) else null }
    DisposableEffect(speaker) { onDispose { speaker?.close() } }
    var voiceFailed by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(1) }
    val problem = remember(round) { Quiz.generate(settings.quizCount) }
    val count = problem.terms.size
    // -1: 준비, 0 이상 count 미만: 숫자 표시, count: 답 입력
    var step by remember(round) { mutableIntStateOf(-1) }
    var input by remember(round) { mutableStateOf("") }
    var wrong by remember(round) { mutableStateOf(false) }

    LaunchedEffect(round) {
        delay(READY_MS)
        val voice = speaker?.takeIf { it.awaitReady() }
        voiceFailed = speaker != null && voice == null
        for (i in 0 until count) {
            step = i
            // 표시 간격과 읽는 시간 중 긴 쪽을 기다려 말이 끊기지 않게 한다.
            coroutineScope {
                launch { delay(settings.quizIntervalMs.toLong()) }
                // 화면을 나가 알람이 다시 울리는 중이면 읽지 않는다.
                if (AlarmRuntime.state.value?.phase == RingPhase.CHALLENGE) {
                    voice?.speak(problem.speech(i), Quiz.speechRate(settings.quizIntervalMs))
                }
            }
        }
        step = count
    }

    Text("라운드 $round", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (voiceFailed) {
        Text(
            "이 기기에서 한국어 음성을 쓸 수 없어 화면으로만 보여줍니다.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    when {
        step < 0 -> Center {
            Text("준비", fontSize = 56.sp, fontWeight = FontWeight.Bold)
            Text("나오는 숫자를 차례로 계산하세요", fontSize = 18.sp)
        }

        step < count -> Center {
            Text(problem.label(step), fontSize = 96.sp, fontWeight = FontWeight.Bold)
            Text(
                "${step + 1} / $count",
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        wrong -> {
            LaunchedEffect(round) {
                delay(WRONG_MS)
                round++
            }
            Center {
                Text(
                    "틀렸습니다",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
                Text("정답은 ${problem.answer}입니다. 새 문제가 나옵니다.", fontSize = 18.sp)
            }
        }

        else -> {
            LaunchedEffect(input) {
                delay(IDLE_MS)
                onAbandon()
            }
            Center {
                Text("정답은?", fontSize = 20.sp)
                Text(input.ifEmpty { "–" }, fontSize = 72.sp, fontWeight = FontWeight.Bold)
            }
            Keypad(
                canSubmit = input.isNotEmpty(),
                onDigit = { if (input.length < MAX_DIGITS) input += it },
                onDelete = { input = input.dropLast(1) },
                onSubmit = { if (input.toIntOrNull() == problem.answer) onPass() else wrong = true },
            )
        }
    }
}

@Composable
private fun Keypad(
    canSubmit: Boolean,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onSubmit: () -> Unit,
) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { digit ->
                    OutlinedButton(
                        onClick = { onDigit(digit) },
                        modifier = Modifier.weight(1f).height(60.dp),
                    ) { Text(digit, fontSize = 24.sp) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f).height(60.dp)) {
                Text("지움", fontSize = 18.sp)
            }
            OutlinedButton(
                onClick = { onDigit("0") },
                modifier = Modifier.weight(1f).height(60.dp),
            ) { Text("0", fontSize = 24.sp) }
            Button(
                onClick = onSubmit,
                enabled = canSubmit,
                modifier = Modifier.weight(1f).height(60.dp),
            ) { Text("확인", fontSize = 18.sp) }
        }
    }
}

@Composable
private fun ColumnScope.Passed(test: Boolean, onClose: () -> Unit) {
    val time = remember { LocalTime.now().format(CLOCK) }
    Center {
        Text(if (test) "테스트 통과" else "좋은 아침입니다", fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Text(
            if (test) "기상 시간은 기록되지 않았습니다." else "$time 기상으로 기록했습니다.",
            fontSize = 18.sp,
        )
    }
    Button(onClick = onClose, modifier = Modifier.fillMaxWidth().height(60.dp)) {
        Text("닫기", fontSize = 18.sp)
    }
}

/** 남는 공간 가운데에 내용을 놓는다. */
@Composable
private fun ColumnScope.Center(content: @Composable ColumnScope.() -> Unit) {
    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}
