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
 * InsertMeasuresDialog.kt - 插入小节对话框
 *
 * 在指定位置插入 N 个空小节。位置可选:在前面 / 在后面 / 在末尾。
 *
 * Stub 模式:仅回调数字,真实插入由 native 接入后激活。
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
import androidx.compose.material3.OutlinedTextField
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

private val POSITIONS = listOf("before" to "在前面", "after" to "在后面", "end" to "在末尾")

/**
 * 插入小节对话框 Composable。
 *
 * @param onInsert  确认回调,参数为要插入的小节数量
 * @param onDismiss 取消回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsertMeasuresDialog(
    onInsert: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var count by remember { mutableStateOf("1") }
    var position by remember { mutableStateOf("after") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("插入小节") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                OutlinedTextField(
                    value = count,
                    onValueChange = { count = it.filter { c -> c.isDigit() } },
                    label = { Text("插入数量") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("位置", style = MaterialTheme.typography.labelLarge)
                POSITIONS.forEach { (id, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(selected = position == id, onClick = { position = id }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = position == id, onClick = null)
                        Text(label, modifier = Modifier.padding(start = Dimensions.DEFAULT_PADDING.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onInsert(count.toIntOrNull()?.coerceAtLeast(1) ?: 1)
                onDismiss()
            }) { Text("插入") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
