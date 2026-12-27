package com.example.gym

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gym.data.GymRepository
import org.junit.Rule
import org.junit.Test
import java.io.File

class CycleUiRegressionTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun openCleanSettings() {
        check(compose.activity.packageName.endsWith(".verification")) {
            "UI regression tests require the isolated .verification application ID"
        }
        compose.runOnIdle {
            val prefs = compose.activity.getSharedPreferences("gym_prefs", Context.MODE_PRIVATE)
            prefs.edit().clear().commit()
            GymRepository::class.java.getDeclaredField("prefs").apply {
                isAccessible = true
                set(null, prefs)
            }
            GymRepository::class.java.getDeclaredMethod("load").apply {
                isAccessible = true
                invoke(GymRepository)
            }
        }
        compose.onNodeWithText("设置").performClick()
        compose.onNodeWithText("循环计划").performClick()
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        val file = File(compose.activity.getExternalFilesDir(null), "$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }

    private fun scrollToText(text: String): SemanticsNodeInteraction {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        return compose.onNodeWithText(text)
    }

    @Test
    fun equipmentNoteCanBeEditedFromTodayAndSettings() {
        openCleanSettings()
        compose.onNodeWithText("今日").performClick()
        val note = "插销第 6 孔，座椅第 3 档"
        val preview = compose.onNodeWithContentDescription("史密斯卧推的器材备注")
        preview.performTouchInput { click() }
        compose.onNode(hasSetTextAction()).performTextReplacement(note)
        compose.onNodeWithText("保存").performClick()
        preview.assertTextEquals(note)
        screenshot("note-today")

        preview.performTouchInput { click() }
        compose.onNodeWithContentDescription("清空备注").performClick()
        compose.onNodeWithText("取消").performClick()
        preview.assertTextEquals(note)
        compose.onNodeWithText("史密斯卧推").performTouchInput { click() }
        compose.onNodeWithText("还没有重量记录", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("返回").performClick()

        compose.onNodeWithText("设置").performClick()
        scrollToText("史密斯卧推").performClick()
        val editor = compose.onNode(hasSetTextAction() and hasText(note))
        editor.performScrollTo().performTextReplacement("座椅第 4 档")
        screenshot("note-settings")
        compose.onNodeWithText("保存").performClick()
        compose.onNodeWithText("今日").performClick()
        preview.assertTextEquals("座椅第 4 档")
    }

    @Test
    fun switchingSplitAndReturningToTodayShowsUpperBody() {
        openCleanSettings()
        scrollToText("二分化 · 练2休1").performClick()
        compose.onNodeWithText("今天", substring = false).assertDoesNotExist()
        compose.onNodeWithText("今日").performClick()
        compose.onNodeWithText("上肢").assertIsDisplayed()
        compose.onNodeWithText("史密斯卧推").assertIsDisplayed()
        screenshot("split2-today")
    }

    @Test
    fun newCustomTypeCanBeEditedAndAddedToSequence() {
        openCleanSettings()
        scrollToText("自定义编排").performClick()
        scrollToText("新增训练日类型").performClick()
        scrollToText("训练日 D").assertIsDisplayed()
        screenshot("custom-new-type")
        scrollToText("+ 训练日").performClick()
        compose.onNode(hasText("训练日 D") and hasAnyAncestor(isDialog())).performClick()
        compose.runOnIdle { check(GymRepository.usedCycleSlots().contains(4)) }
        screenshot("custom-sequence")
    }

    @Test
    fun clearDayThenChangePresetKeepsItEmpty() {
        openCleanSettings()
        scrollToText("训练日 A")
        if (compose.onAllNodesWithText("清空训练内容").fetchSemanticsNodes().isEmpty()) {
            compose.onNodeWithText("训练日 A").performClick()
        }
        scrollToText("清空训练内容").performClick()
        compose.onNodeWithText("清空", useUnmergedTree = true).performClick()
        scrollToText("三分化 · 练6休1").performClick()
        compose.onNodeWithText("今日").performClick()
        compose.onNodeWithText("这天还没有安排训练项目\n去「设置」里添加吧").assertIsDisplayed()
        screenshot("cleared-today")
    }

    @Test
    fun deleteTrainingTypeRequiresConfirmationAndRemovesIt() {
        openCleanSettings()
        scrollToText("自定义编排").performClick()
        scrollToText("新增训练日类型").performClick()
        scrollToText("训练日 D").assertIsDisplayed()
        compose.onNodeWithContentDescription("删除训练日 D类型").performClick()
        compose.onNodeWithText("删除训练日 D 类型？").assertIsDisplayed()
        compose.onNodeWithText("取消").performClick()
        compose.onNodeWithText("训练日 D").assertExists()
        compose.onNodeWithContentDescription("删除训练日 D类型").performClick()
        compose.onNodeWithText("删除", useUnmergedTree = true).performClick()
        compose.onNodeWithText("训练日 D").assertDoesNotExist()
        compose.runOnIdle { check(4 !in GymRepository.availableCycleSlots()) }
    }
}
