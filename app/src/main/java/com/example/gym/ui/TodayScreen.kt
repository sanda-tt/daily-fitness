package com.example.gym.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gym.R
import com.example.gym.data.DateUtils
import com.example.gym.data.Exercise
import com.example.gym.data.GymRepository
import com.example.gym.data.RestTimer
import com.example.gym.data.formatCountdown
import com.example.gym.data.formatWeight
import com.example.gym.ui.theme.AppCardWhite
import com.example.gym.ui.theme.AppCompletedGray
import com.example.gym.ui.theme.AppDivider
import com.example.gym.ui.theme.AppGold
import com.example.gym.ui.theme.AppPink
import com.example.gym.ui.theme.AppPinkDeep
import com.example.gym.ui.theme.AppPinkSoft
import com.example.gym.ui.theme.AppTextDark
import com.example.gym.ui.theme.AppTextGray
import com.example.gym.ui.theme.AppUndoGray
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TodayScreen(
    selectedOffset: Int,
    onSelectOffset: (Int) -> Unit,
    onOpenRecord: (String) -> Unit
) {
    val calendar = DateUtils.dateForOffset(selectedOffset)
    val dateKey = DateUtils.dateKey(calendar)
    val items = GymRepository.itemsForDate(calendar)
    var editingNoteId by rememberSaveable(dateKey) { mutableStateOf<Long?>(null) }
    val counts = GymRepository.completedCounts(dateKey)
    val targetOf: (Exercise) -> Int = { it.sets.coerceAtLeast(1) }
    val doneCount = items.count { (counts[it.id] ?: 0) >= targetOf(it) }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
      Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        DateStrip(
            selectedOffset = selectedOffset,
            onSelectOffset = onSelectOffset
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = when (selectedOffset) {
                        0 -> "今天"
                        1 -> "明天"
                        -1 -> "昨天"
                        else -> DateUtils.monthDay(calendar)
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppTextDark
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${DateUtils.fullDate(calendar)} 周${DateUtils.weekdayChar(calendar)}",
                    fontSize = 13.sp,
                    color = AppTextGray
                )
            }
            // 今日训练主题徽章（循环模式休息日显示灰色「休息」徽章）
            val theme = GymRepository.themeForDate(calendar)
            val isRest = GymRepository.isRestDay(calendar)
            if (theme.isNotBlank() || isRest) {
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.Top)
                        .padding(top = 3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isRest) AppDivider.copy(alpha = 0.3f) else AppPinkSoft)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = theme.ifBlank { if (isRest) "休息" else "" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isRest) AppTextGray else AppPinkDeep,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (items.isNotEmpty()) {
                Text(
                    text = if (doneCount == items.size) "全部完成" else "$doneCount/${items.size} 完成",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (doneCount == items.size) AppPink else AppTextGray
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .weight(1f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = AppCardWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val restDay = GymRepository.isRestDay(calendar)
                    Text(
                        text = if (restDay)
                            "休息日\n好好休息，恢复也是训练的一部分"
                        else
                            "这天还没有安排训练项目\n去「设置」里添加吧",
                        fontSize = 15.sp,
                        color = AppTextGray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(4.dp))
                    items.forEachIndexed { index, exercise ->
                        val target = targetOf(exercise)
                        val doneSets = (counts[exercise.id] ?: 0).coerceIn(0, target)
                        SwipeExerciseRow(
                            exercise = exercise,
                            doneSets = doneSets,
                            targetSets = target,
                            onAdvance = {
                                val newDone = GymRepository.advanceSet(dateKey, exercise.id, target)
                                if (newDone < target) {
                                    // 还有下一组：开始组歇倒计时
                                    RestTimer.start(
                                        dateKey = dateKey,
                                        exerciseId = exercise.id,
                                        exerciseName = exercise.name,
                                        seconds = GymRepository.effectiveRest(exercise),
                                        nextSetNumber = newDone + 1
                                    )
                                } else {
                                    // 最后一组完成，取消可能在跑的组歇
                                    RestTimer.cancelFor(dateKey, exercise.id)
                                }
                            },
                            onRetreat = {
                                GymRepository.retreatSet(dateKey, exercise.id)
                                // 撤回一组：取消本次组歇
                                RestTimer.cancelFor(dateKey, exercise.id)
                            },
                            onOpenHistory = { onOpenRecord(exercise.name) },
                            onEditNote = { editingNoteId = exercise.id }
                        )
                        if (index != items.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 83.dp, end = 20.dp),
                                color = AppDivider,
                                thickness = 0.8.dp
                            )
                        }
                    }
                    Spacer(Modifier.height(if (RestTimer.state != null) 98.dp else 8.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }

      // 组歇倒计时：悬浮在底部
      RestTimerOverlay(
          modifier = Modifier
              .align(Alignment.BottomCenter)
      )
    }

    items.firstOrNull { it.id == editingNoteId }?.let { exercise ->
        ExerciseNoteDialog(
            exercise = exercise,
            onSave = { note ->
                GymRepository.updateExerciseNote(calendar, exercise.id, note)
                editingNoteId = null
            },
            onDismiss = { editingNoteId = null }
        )
    }
}

