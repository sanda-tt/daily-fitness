package com.example.gym.data

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 组间歇倒计时（单例）。
 *
 * 完成一组（非最后一组）后启动，基于 SystemClock.elapsedRealtime 计时，
 * 切页面、App 在后台都继续走；支持暂停 / 继续、+15 秒、提前跳过，
 * 倒计时结束震动提示并短暂停留「休息结束」态后自动消失。
 */
object RestTimer {

    /** 结束态停留时长（毫秒） */
    private const val FINISH_HOLD_MS = 1800L
    private const val TICK_INTERVAL_MS = 200L
    private const val EXTRA_SECONDS = 15

    data class State(
        val dateKey: String,
        val exerciseId: Long,
        val exerciseName: String,
        /** 本次计时总时长（秒），环形进度按它计算 */
        val totalSeconds: Int,
        /** 下一组是第几组 */
        val nextSetNumber: Int,
        /** 计划结束时间（elapsedRealtime）；暂停时为 0 */
        val endAt: Long,
        /** 暂停时冻结的剩余秒数 */
        val pausedRemaining: Int,
        val running: Boolean,
        /** 倒计时结束的停留态 */
        val finished: Boolean
    ) {
        /** 当前剩余秒数（运行时实时计算由 tick 刷新，这里给静态读取兜底） */
        fun remainingNow(): Int = when {
            finished -> 0
            running -> ((endAt - SystemClock.elapsedRealtime() + 999L) / 1000L)
                .toInt().coerceAtLeast(0)
            else -> pausedRemaining
        }
    }

    var state by mutableStateOf<State?>(null)
        private set

    /** 供 UI 每秒 / 每帧观察的剩余秒数（tick 刷新） */
    var remainingSeconds by mutableStateOf(0)
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ticker: Job? = null
    private var finishJob: Job? = null
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    /** 启动一次组歇；重复启动会替换旧计时 */
    fun start(dateKey: String, exerciseId: Long, exerciseName: String, seconds: Int, nextSetNumber: Int) {
        val duration = seconds.coerceAtLeast(1)
        finishJob?.cancel()
        val s = State(
            dateKey = dateKey,
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            totalSeconds = duration,
            nextSetNumber = nextSetNumber,
            endAt = SystemClock.elapsedRealtime() + duration * 1000L,
            pausedRemaining = 0,
            running = true,
            finished = false
        )
        state = s
        remainingSeconds = duration
        stopTicker()
        startTicker()
    }

    /** 取消并隐藏（撤回一组 / 最后一组完成时调用） */
    fun cancel() {
        stopTicker()
        finishJob?.cancel()
        state = null
    }

    fun cancelFor(dateKey: String, exerciseId: Long) {
        if (state?.let { it.dateKey == dateKey && it.exerciseId == exerciseId } == true) cancel()
    }

    /** 提前结束，进入「休息结束」停留态 */
    fun skip() {
        val s = state ?: return
        if (s.finished) {
            cancel()
            return
        }
        enterFinished(s)
    }

    /** 暂停 / 继续 */
    fun togglePause() {
        val s = state ?: return
        if (s.finished) return
        if (s.running) {
            val remain = s.remainingNow()
            state = s.copy(running = false, endAt = 0L, pausedRemaining = remain)
            remainingSeconds = remain
            stopTicker()
        } else {
            state = s.copy(
                running = true,
                endAt = SystemClock.elapsedRealtime() + s.pausedRemaining * 1000L,
                pausedRemaining = 0
            )
            startTicker()
        }
    }

    /** 增加 15 秒（结束态下重新开始一轮） */
    fun addExtra() {
        val s = state ?: return
        if (s.finished) {
            start(s.dateKey, s.exerciseId, s.exerciseName, EXTRA_SECONDS, s.nextSetNumber)
            return
        }
        finishJob?.cancel()
        val newState = s.copy(
            totalSeconds = s.totalSeconds + EXTRA_SECONDS,
            endAt = if (s.running) s.endAt + EXTRA_SECONDS * 1000L else 0L,
            pausedRemaining = if (s.running) 0 else s.pausedRemaining + EXTRA_SECONDS
        )
        state = newState
        remainingSeconds = newState.remainingNow()
        if (newState.running) startTicker()
    }

    private fun startTicker() {
        stopTicker()
        ticker = scope.launch {
            while (true) {
                delay(TICK_INTERVAL_MS)
                val s = state ?: return@launch
                if (!s.running) return@launch
                val remain = s.remainingNow()
                remainingSeconds = remain
                if (remain <= 0) {
                    enterFinished(s)
                    return@launch
                }
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    private fun enterFinished(s: State) {
        stopTicker()
        remainingSeconds = 0
        state = s.copy(running = false, endAt = 0L, pausedRemaining = 0, finished = true)
        vibrateFinish()
        finishJob?.cancel()
        finishJob = scope.launch {
            delay(FINISH_HOLD_MS)
            // 期间用户没有新操作才自动消失
            if (state?.finished == true) state = null
        }
    }

    private fun vibrateFinish() {
        val context = appContext ?: return
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() != true) return
            // 两声短促「滴滴」，提示休息结束
            val timings = longArrayOf(0, 180, 160, 260)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        }
    }
}
