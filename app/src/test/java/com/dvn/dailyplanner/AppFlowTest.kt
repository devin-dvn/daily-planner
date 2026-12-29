package com.dvn.dailyplanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.dvn.dailyplanner.domain.Exercises
import com.dvn.dailyplanner.domain.PlanRule
import com.dvn.dailyplanner.ui.newExercise
import com.dvn.dailyplanner.ui.newProject
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 앱을 띄워 탭 이동과 완료 체크를 눌러 보고 화면을 build/screens에 그림으로 남긴다.
 * Robolectric은 입력칸이 있는 대화상자에서 멈추므로 일정은 저장소로 직접 넣는다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-w390dp-h844dp-xhdpi")
class AppFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `추가한 일정이 각 탭에 보이고 완료할 수 있다`() {
        val today = LocalDate.now()
        val plans = rule.activity.app.plans
        runBlocking {
            val everyDay = PlanRule.EVERY_DAY
            plans.save(newExercise("걷기", Exercises.CARDIO, today).copy(repeatDays = everyDay), today)
            plans.save(newProject(today).copy(title = "영어 단어"), today)
        }
        tab("운동")
        waitFor("매일 · 유산소 · 30분")
        save("exercise")
        tab("프로젝트")
        waitFor("영어 단어")
        save("project")

        tab("오늘")
        waitFor("완료 0 / 2")
        rule.onAllNodes(isToggleable()).onFirst().performClick()
        waitFor("완료 1 / 2")
        rule.onAllNodes(isToggleable()).onFirst().assertIsOn()
        save("today")

        tab("수면")
        rule.onNodeWithText("모닝콜").assertIsDisplayed()
        save("sleep")
    }

    private fun tab(name: String) {
        // 탭 이름은 화면 제목과 겹칠 수 있어 누를 수 있는 것만 고른다.
        rule.onNode(hasText(name) and isSelectable()).performClick()
        rule.waitForIdle()
    }

    private fun waitFor(text: String) = rule.waitUntil(10_000) {
        rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun save(name: String, view: View = rule.activity.window.decorView) {
        rule.waitForIdle()
        rule.runOnUiThread {
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val file = File("build/screens/$name.png")
            file.parentFile!!.mkdirs()
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