/**
 * 组歇倒计时浮层：底部滑入的悬浮卡片，带进出动画。
 */
@Composable
private fun RestTimerOverlay(modifier: Modifier = Modifier) {
    val current = RestTimer.state
    // 退出动画期间保留最后一个状态，避免卡片内容瞬间消失
    var lastState by remember { mutableStateOf<RestTimer.State?>(null) }
    LaunchedEffect(current) {
        if (current != null) lastState = current
    }

    AnimatedVisibility(
        visible = current != null,
        enter = slideInVertically(
            initialOffsetY = { it + 40 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(),
        exit = slideOutVertically(
            targetOffsetY = { it + 40 },
            animationSpec = tween(240)
        ) + fadeOut(),
        modifier = modifier
    ) {
        lastState?.let { RestTimerCard(it) }
    }
}

/**
 * 组歇倒计时卡片：
 * 左侧环形进度（点击暂停 / 继续），中间项目名与下一组提示，
 * 右侧「+15s」加时与「跳过」；结束态显示「休息结束」对勾。
 */
@Composable
private fun RestTimerCard(state: RestTimer.State) {
    val remaining = RestTimer.remainingSeconds
    val total = state.totalSeconds.coerceAtLeast(1)
    val targetFraction = if (state.finished) 1f else remaining.toFloat() / total
    val fraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(if (state.running) 420 else 220),
        label = "restFraction"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AppCardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左：环形进度（点击暂停 / 继续）
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !state.finished) { RestTimer.togglePause() },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 4.dp.toPx()
                    val inset = stroke / 2f
                    val diameter = size.minDimension - stroke
                    drawCircle(
                        color = AppPinkSoft,
                        radius = diameter / 2f,
                        center = center,
                        style = Stroke(stroke)
                    )
                    drawArc(
                        color = if (state.finished) AppGold else AppPink,
                        startAngle = -90f,
                        sweepAngle = fraction * 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(diameter, diameter),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                when {
                    state.finished -> Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = AppGold,
                        modifier = Modifier.size(24.dp)
                    )
                    !state.running -> Icon(
                        painter = painterResource(R.drawable.ic_timer),
                        contentDescription = "已暂停，点击继续",
                        tint = AppPink,
                        modifier = Modifier.size(20.dp)
                    )
                    else -> Text(
                        text = formatCountdown(remaining),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppPink
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            // 中：项目名 + 状态提示
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.finished) "休息结束" else state.exerciseName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = when {
                        state.finished -> "开始下一组吧"
                        !state.running -> "已暂停 · 点击圆环继续"
                        state.nextSetNumber > 1 -> "下一组：第 ${state.nextSetNumber} 组"
                        else -> "下一组"
                    },
                    fontSize = 12.5.sp,
                    color = if (state.finished) AppGold else AppTextGray,
                    maxLines = 1
                )
            }

            Spacer(Modifier.width(8.dp))

            // 右：+15s
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AppPinkSoft)
                    .clickable { RestTimer.addExtra() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "+15s",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppPinkDeep
                )
            }

            Spacer(Modifier.width(8.dp))

            // 右：跳过 / 关闭
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (state.finished) AppGold else AppPink)
                    .clickable { RestTimer.skip() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        if (state.finished) R.drawable.ic_close else R.drawable.ic_fast_forward
                    ),
                    contentDescription = if (state.finished) "关闭" else "跳过休息",
                    tint = AppCardWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * 可左右滑动的训练项目行 —— 集章打卡：
 * 向左滑过阈值 -> 完成一组（盖一个章），多组项目需逐组滑到设定组数才算完成；
 * 向右滑过阈值 -> 撤回一组。
 */
