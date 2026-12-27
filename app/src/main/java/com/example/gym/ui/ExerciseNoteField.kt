package com.example.gym.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gym.R
import com.example.gym.data.Exercise
import com.example.gym.ui.theme.AppCardWhite
import com.example.gym.ui.theme.AppTextDark
import com.example.gym.ui.theme.AppTextGray

@Composable
internal fun ExerciseNoteField(
    value: String,
    onValueChange: (String) -> Unit,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("器材备注（可选）") },
        placeholder = { Text("如插销第 6 孔，座椅第 3 档") },
        minLines = minLines,
        maxLines = 4,
        trailingIcon = if (value.isEmpty()) null else {
            {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "清空备注",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    )
}

@Composable
internal fun ExerciseNoteDialog(
    exercise: Exercise,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by rememberSaveable(exercise.id) { mutableStateOf(exercise.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppCardWhite,
        title = { Text(exercise.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExerciseNoteField(value = draft, onValueChange = { draft = it }, minLines = 3)
                Text(
                    text = "下次练这项时显示，同名项目互不影响。",
                    fontSize = 13.sp,
                    color = AppTextDark.copy(alpha = 0.7f)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = AppTextGray) }
        }
    )
}
