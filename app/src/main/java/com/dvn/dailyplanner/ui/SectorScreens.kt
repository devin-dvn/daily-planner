package com.dvn.dailyplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import com.dvn.dailyplanner.DailyApp
import com.dvn.dailyplanner.data.CustomExercise
import com.dvn.dailyplanner.data.Plan
import com.dvn.dailyplanner.data.Sector
import com.dvn.dailyplanner.domain.Exercises
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun ExerciseScreen(app: DailyApp, today: LocalDate, modifier: Modifier) {
    val customFlow = remember { app.db.plan().customExercises() }
    val custom by customFlow.collectAsState(initial = emptyList())
    var adding by remember { mutableStateOf<Plan?>(null) }
    var creating by remember { mutableStateOf(false) }

    Screen("운동", modifier) {
        item {
            ActivePlans(app, Sector.EXERCISE, today, "아래 목록에서 운동을 골라 일정에 추가하세요.")
        }
        listOf(
            Exercises.CARDIO to Exercises.cardio,
            Exercises.STRENGTH to Exercises.strength,
        ).forEach { (category, names) ->
            item {
                Section(category) {
                    names.forEach { name ->
                        ExerciseRow(name) { adding = newExercise(name, category, today) }
                    }
                    custom.filter { it.category == category }.forEach { exercise ->
                        ExerciseRow(
                            exercise.name,
                            onDelete = {
                                app.scope.launch { app.db.plan().deleteExercise(exercise) }
                            },
                        ) { adding = newExercise(exercise.name, category, today) }
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = { creating = true }, modifier = Modifier.fillMaxWidth()) {
                Text("목록에 없는 운동 추가")
            }
        }
    }
    adding?.let { PlanDialog(app, it, from = today, singleDay = false) { adding = null } }
    if (creating) {
        NewExerciseDialog(
            taken = Exercises.cardio + Exercises.strength + custom.map { it.name },
            onSave = {
                app.scope.launch { app.db.plan().addExercise(it) }
                creating = false
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun ExerciseRow(name: String, onDelete: (() -> Unit)? = null, onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, modifier = Modifier.weight(1f))
        if (onDelete != null) TextButton(onClick = onDelete) { Text("목록에서 삭제") }
        TextButton(onClick = onAdd) { Text("일정에 추가") }
    }
}

@Composable
private fun NewExerciseDialog(
    taken: List<String>,
    onSave: (CustomExercise) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(Exercises.CARDIO) }
    val duplicate = name.trim() in taken

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("운동 추가") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("운동 이름") },
                    singleLine = true,
                    isError = duplicate,
                )
                if (duplicate) Hint("이미 목록에 있는 운동입니다.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Exercises.CARDIO, Exercises.STRENGTH).forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item) },
                        )
                    }
                }
                Hint("유산소는 시간(분), 근력은 횟수×세트로 목표를 정합니다.")
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(CustomExercise(name.trim(), category)) },
                enabled = name.isNotBlank() && !duplicate,
            ) { Text("추가") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}

@Composable
fun ProjectScreen(app: DailyApp, today: LocalDate, modifier: Modifier) {
    var adding by remember { mutableStateOf<Plan?>(null) }
    Screen("프로젝트", modifier) {
        item {
            Button(onClick = { adding = newProject(today) }, modifier = Modifier.fillMaxWidth()) {
                Text("프로젝트 일정 추가")
            }
        }
        item {
            ActivePlans(app, Sector.PROJECT, today, "개인 공부, 업무 같은 일정을 추가하세요.")
        }
    }
    adding?.let { PlanDialog(app, it, from = today, singleDay = false) { adding = null } }
}
