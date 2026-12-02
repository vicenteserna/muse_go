/*
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * muses_go - Android port of MuseScore Studio
 * https://github.com/musescore/MuseScore (upstream, GPL-3.0)
 *
 * Copyright (C) 2026 muses_go contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3 as
 * published by the Free Software Foundation.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
/**
 * UndoHistorySheet.kt - 撤销历史
 *
 * 显示当前 undoStack(从新到旧),每项使用 ListItem 展示。点击列表项可回退到
 * 该历史点。
 *
 * Stub 模式:数据来自 ScoreEditViewModel.undoStack,真实历史树由 native
 * 接入后激活。
 *
 * @see org.musescore.android.ui.score.ScoreEditViewModel.undoStack
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.ScoreEditViewModel
import org.musescore.android.ui.theme.Dimensions

/**
 * 撤销历史弹层 Composable。
 *
 * @param viewModel 谱面编辑 ViewModel
 * @param onDismiss 关闭弹层回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UndoHistorySheet(
    viewModel: ScoreEditViewModel,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val undoStack by viewModel.undoStack.collectAsState()
    val reversed = undoStack.asReversed() // 从新到旧

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimensions.DEFAULT_PADDING.dp),
            verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
        ) {
            Text("撤销历史(${undoStack.size})", style = MaterialTheme.typography.titleMedium)
            LazyColumn(
                contentPadding = PaddingValues(vertical = Dimensions.DEFAULT_PADDING.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(reversed) { idx, action ->
                    ListItem(
                        leadingContent = {
                            Icon(Icons.Default.History, contentDescription = null)
                        },
                        headlineContent = { Text(action) },
                        supportingContent = {
                            Text(
                                if (idx == 0) "最新" else "第 ${idx + 1} 步前",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                    )
                }
            }
        }
    }
}
