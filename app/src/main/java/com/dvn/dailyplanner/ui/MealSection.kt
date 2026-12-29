package com.dvn.dailyplanner.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dvn.dailyplanner.DailyApp
import com.dvn.dailyplanner.data.Meal
import com.dvn.dailyplanner.domain.Schedule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private const val RECENT_DAYS = 7L
private val DAY = DateTimeFormatter.ofPattern("M월 d일 (E)", Locale.KOREAN)
private val TIME = DateTimeFormatter.ofPattern("HH:mm")

/** 오늘 먹은 것을 보여주고 추가·수정한다. 지난 기록은 최근 7일까지 펼쳐 본다. */
@Composable
fun MealSection(app: DailyApp, today: LocalDate) {
    val flow = remember(today) {
        val from = today.minusDays(RECENT_DAYS - 1).atStartOfDay(ZoneId.systemDefault())
        app.db.meal().since(from.toInstant().toEpochMilli())
    }
    val meals by flow.collectAsState(initial = emptyList())
    var showPast by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Meal?>(null) }

    val byDay = meals.groupBy { it.eatenAt.toLocal().toLocalDate() }
    val past = byDay.filterKeys { it != today }

    Section("식사") {
        val todays = byDay[today].orEmpty().sortedBy { it.eatenAt }
        if (todays.isEmpty()) Hint("오늘 기록한 식사가 없습니다.")
        todays.forEach { meal -> MealRow(meal) { editing = meal } }
        OutlinedButton(
            onClick = { editing = Meal(eatenAt = System.currentTimeMillis(), memo = "") },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("식사 추가") }
        if (past.isNotEmpty()) {
            TextButton(onClick = { showPast = !showPast }) {
                Text(if (showPast) "지난 기록 접기" else "최근 7일 기록 보기")
            }
            if (showPast) {
                past.forEach { (day, list) ->
                    Hint(day.format(DAY))
                    list.sortedBy { it.eatenAt }.forEach { meal -> MealRow(meal) { editing = meal } }
                }
            }
        }
    }

    editing?.let { meal ->
        MealDialog(
            meal = meal,
            onSave = {
                app.scope.launch { app.db.meal().save(it) }
                editing = null
            },
            onDelete = {
                app.scope.launch { app.db.meal().delete(meal) }
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun MealRow(meal: Meal, onEdit: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(meal.eatenAt.toLocal().format(TIME), color = MaterialTheme.colorScheme.primary)
        Text(meal.memo.ifEmpty { "메모 없음" }, modifier = Modifier.weight(1f))
        TextButton(onClick = onEdit) { Text("수정") }
    }
}

@Composable
private fun MealDialog(
    meal: Meal,
    onSave: (Meal) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var at by remember(meal) { mutableStateOf(meal.eatenAt.toLocal()) }
    var memo by remember(meal) { mutableStateOf(meal.memo) }
    val future = at.isAfter(LocalDateTime.now())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (meal.id == 0L) "식사 추가" else "식사 수정") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d -> at = LocalDate.of(y, m + 1, d).atTime(at.toLocalTime()) },
                                at.year, at.monthValue - 1, at.dayOfMonth,
                            ).show()
                        },
                    ) { Text(at.format(DAY)) }
                    OutlinedButton(
                        onClick = {
                            pickTime(context, at.hour * 60 + at.minute) {
                                at = at.toLocalDate().atTime(Schedule.toTime(it))
                            }
                        },
                    ) { Text(at.format(TIME)) }
                }
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("먹은 음식과 양") },
                    placeholder = { Text("예: 밥 반 공기, 된장찌개") },
                    minLines = 2,
                )
                if (future) {
                    Text("아직 지나지 않은 시각입니다.", color = MaterialTheme.colorScheme.error)
                }
                if (meal.id != 0L) {
                    TextButton(onClick = onDelete) {
                        Text("이 기록 삭제", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    onSave(meal.copy(eatenAt = millis, memo = memo.trim()))
                },
                enabled = !future,
            ) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

private fun Long.toLocal(): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()
