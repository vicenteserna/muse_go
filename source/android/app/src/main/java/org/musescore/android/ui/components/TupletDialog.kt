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
 * TupletDialog.kt - 连音对话框
 *
 * 对应桌面版 TupletDialog。指定:在 N 个 X 分音符的时值内,演奏 M 个 Y 分音符。
 * 调用 onCreate(N, M) 触发连音创建。
 *
 * Stub 模式:仅生成回调,真实连音插入由 native 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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

/**
 * 连音对话框 Composable。
 *
 * @param onCreate  确认回调,参数为 (N 个时值单位, M 个连音数)
 * @param onDismiss 取消回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TupletDialog(
    onCreate: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var n by remember { mutableStateOf("2") }
    var m by remember { mutableStateOf("3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("连音") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                Text("在 N 个音符的时值内,演奏 M 个等分音符", style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("N", modifier = Modifier.padding(end = Dimensions.DEFAULT_PADDING.dp))
                    OutlinedTextField(
                        value = n,
                        onValueChange = { n = it.filter { c -> c.isDigit() } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("M", modifier = Modifier.padding(end = Dimensions.DEFAULT_PADDING.dp))
                    OutlinedTextField(
                        value = m,
                        onValueChange = { m = it.filter { c -> c.isDigit() } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text("常见:三连音(2→3)、五连音(4→5)、六连音(4→6)", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onCreate(n.toIntOrNull() ?: 2, m.toIntOrNull() ?: 3)
            }) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