@Composable
private fun SwipeExerciseRow(
    exercise: Exercise,
    doneSets: Int,
    targetSets: Int,
    onAdvance: () -> Unit,
    onRetreat: () -> Unit,
    onOpenHistory: () -> Unit,
    onEditNote: () -> Unit
) {
    val completed = doneSets >= targetSets
    val advance by rememberUpdatedState(onAdvance)
    val retreat by rememberUpdatedState(onRetreat)
    val openHistory by rememberUpdatedState(onOpenHistory)
    val hasSets = exercise.sets > 0

    var offsetX by remember(exercise.id) { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { 100.dp.toPx() }

    // 盖章 / 撤回特效事件
    var stampEvent by remember(exercise.id) { mutableStateOf<StampEvent?>(null) }
    var undoMsg by remember(exercise.id) { mutableStateOf<UndoMsg?>(null) }
    var prevDone by remember(exercise.id) { mutableIntStateOf(doneSets) }

    // 轻量 tick 触感（KEYBOARD_TICK 在新 SDK 已移除，按版本选用）
    val tickHaptic = remember(view) {
        {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.GESTURE_START
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            view.performHapticFeedback(constant)
        }
    }

    LaunchedEffect(exercise.id, doneSets) {
        if (doneSets > prevDone) {
            val isFinal = doneSets >= targetSets
            stampEvent = StampEvent(doneSets, isFinal)
            if (isFinal && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                tickHaptic()
            }
        } else if (doneSets < prevDone) {
            undoMsg = UndoMsg(prevDone)
            tickHaptic()
        }
        prevDone = doneSets
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
    ) {
        val maxDragPx = with(density) { maxWidth.toPx() * 0.45f }
        val maxInfoWidth = maxWidth * 0.42f

        // 右侧：左滑露出 —— 推进 / 完成
        Box(
            modifier = Modifier
                .matchParentSize()
                .wrapContentWidth(Alignment.End)
                .width(maxWidth * 0.5f)
                .background(if (completed) AppUndoGray else AppPink),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                modifier = Modifier.padding(end = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = "完成一组",
                    tint = AppCardWhite,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when {
                        completed -> "已完成"
                        hasSets -> "第 ${doneSets + 1} 组"
                        else -> "完成"
                    },
                    color = AppCardWhite,
                    fontSize = 15.sp
                )
            }
        }

        // 左侧：右滑露出 —— 撤回（没有已完成组数时不展示）
        if (doneSets > 0) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .wrapContentWidth(Alignment.Start)
                    .width(maxWidth * 0.5f)
                    .background(AppUndoGray),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.padding(start = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_undo),
                        contentDescription = "撤回一组",
                        tint = AppCardWhite,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (hasSets) "撤一组" else "撤销",
                        color = AppCardWhite,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // 前景内容
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (hasSets) 84.dp else 72.dp)
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .background(AppCardWhite)
                .pointerInput(exercise.id, doneSets, targetSets) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val current = offsetX
                            scope.launch {
                                if (current <= -thresholdPx && doneSets < targetSets) {
                                    advance()
                                } else if (current >= thresholdPx && doneSets > 0) {
                                    retreat()
                                }
                                animate(
                                    initialValue = current,
                                    targetValue = 0f,
                                    animationSpec = tween(220)
                                ) { value, _ -> offsetX = value }
                            }
                        },
                        onDragCancel = { offsetX = 0f }
                    ) { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount).coerceIn(-maxDragPx, maxDragPx)
                    }
                }
                .pointerInput(exercise.id) {
                    detectTapGestures(onTap = { openHistory() })
                }
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SetBadge(done = doneSets, target = targetSets, completed = completed)
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    fontSize = 16.sp,
                    color = if (completed) AppCompletedGray else AppTextDark,
                    textDecoration = if (completed) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                ExerciseNotePreview(exercise, onEditNote)
            }
            Spacer(Modifier.width(8.dp))
            Column(
                modifier = Modifier.widthIn(max = maxInfoWidth),
                horizontalAlignment = Alignment.End
            ) {
                val info = buildAnnotatedString {
                    exercise.weightKg?.let {
                        withStyle(SpanStyle(color = if (completed) AppCompletedGray else AppPink)) {
                            append("${formatWeight(it)}kg")
                        }
                    }
                    if (exercise.detail.isNotBlank()) {
                        if (exercise.weightKg != null) append("  ")
                        withStyle(SpanStyle(color = if (completed) AppCompletedGray else AppTextGray)) {
                            append(exercise.detail)
                        }
                    }
                }
                if (info.isNotEmpty()) {
                    Text(text = info, fontSize = 14.sp, textAlign = TextAlign.End)
                }
                if (hasSets && targetSets <= 8) {
                    if (info.isNotEmpty()) Spacer(Modifier.height(7.dp))
                    SetPips(total = targetSets, done = doneSets, completed = completed)
                }
            }
        }

        // 特效层（最上方，不拦截手势）
        Box(Modifier.matchParentSize()) {
            StampEffectLayer(stampEvent)
            UndoLabelLayer(undoMsg, hasSets)
        }
    }
}

