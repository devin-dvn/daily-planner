package com.dvn.dailyplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dvn.dailyplanner.DailyApp
import com.dvn.dailyplanner.data.Plan
import com.dvn.dailyplanner.domain.Schedule
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun TodayScreen(
    app: DailyApp,
    today: LocalDate,
    warnings: List<Warning>,
    onChallengeNow: () -> Unit,
    onAddExercise: () -> Unit,
    modifier: Modifier,
) {
    val settings by app.store.settings.collectAsState()
    val session by app.store.session.collectAsState()

    Screen("오늘", modifier) {
        items(warnings) { warning ->
            Section("확인 필요") {
                Text(warning.message, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = warning.fix) { Text("설정 열기") }
            }
        }
        session?.let { active ->
            item {
                Section("모닝콜 진행 중 (${active.attempt}/${Schedule.MAX_ATTEMPTS}회차)") {
                    Hint("챌린지를 통과할 때까지 모닝콜과 챌린지 설정을 바꿀 수 없습니다.")
                    Button(onClick = onChallengeNow, modifier = Modifier.fillMaxWidth()) {
                        Text("지금 일어남 챌린지")
                    }
                }
            }
        }
        item { DayPlans(app, today, onAddExercise) }
        item { MealSection(app, today) }
        item {
            Section("수면") {
                val wake = Schedule.toTime(settings.wakeMinutes).format(TIME)
                val bed = Schedule.toTime(settings.bedMinutes).format(TIME)
                Hint(if (settings.wakeEnabled) "모닝콜 $wake" else "모닝콜 꺼짐")
                Hint("취침 예정 $bed")
                BedButton(app)
            }
        }
    }
}

/** 날짜를 넘겨 가며 그날의 운동·프로젝트 일정을 보고 완료를 체크한다. */
@Composable
private fun DayPlans(app: DailyApp, today: LocalDate, onAddExercise: () -> Unit) {
    var date by remember(today) { mutableStateOf(today) }
    val flow = remember(date) { app.plans.on(date) }
    val plans by flow.collectAsState(initial = emptyList())
    var editing by remember { mutableStateOf<Plan?>(null) }

    Section("주요 일정") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { date = date.minusDays(1) }) { Text("이전") }
            TextButton(onClick = { date = today }, modifier = Modifier.weight(1f)) {
                Text(if (date == today) "오늘 ${date.format(DAY)}" else date.format(DAY))
            }
            TextButton(onClick = { date = date.plusDays(1) }) { Text("다음") }
        }
        if (plans.isEmpty()) {
            Hint("등록한 일정이 없습니다.")
        } else {
            Hint("완료 ${plans.count { it.done }} / ${plans.size}")
        }
        plans.forEach { item ->
            PlanRow(
                item = item,
                canCheck = !date.isAfter(today),
                onCheck = { done -> app.scope.launch { app.plans.setDone(item.plan.id, date, done) } },
                onEdit = { editing = item.plan },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onAddExercise, modifier = Modifier.weight(1f)) { Text("운동 추가") }
            OutlinedButton(
                onClick = { editing = newProject(date) },
                modifier = Modifier.weight(1f),
            ) { Text("프로젝트 추가") }
        }
    }
    editing?.let { PlanDialog(app, it, from = date, singleDay = true) { editing = null } }
}
