package com.dvn.dailyplanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.dvn.dailyplanner.DailyApp
import com.dvn.dailyplanner.data.DayPlan
import com.dvn.dailyplanner.data.Plan
import com.dvn.dailyplanner.data.Sector
import com.dvn.dailyplanner.domain.Exercises
import com.dvn.dailyplanner.domain.PlanRule
import com.dvn.dailyplanner.domain.Projects
import com.dvn.dailyplanner.domain.Schedule
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.launch

private const val MAX_NUMBER_DIGITS = 4

internal fun newProject(date: LocalDate) = Plan(
    sector = Sector.PROJECT,
    category = Projects.categories.first(),
    title = "",
    startDate = date.toString(),
)

internal fun newExercise(name: String, category: String, date: LocalDate): Plan {
    val cardio = category == Exercises.CARDIO
    return Plan(
        sector = Sector.EXERCISE,
        category = category,
        title = name,
        startDate = date.toString(),
        targetMinutes = if (cardio) 30 else null,
        targetReps = if (cardio) null else 15,
        targetSets = if (cardio) null else 3,
    )
}

private fun Plan.timeLabel(): String? = timeMinutes?.let { Schedule.toTime(it).format(TIME) }

@Composable
internal fun PlanRow(
    item: DayPlan,
    canCheck: Boolean,
    onCheck: (Boolean) -> Unit,
    onEdit: () -> Unit,
) {
    val plan = item.plan
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = item.done, onCheckedChange = onCheck, enabled = canCheck)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                plan.title,
                textDecoration = if (item.done) TextDecoration.LineThrough else null,
            )
            Hint(
                listOfNotNull(
                    plan.timeLabel(), Sector.label(plan.sector), plan.category, plan.targetLabel(),
                ).joinToString(" · "),
            )
            if (plan.memo.isNotEmpty()) Hint(plan.memo)
        }
        TextButton(onClick = onEdit) { Text("수정") }
    }
}

/** 운동·프로젝트 탭에서 앞으로 남은 일정을 보여준다. */
@Composable
internal fun ActivePlans(app: DailyApp, sector: String, today: LocalDate, emptyText: String) {
    val flow = remember(sector, today) { app.plans.active(sector, today) }
    val plans by flow.collectAsState(initial = emptyList())
    var editing by remember { mutableStateOf<Plan?>(null) }

    Section("등록한 일정") {
        if (plans.isEmpty()) Hint(emptyText)
        plans.forEach { plan ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(plan.title)
                    val whenLabel = if (plan.repeating) PlanRule.label(plan.repeatDays)
                    else LocalDate.parse(plan.startDate).format(DAY)
                    Hint(
                        listOfNotNull(whenLabel, plan.timeLabel(), plan.category, plan.targetLabel())
                            .joinToString(" · "),
                    )
                    if (plan.memo.isNotEmpty()) Hint(plan.memo)
                }
                TextButton(onClick = { editing = plan }) { Text("수정") }
            }
        }
    }
    editing?.let { PlanDialog(app, it, from = today, singleDay = false) { editing = null } }
}

/**
 * 일정 추가·수정 창. 반복 일정을 고치거나 지우면 [from]부터 적용한다.
 * [singleDay]면 반복 일정에서 [from] 하루만 지울 수도 있다.
 */
