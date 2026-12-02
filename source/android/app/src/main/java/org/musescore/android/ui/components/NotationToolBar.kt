// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - NotationToolBar
 *
 * 对应桌面版 src/notation/qml/MuseScore/NotationScene/NotationToolBar.qml。
 *
 * 谱面顶部工具栏:撤销/重做 + 复制/粘贴/剪切 + 音符输入开关 + 视图模式 + 放大缩小。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.EditMode
import org.musescore.android.ui.score.ScoreEditViewModel
import org.musescore.android.ui.theme.Dimensions

/**
 * 谱面顶部工具栏。
 *
 * @param viewModel 编辑状态
 * @param onUndo / onRedo / onCopy / onPaste / onCut 桥接(由调用方提供)
 */
@Composable
fun NotationToolBar(
    viewModel: ScoreEditViewModel,
    onCopy: () -> Unit = {},
    onPaste: () -> Unit = {},
    onCut: () -> Unit = {},
) {
    val editMode by viewModel.editMode.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Dimensions.DEFAULT_PADDING.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
        ) {
            IconButton(onClick = { viewModel.undo() }, enabled = canUndo) {
                Icon(Icons.Default.Undo, contentDescription = "撤销")
            }
            IconButton(onClick = { viewModel.redo() }, enabled = canRedo) {
                Icon(Icons.Default.Redo, contentDescription = "重做")
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Default.ContentCopy, contentDescription = "复制")
            }
            IconButton(onClick = onPaste) {
                Icon(Icons.Default.ContentPaste, contentDescription = "粘贴")
            }
            IconButton(onClick = onCut) {
                Icon(Icons.Default.ContentCut, contentDescription = "剪切")
            }
            IconButton(onClick = { viewModel.toggleNoteInput() }) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "音符输入模式",
                    tint = if (editMode == EditMode.NOTE_INPUT)
                        MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = if (editMode == EditMode.NOTE_INPUT) "音符输入" else "选择",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(8.dp),
            )
            IconButton(onClick = { /* TODO: 多谱面切换 */ }) {
                Icon(Icons.AutoMirrored.Filled.List, contentDescription = "谱面切换")
            }
        }
    }
}