@Composable
private fun ExerciseNotePreview(exercise: Exercise, onEdit: () -> Unit) {
    val hasNote = exercise.note.isNotBlank()
    Row(
        modifier = Modifier
            .heightIn(min = 28.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = if (hasNote) "编辑备注" else "添加备注",
                onClick = onEdit
            ),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_note),
            contentDescription = "${exercise.name}的器材备注",
            tint = if (hasNote) AppPinkDeep else AppTextGray,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = exercise.note.ifBlank { "备注" },
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = if (hasNote) AppTextDark.copy(alpha = 0.72f) else AppTextGray,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 左侧徽章：
 * 未开始 -> 哑铃；进行中 -> 进度环 + "已做/总组数"；全部完成 -> 对勾。
 */
@Composable
private fun SetBadge(done: Int, target: Int, completed: Boolean) {
    Box(
        modifier = Modifier.size(52.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(if (completed) AppDivider else AppPinkSoft)
        )
        if (!completed && done > 0) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 4.dp.toPx()
                val inset = stroke / 2f
                val diameter = size.minDimension - stroke
                drawCircle(
                    color = AppDivider,
                    radius = diameter / 2f,
                    center = center,
                    style = Stroke(stroke)
                )
                drawArc(
                    color = AppPink,
                    startAngle = -90f,
                    sweepAngle = done.toFloat() / target * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(diameter, diameter),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        when {
            completed -> Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = "已完成",
                tint = AppCompletedGray,
                modifier = Modifier.size(25.dp)
            )
            done == 0 -> Icon(
                painter = painterResource(R.drawable.ic_dumbbell),
                contentDescription = null,
                tint = AppPink,
                modifier = Modifier.size(26.dp)
            )
            else -> Text(
                text = "$done/$target",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AppPink
            )
        }
    }
}

/**
 * 右侧组点：完成的实心填充并弹跳，未完成的空心描边。
 */
@Composable
private fun SetPips(total: Int, done: Int, completed: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(total) { index ->
            val filled = index < done
            val scale by animateFloatAsState(
                targetValue = if (filled) 1f else 0.55f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "pip"
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(CircleShape)
                    .background(
                        if (filled) {
                            if (completed) AppCompletedGray else AppPink
                        } else {
                            Color.Transparent
                        }
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (filled) {
                            Color.Transparent
                        } else if (completed) {
                            AppCompletedGray
                        } else {
                            AppPink.copy(alpha = 0.5f)
                        },
                        shape = CircleShape
                    )
            )
        }
    }
}

// ---------------- 盖章特效 ----------------

private data class StampEvent(val setNumber: Int, val final: Boolean)

private data class Particle(
    val angle: Float,
    val distance: Float,
    val radiusDp: Float,
    val gold: Boolean
)

/**
 * 盖章特效层：印章旋转砸下 + 冲击波 + 标签上飘；
 * 最后一组额外有金色扫光和金粉粒子迸发。
 */
