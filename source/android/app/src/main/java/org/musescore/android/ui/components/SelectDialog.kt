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
 * SelectDialog.kt - 通用选择对话框
 *
 * 对应桌面版 SelectDialog。提供"全选同类"范围选择:
 *  - 同节拍
 *  - 同声部
 *  - 同小节
 *  - 同谱表
 *  - 同元素类型
 *
 * Stub 模式:仅回调选择 ID,真实选择由 native 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

private val SELECT_OPTIONS = listOf(
    "sameRhythm" to "同节拍",
    "sameVoice" to "同声部",
    "sameMeasure" to "同小节",
    "sameStaff" to "同谱表",
    "sameElementType" to "同元素类型",
)

/**
 * 通用选择对话框 Composable。
 *
 * @param onSelect  确认回调,参数为选择 ID
 * @param onDismiss 取消回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectDialog(
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember { mutableStateOf("sameRhythm") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择范围") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                SELECT_OPTIONS.forEach { (id, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(selected = selected == id, onClick = { selected = id }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == id, onClick = null)
                        Text(label, modifier = Modifier.padding(start = Dimensions.DEFAULT_PADDING.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSelect(selected)
                onDismiss()
            }) { Text("选择") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
