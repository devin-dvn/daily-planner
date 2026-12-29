package com.dvn.dailyplanner.ui

import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dvn.dailyplanner.DailyApp
import com.dvn.dailyplanner.data.Settings
import com.dvn.dailyplanner.data.SleepRecord
import com.dvn.dailyplanner.domain.Quiz
import com.dvn.dailyplanner.domain.Schedule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class Warning(val message: String, val fix: () -> Unit)

private val TIME = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun TodayScreen(
    app: DailyApp,
    warnings: List<Warning>,
    onTest: () -> Unit,
    onChallengeNow: () -> Unit,
) {
    val context = LocalContext.current
    val settings by app.store.settings.collectAsState()
    val session by app.store.session.collectAsState()
    val bedPressedAt by app.store.bedPressedAt.collectAsState()
    val recordFlow = remember { app.db.sleep().recent() }
    val records by recordFlow.collectAsState(initial = emptyList())
    val locked = session != null
    val today = LocalDate.now()
    val update: (Settings) -> Unit = { app.wakeFlow.updateSettings(it) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("오늘", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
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
            item { MealSection(app, today) }
            item {
                Section("모닝콜") {
                    TimeRow(
                        minutes = settings.wakeMinutes,
                        checked = settings.wakeEnabled,
                        enabled = !locked,
                        onTime = {
                            pickTime(context, settings.wakeMinutes) {
                                update(app.store.settings.value.copy(wakeMinutes = it, wakeEnabled = true))
                            }
                        },
                        onChecked = { update(settings.copy(wakeEnabled = it)) },
                    )
                    Hint("매일 울립니다. 챌린지를 통과할 때까지 5분 간격으로 최대 ${Schedule.MAX_ATTEMPTS}회.")
                }
            }
            item {
                Section("취침") {
                    TimeRow(
                        minutes = settings.bedMinutes,
                        checked = settings.bedEnabled,
                        enabled = true,
                        onTime = {
                            pickTime(context, settings.bedMinutes) {
                                update(app.store.settings.value.copy(bedMinutes = it, bedEnabled = true))
                            }
                        },
                        onChecked = { update(settings.copy(bedEnabled = it)) },
                    )
                    val notice = Schedule.toTime(Schedule.bedNoticeMinutes(settings.bedMinutes))
                    Hint("취침 3시간 전인 ${notice.format(TIME)}에 알려드립니다.")
                    val pressed = bedPressedAt
                    if (pressed == null) {
                        OutlinedButton(
                            onClick = { app.store.saveBedPressedAt(System.currentTimeMillis()) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("지금 취침") }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${clock(pressed)} 취침 기록됨", modifier = Modifier.weight(1f))
                            TextButton(onClick = { app.store.saveBedPressedAt(null) }) { Text("취소") }
                        }
                    }
                }
            }
            item {
                Section("챌린지 난이도") {
                    Stepper(
                        label = "숫자 개수",
                        value = "${settings.quizCount}개",
                        canDecrease = !locked && settings.quizCount > Quiz.COUNT_RANGE.first,
                        canIncrease = !locked && settings.quizCount < Quiz.COUNT_RANGE.last,
                        onDecrease = { update(settings.copy(quizCount = settings.quizCount - 1)) },
                        onIncrease = { update(settings.copy(quizCount = settings.quizCount + 1)) },
                    )
                    val interval = settings.quizIntervalMs
                    Stepper(
                        label = "표시 간격",
                        value = "${interval / 1000.0}초",
                        canDecrease = !locked && interval > Quiz.INTERVAL_RANGE_MS.first,
                        canIncrease = !locked && interval < Quiz.INTERVAL_RANGE_MS.last,
                        onDecrease = {
                            update(settings.copy(quizIntervalMs = interval - Quiz.INTERVAL_STEP_MS))
                        },
                        onIncrease = {
                            update(settings.copy(quizIntervalMs = interval + Quiz.INTERVAL_STEP_MS))
                        },
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("숫자 읽어주기", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.speakNumbers,
                            onCheckedChange = { update(settings.copy(speakNumbers = it)) },
                            enabled = !locked,
                        )
                    }
                    if (settings.speakNumbers) {
                        Hint("알람 음량으로 읽습니다. 표시 간격이 짧으면 다 읽은 뒤 다음 숫자로 넘어갑니다.")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("테스트할 때 소리·진동", modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.testSound,
                            onCheckedChange = { update(settings.copy(testSound = it)) },
                        )
                    }
                    Button(
                        onClick = onTest,
                        enabled = !locked,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("챌린지 테스트") }
                    Hint(
                        if (settings.testSound) "테스트에서 실제 알람음이 울립니다. 기록되지 않습니다."
                        else "테스트를 소리와 진동 없이 합니다. 실제 모닝콜은 그대로 울립니다.",
                    )
                }
            }
            item {
                Section("최근 수면 기록") {
                    if (records.none { it.date == today.toString() }) {
                        OutlinedButton(
                            onClick = { editRecord(context, app, today, null, settings) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("오늘 기록 직접 입력") }
                    }
                    if (records.isEmpty()) Hint("아직 기록이 없습니다.")
                    records.forEach { record ->
                        RecordRow(record) {
                            editRecord(context, app, LocalDate.parse(record.date), record, settings)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
internal fun Hint(text: String) {
    Text(text, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun TimeRow(
    minutes: Int,
    checked: Boolean,
    enabled: Boolean,
    onTime: () -> Unit,
    onChecked: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onTime, enabled = enabled, contentPadding = PaddingValues(0.dp)) {
            Text(Schedule.toTime(minutes).format(TIME), fontSize = 40.sp, fontWeight = FontWeight.Bold)
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
            Switch(checked = checked, onCheckedChange = onChecked, enabled = enabled)
        }
    }
}

@Composable
private fun Stepper(
    label: String,
    value: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onDecrease, enabled = canDecrease) { Text("−") }
        Text(value, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = onIncrease, enabled = canIncrease) { Text("+") }
    }
}

@Composable
private fun RecordRow(record: SleepRecord, onEdit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(record.date)
            Hint(describe(record))
        }
        TextButton(onClick = onEdit) { Text(if (record.wakeAt == null) "입력" else "수정") }
    }
}

private fun describe(record: SleepRecord): String {
    val wake = record.wakeAt ?: return "기상 미확인"
    val bed = record.bedAt ?: return "기상 ${clock(wake)} · 취침 기록 없음"
    val minutes = (wake - bed) / 60_000
    return "${clock(bed)} → ${clock(wake)} · ${minutes / 60}시간 ${minutes % 60}분"
}

private fun clock(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(TIME)

private fun minutesOf(millis: Long): Int {
    val time: LocalTime = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime()
    return time.hour * 60 + time.minute
}

internal fun pickTime(context: Context, initial: Int, title: String? = null, onPick: (Int) -> Unit) {
    val dialog = TimePickerDialog(
        context,
        { _, hour, minute -> onPick(hour * 60 + minute) },
        initial / 60,
        initial % 60,
        true,
    )
    if (title != null) dialog.setTitle(title)
    dialog.show()
}

/** 기상 시각, 취침 시각을 차례로 물어 저장한다. 중간에 취소하면 바뀌지 않는다. */
private fun editRecord(
    context: Context,
    app: DailyApp,
    date: LocalDate,
    record: SleepRecord?,
    settings: Settings,
) {
    val zone = ZoneId.systemDefault()
    val wakeInitial = record?.wakeAt?.let(::minutesOf) ?: settings.wakeMinutes
    val bedInitial = record?.bedAt?.let(::minutesOf) ?: settings.bedMinutes
    pickTime(context, wakeInitial, "기상 시각") { wakeMinutes ->
        pickTime(context, bedInitial, "취침 시각") { bedMinutes ->
            val wakeAt = date.atTime(Schedule.toTime(wakeMinutes)).atZone(zone)
                .toInstant().toEpochMilli()
            app.wakeFlow.saveManual(date, Schedule.bedBefore(wakeAt, bedMinutes, zone), wakeAt)
        }
    }
}