@Composable
private fun StampEffectLayer(event: StampEvent?) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(event) {
        if (event != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(700))
        }
    }
    if (event == null) return
    val p = progress.value
    val mainColor = if (event.final) AppGold else AppPink

    Box(Modifier.fillMaxSize()) {
        // 金色扫光
        if (event.final) {
            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = sin(p * PI).toFloat() * 0.22f }
                    .fillMaxSize()
                    .background(AppGold)
            )
        }

        // 金粉粒子
        if (event.final) {
            FinalParticles(p)
        }

        // 锚点：徽章中心（左 padding 18 + 半径 26 = 44dp）
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp)
                .size(52.dp)
        ) {
            // 冲击波光环
            val ringScale = 0.3f + p * 1.4f
            val ringAlpha = (1f - p).coerceIn(0f, 1f)
            Canvas(Modifier.fillMaxSize()) {
                val strokeWidth = 2.5.dp.toPx()
                drawCircle(
                    color = mainColor,
                    radius = (size.minDimension / 2f) * ringScale,
                    style = Stroke(strokeWidth),
                    alpha = ringAlpha * 0.9f
                )
            }

            // 印章
            val stampScale = when {
                p < 0.16f -> 1.75f + (0.92f - 1.75f) * (p / 0.16f)
                p < 0.4f -> 0.92f + (1.06f - 0.92f) * ((p - 0.16f) / 0.24f)
                else -> 1.06f + (1f - 1.06f) * ((p - 0.4f) / 0.6f)
            }
            val stampRotation = (-16f + p * 120f).coerceAtMost(0f)
            val stampAlpha = when {
                p < 0.08f -> p / 0.08f
                p > 0.78f -> (1f - (p - 0.78f) / 0.22f).coerceAtLeast(0f)
                else -> 1f
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = stampScale
                        scaleY = stampScale
                        rotationZ = stampRotation
                        alpha = stampAlpha
                    }
                    .clip(CircleShape)
                    .background(mainColor)
                    .border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (event.final) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                } else {
                    Text(
                        text = "${event.setNumber}",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // 上飘标签
            val labelAlpha = if (p < 0.2f) 1f else (1f - (p - 0.2f) / 0.8f).coerceAtLeast(0f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        translationY = with(density) { (-(18f + 34f * p)).dp.toPx() }
                        alpha = labelAlpha
                    }
            ) {
                Text(
                    text = if (event.final) "最后一组 · 完成" else "第 ${event.setNumber} 组",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (event.final) AppGold else AppPinkDeep
                )
            }
        }
    }
}

/** 集齐瞬间的金粉粒子迸发。 */
@Composable
private fun FinalParticles(p: Float) {
    val particles = remember {
        List(16) {
            Particle(
                angle = kotlin.random.Random.nextFloat() * (2f * PI.toFloat()),
                distance = 0.6f + kotlin.random.Random.nextFloat() * 0.45f,
                radiusDp = 2.2f + kotlin.random.Random.nextFloat() * 2.6f,
                gold = kotlin.random.Random.nextFloat() > 0.45f
            )
        }
    }
    val eased = 1f - (1f - p) * (1f - p)
    Canvas(Modifier.fillMaxSize()) {
        val center = Offset(44.dp.toPx(), size.height / 2f)
        val maxDist = 54.dp.toPx()
        particles.forEach { particle ->
            val r = maxDist * particle.distance * eased
            val pos = Offset(
                center.x + (cos(particle.angle) * r).toFloat(),
                center.y + (sin(particle.angle) * r).toFloat()
            )
            drawCircle(
                color = if (particle.gold) AppGold else AppPink,
                radius = particle.radiusDp.dp.toPx() * (1f - p * 0.4f),
                center = pos,
                alpha = 1f - p
            )
        }
    }
}

// ---------------- 撤回特效 ----------------

private data class UndoMsg(val setNumber: Int)

/** 撤回一组时，灰色小标签从徽章处向下飘并淡出。 */
@Composable
private fun UndoLabelLayer(msg: UndoMsg?, hasSets: Boolean) {
    val density = LocalDensity.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(msg) {
        if (msg != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(560))
        }
    }
    if (msg == null) return
    val p = progress.value
    val alpha = if (p < 0.15f) 1f else (1f - (p - 0.15f) / 0.85f).coerceAtLeast(0f)

    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp)
                .size(52.dp)
                .graphicsLayer {
                    translationY = with(density) { (24f + 26f * p).dp.toPx() }
                    this.alpha = alpha
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .border(0.8.dp, AppDivider, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (hasSets) "撤回第 ${msg.setNumber} 组" else "已撤销",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppUndoGray
                )
            }
        }
    }
}