@Composable
internal fun PlanDialog(
    app: DailyApp,
    plan: Plan,
    from: LocalDate,
    singleDay: Boolean,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val isNew = plan.id == 0L
    val exercise = plan.sector == Sector.EXERCISE
    var draft by remember(plan) { mutableStateOf(plan) }
    var minutes by remember(plan) { mutableStateOf(plan.targetMinutes?.toString().orEmpty()) }
    var reps by remember(plan) { mutableStateOf(plan.targetReps?.toString().orEmpty()) }
    var sets by remember(plan) { mutableStateOf(plan.targetSets?.toString().orEmpty()) }
    // 이미 시작한 반복 일정은 from부터 바뀐다.
    val splits = !isNew && plan.repeating && from.toString() > plan.startDate

    val strength = exercise && plan.category == Exercises.STRENGTH
    val valid = draft.title.isNotBlank() && when {
        strength -> positive(reps) != null && positive(sets) != null
        exercise -> positive(minutes) != null
        else -> minutes.isEmpty() || positive(minutes) != null
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (exercise) plan.title else if (isNew) "프로젝트 추가" else "프로젝트 수정") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!exercise) {
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { draft = draft.copy(title = it) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("할 일") },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Projects.categories.forEach { name ->
                            FilterChip(
                                selected = draft.category == name,
                                onClick = { draft = draft.copy(category = name) },
                                label = { Text(name) },
                            )
                        }
                    }
                }
                if (strength) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField("횟수", reps, Modifier.weight(1f)) { reps = it }
                        NumberField("세트", sets, Modifier.weight(1f)) { sets = it }
                    }
                } else {
                    NumberField(
                        if (exercise) "목표 시간(분)" else "목표 시간(분, 선택)",
                        minutes,
                        Modifier.fillMaxWidth(),
                    ) { minutes = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!splits) {
                        OutlinedButton(
                            onClick = {
                                pickDate(context, LocalDate.parse(draft.startDate)) {
                                    draft = draft.copy(startDate = it.toString())
                                }
                            },
                        ) { Text(LocalDate.parse(draft.startDate).format(DAY)) }
                    }
                    OutlinedButton(
                        onClick = {
                            pickTime(context, draft.timeMinutes ?: (9 * 60)) {
                                draft = draft.copy(timeMinutes = it)
                            }
                        },
                    ) { Text(draft.timeLabel() ?: "시각 없음") }
                }
                if (draft.timeMinutes != null) {
                    TextButton(onClick = { draft = draft.copy(timeMinutes = null) }) { Text("시각 지우기") }
                }
                Text("반복: ${PlanRule.label(draft.repeatDays)}")
                WeekdayPicker(draft.repeatDays) { draft = draft.copy(repeatDays = it) }
                if (splits) Hint("${from.format(DAY)}부터 바뀝니다. 지난 기록은 그대로 남습니다.")
                OutlinedTextField(
                    value = draft.memo,
                    onValueChange = { draft = draft.copy(memo = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("메모(선택)") },
                )
                if (!isNew) {
                    DeleteButtons(plan, from, singleDay, splits) { onlyDay ->
                        app.scope.launch {
                            if (onlyDay) app.plans.skip(plan, from) else app.plans.delete(plan, from)
                        }
                        onClose()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val result = draft.copy(
                        title = draft.title.trim(),
                        memo = draft.memo.trim(),
                        targetMinutes = if (strength) null else positive(minutes),
                        targetReps = if (strength) positive(reps) else null,
                        targetSets = if (strength) positive(sets) else null,
                    )
                    app.scope.launch { app.plans.save(result, from) }
                    onClose()
                },
            ) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("취소") } },
    )
}

@Composable
private fun DeleteButtons(
    plan: Plan,
    from: LocalDate,
    singleDay: Boolean,
    splits: Boolean,
    onDelete: (onlyDay: Boolean) -> Unit,
) {
    val red = MaterialTheme.colorScheme.error
    if (plan.repeating && singleDay) {
        TextButton(onClick = { onDelete(true) }) { Text("${from.format(DAY)}만 삭제", color = red) }
    }
    TextButton(onClick = { onDelete(false) }) {
        Text(
            when {
                splits -> "${from.format(DAY)}부터 모두 삭제"
                plan.repeating -> "반복 일정 모두 삭제"
                else -> "이 일정 삭제"
            },
            color = red,
        )
    }
}

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { text ->
            if (text.length <= MAX_NUMBER_DIGITS && text.all { it in '0'..'9' }) onChange(text)
        },
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

/** 아무 요일도 고르지 않으면 한 번짜리 일정이다. */
@Composable
private fun WeekdayPicker(repeatDays: Int, onChange: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        DayOfWeek.entries.forEach { day ->
            val bit = PlanRule.bit(day)
            val on = repeatDays and bit != 0
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (on) colors.primary else colors.background)
                    .toggleable(value = on, role = Role.Checkbox) { onChange(repeatDays xor bit) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    PlanRule.dayName(day),
                    color = if (on) colors.onPrimary else colors.onBackground,
                )
            }
        }
    }
    TextButton(
        onClick = {
            onChange(if (repeatDays == PlanRule.EVERY_DAY) PlanRule.ONCE else PlanRule.EVERY_DAY)
        },
    ) { Text(if (repeatDays == PlanRule.EVERY_DAY) "반복 안 함" else "매일 반복") }
}

private fun positive(text: String): Int? = text.toIntOrNull()?.takeIf { it > 0 }
