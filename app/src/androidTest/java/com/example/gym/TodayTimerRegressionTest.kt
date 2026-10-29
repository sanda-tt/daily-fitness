package com.example.gym

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gym.data.*
import com.example.gym.ui.TodayScreen
import com.example.gym.ui.theme.GymTheme
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class TodayTimerRegressionTest {
    @get:Rule val compose = createComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @After fun cleanup() = instrumentation.runOnMainSync { RestTimer.cancel() }

    @Test fun switchingWeekBeforeSwipeWritesSelectedDate() {
        val context = instrumentation.targetContext
        check(context.packageName.endsWith(".verification"))
        val offset = mutableIntStateOf(1 - DateUtils.weekdayIndex(DateUtils.today()))
        instrumentation.runOnMainSync {
            val prefs = context.getSharedPreferences("today_regression", Context.MODE_PRIVATE)
            prefs.edit().clear().commit()
            GymRepository::class.java.getDeclaredField("prefs").apply {
                isAccessible = true
                set(null, prefs)
            }
            GymRepository::class.java.getDeclaredMethod("load").apply {
                isAccessible = true
                invoke(GymRepository)
            }
            RestTimer.init(context)
            RestTimer.cancel()
        }
        val original = DateUtils.dateKey(DateUtils.dateForOffset(offset.intValue))
        val exercise = GymRepository.itemsForDate(DateUtils.dateForOffset(offset.intValue)).first()
        compose.setContent { GymTheme { TodayScreen(offset.intValue, { offset.intValue = it }, {}) } }
        compose.onNodeWithText(exercise.name).assertIsDisplayed()
        compose.runOnIdle { offset.intValue += 7 }
        compose.onNodeWithText(exercise.name).performTouchInput { swipeLeft() }
        compose.runOnIdle {
            val selected = DateUtils.dateKey(DateUtils.dateForOffset(offset.intValue))
            assertEquals(0, GymRepository.completedSetCount(original, exercise.id))
            assertEquals(1, GymRepository.completedSetCount(selected, exercise.id))
            assertEquals(selected, RestTimer.state?.dateKey)
        }
    }

    @Test fun pauseExtraAndCancelOnlyAffectMatchingExercise() {
        instrumentation.runOnMainSync {
            RestTimer.start("2026-10-29", 1L, "测试", 60, 2)
            RestTimer.togglePause()
            RestTimer.addExtra()
            assertFalse(RestTimer.state!!.running)
            assertEquals(75, RestTimer.remainingSeconds)
            RestTimer.cancelFor("2026-10-29", 2L)
            assertNotNull(RestTimer.state)
            RestTimer.togglePause()
            assertTrue(RestTimer.state!!.running)
            RestTimer.cancelFor("2026-10-29", 1L)
            assertNull(RestTimer.state)
        }
    }

    @Test fun timerDoesNotFinishEarlyAndOldFinishDoesNotClearReplacement() {
        instrumentation.runOnMainSync { RestTimer.start("test", 1L, "测试", 1, 2) }
        SystemClock.sleep(400)
        instrumentation.runOnMainSync {
            assertFalse(RestTimer.state!!.finished)
            assertEquals(1, RestTimer.remainingSeconds)
        }
        SystemClock.sleep(900)
        instrumentation.runOnMainSync {
            assertTrue(RestTimer.state!!.finished)
            RestTimer.start("test", 2L, "新计时", 60, 2)
        }
        SystemClock.sleep(1900)
        instrumentation.runOnMainSync { assertEquals(2L, RestTimer.state!!.exerciseId) }
    }
}
