package com.dvn.dailyplanner

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 앱을 띄워 주요 동작을 눌러 보고 화면을 build/screens에 그림으로 남긴다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-w390dp-h844dp-xhdpi")
class AppFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `운동과 프로젝트를 추가하고 완료한다`() {
        tab("운동")
        rule.onNodeWithText("등록한 일정").assertIsDisplayed()
        rule.onAllNodesWithText("일정에 추가").onFirst().performClick()
        rule.onNodeWithText("매일 반복").performClick()
        rule.onNodeWithText("반복: 매일").assertIsDisplayed()
        save("plan-dialog")
        rule.onNodeWithText("저장").performClick()
        waitFor("매일 · 유산소 · 30분")
        save("exercise")

        tab("프로젝트")
        rule.onNodeWithText("프로젝트 일정 추가").performClick()
        rule.onNode(hasSetTextAction() and hasText("할 일")).performTextInput("영어 단어")
        save("project-dialog")
        rule.onNodeWithText("저장").performClick()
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
        tab("오늘")
        waitFor("수정")
        rule.onAllNodesWithText("수정").onFirst().performClick()
        rule.onNodeWithText("취소").assertExists()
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
