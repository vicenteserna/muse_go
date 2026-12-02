// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - NoteInputBar
 *
 * 对应桌面版 src/notation/qml/MuseScore/NotationScene/NoteInputBar.qml。
 *
 * 音符输入模式工具栏:时值选择 / 升降号 / 声部 / 增加点 / 连音。
 * 当 [ScoreEditViewModel.editMode] == NOTE_INPUT 时显示。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explicit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.EditMode
import org.musescore.android.ui.score.NoteDuration
import org.musescore.android.ui.score.ScoreEditViewModel
import org.musescore.android.ui.theme.Dimensions

/**
 * 音符输入栏。仅在 NOTE_INPUT 模式下显示。
 *
 * @param viewModel 编辑状态 ViewModel
 */
@Composable
fun NoteInputBar(viewModel: ScoreEditViewModel) {
    val editMode by viewModel.editMode.collectAsState()
    if (editMode != EditMode.NOTE_INPUT) return

    val duration by viewModel.currentDuration.collectAsState()
    val accidental by viewModel.currentAccidental.collectAsState()
    val voice by viewModel.currentVoice.collectAsState()

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(Dimensions.DEFAULT_PADDING.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
        ) {
            // 时值选择
            NoteDuration.values().forEach { d ->
                AssistChip(
                    onClick = { viewModel.setDuration(d) },
                    label = { Text(d.label.take(2)) },
                    leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null) },
                    colors = if (duration == d) AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        labelColor = MaterialTheme.colorScheme.onPrimary,
                    ) else AssistChipDefaults.assistChipColors(),
                )
            }

            // 临时音
            AssistChip(
                onClick = { viewModel.setAccidental(-1) },
                label = { Text("♭") },
                leadingIcon = { Icon(Icons.Default.Restaurant, contentDescription = "降号") },
                colors = if (accidental == -1) AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ) else AssistChipDefaults.assistChipColors(),
            )
            AssistChip(
                onClick = { viewModel.setAccidental(0) },
                label = { Text("♮") },
                leadingIcon = { Icon(Icons.Default.Tune, contentDescription = "还原") },
                colors = if (accidental == 0) AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ) else AssistChipDefaults.assistChipColors(),
            )
            AssistChip(
                onClick = { viewModel.setAccidental(1) },
                label = { Text("♯") },
                leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = "升号") },
                colors = if (accidental == 1) AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ) else AssistChipDefaults.assistChipColors(),
            )

            // 增加点
            AssistChip(
                onClick = { /* TODO: toggle dot */ },
                label = { Text("•") },
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = "附点") },
            )

            // 连音
            AssistChip(
                onClick = { /* TODO: tuplet dialog */ },
                label = { Text("连音") },
                leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = "连音") },
            )

            // 休止符
            AssistChip(
                onClick = { /* TODO: insert rest */ },
                label = { Text("休止") },
                leadingIcon = { Icon(Icons.Default.Pause, contentDescription = "休止符") },
            )

            // 声部选择(4 个)
            (0..3).forEach { v ->
                AssistChip(
                    onClick = { viewModel.setVoice(v) },
                    label = { Text("${v + 1}") },
                    leadingIcon = { Icon(Icons.Default.Numbers, contentDescription = "声部 ${v + 1}") },
                    colors = if (voice == v) AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        labelColor = MaterialTheme.colorScheme.onPrimary,
                    ) else AssistChipDefaults.assistChipColors(),
                )
            }

            // 退出输入模式
            AssistChip(
                onClick = { viewModel.setEditMode(EditMode.SELECT) },
                label = { Text("退出输入") },
                leadingIcon = { Icon(Icons.Default.Repeat, contentDescription = "退出") },
            )

            // 显式输入模式提示
            AssistChip(
                onClick = { /* TODO: explicit mode */ },
                label = { Text("显式") },
                leadingIcon = { Icon(Icons.Default.Explicit, contentDescription = "显式输入") },
            )
        }
    }
}
