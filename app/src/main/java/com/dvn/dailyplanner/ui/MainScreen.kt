package com.dvn.dailyplanner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.dvn.dailyplanner.DailyApp
import com.dvn.dailyplanner.R
import java.time.LocalDate

class Warning(val message: String, val fix: () -> Unit)

enum class Tab(val label: String, val icon: Int) {
    TODAY("오늘", R.drawable.ic_today),
    SLEEP("수면", R.drawable.ic_sleep),
    EXERCISE("운동", R.drawable.ic_exercise),
    PROJECT("프로젝트", R.drawable.ic_project),
}

@Composable
fun MainScreen(
    app: DailyApp,
    today: LocalDate,
    warnings: List<Warning>,
    onTest: () -> Unit,
    onChallengeNow: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    BackHandler(enabled = tab != Tab.TODAY) { tab = Tab.TODAY }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(painterResource(item.icon), contentDescription = null) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { inner ->
        val modifier = Modifier.padding(inner)
        when (tab) {
            Tab.TODAY -> TodayScreen(
                app, today, warnings, onChallengeNow,
                onAddExercise = { tab = Tab.EXERCISE },
                modifier = modifier,
            )
            Tab.SLEEP -> SleepScreen(app, today, onTest, modifier)
            Tab.EXERCISE -> ExerciseScreen(app, today, modifier)
            Tab.PROJECT -> ProjectScreen(app, today, modifier)
        }
    }
}
