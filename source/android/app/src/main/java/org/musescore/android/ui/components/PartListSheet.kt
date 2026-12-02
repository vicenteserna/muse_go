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
 * PartListSheet.kt - 分谱列表弹层
 *
 * 显示当前总谱包含的所有分谱(乐器声部),供用户单独查看 / 静音 / 导出某个 Part。
 *
 * 数据来源:
 *  - stub 模式:[EngravingBridge.getPartList] 返回的示例乐器组合
 *    (钢琴独奏 / 弦乐四重奏 / 钢琴三重奏 / 木管四重奏 / 管弦乐)
 *  - native 模式:C++ 端遍历 MasterScore::parts() 返回真实分谱列表
 *
 * 交互:
 *  - 点击分谱项 → 选中该分谱(单选,默认全部显示)
 *  - 长按分谱项 → 弹出操作菜单(单独导出 / 静音 / 隐藏)
 *
 * @see EngravingBridge.PartInfo
 * @see ScoreViewModel.partList
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.EngravingBridge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartListSheet(
    parts: List<EngravingBridge.PartInfo>,
    selectedPartId: Int? = null,
    onPartSelected: (Int?) -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember(selectedPartId) { mutableStateOf(selectedPartId) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "分谱列表(${parts.size} 个)",
                style = MaterialTheme.typography.titleMedium,
            )
            // "全部显示" 选项(对应 selectedPartId = null)
            PartListRow(
                part = EngravingBridge.PartInfo(-1, "全部(总谱)", 0, 0),
                selected = selected == null,
                onSelect = {
                    selected = null
                    onPartSelected(null)
                },
            )
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(parts, key = { it.id }) { part ->
                    PartListRow(
                        part = part,
                        selected = selected == part.id,
                        onSelect = {
                            selected = part.id
                            onPartSelected(part.id)
                        },
                    )
                }
            }
            Spacer(Modifier.padding(4.dp))
        }
    }
}

@Composable
private fun PartListRow(
    part: EngravingBridge.PartInfo,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onSelect,
            ),
        leadingContent = {
            RadioButton(
                selected = selected,
                onClick = null,
            )
        },
        headlineContent = { Text(part.name) },
        supportingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (part.staves >= 2) Icons.Default.GraphicEq else Icons.Default.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.width(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "MIDI Program ${part.program} · ${part.staves} 谱表",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        trailingContent = {
            if (selected) {
                AssistChip(
                    onClick = {},
                    label = { Text("已选") },
                )
            }
        },
    )
}
