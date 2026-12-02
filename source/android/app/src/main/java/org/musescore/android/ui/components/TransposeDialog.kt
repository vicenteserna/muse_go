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
 * TransposeDialog.kt - 移调对话框
 *
 * 对应桌面版 TransposeDialog。提供三种移调模式:
 *  - 按音程
 *  - 按半音
 *  - 按调号
 *
 * 同时选择方向(向上 / 向下)以及是否保留调号(useKeySig)。
 *
 * Stub 模式:仅生成 [TransposeOptions] 回调,真实移调由 native 接入后激活。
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
import androidx.compose.material3.Switch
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

/** 移调参数。 */
data class TransposeOptions(
    val byInterval: Boolean,
    val semitones: Int,
    val direction: String,
    val useKeySig: Boolean,
)

private val MODES = listOf("按音程", "按半音", "按调号")
private val DIRECTIONS = listOf("向上", "向下")

/**
 * 移调对话框 Composable。
 *
 * @param onTranspose 确认回调,参数为 [TransposeOptions]
 * @param onDismiss   取消回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransposeDialog(
    onTranspose: (TransposeOptions) -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember { mutableStateOf(MODES[1]) }
    var direction by remember { mutableStateOf(DIRECTIONS[0]) }
    var amount by remember { mutableStateOf("2") }
    var useKeySig by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("移调") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                Text("模式", style = MaterialTheme.typography.labelLarge)
                MODES.forEach { m ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(selected = mode == m, onClick = { mode = m }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = mode == m, onClick = null)
                        Text(m, modifier = Modifier.padding(start = Dimensions.DEFAULT_PADDING.dp))
                    }
                }
                Text("方向", style = MaterialTheme.typography.labelLarge)
                DIRECTIONS.forEach { d ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(selected = direction == d, onClick = { direction = d }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = direction == d, onClick = null)
                        Text(d, modifier = Modifier.padding(start = Dimensions.DEFAULT_PADDING.dp))
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() || c == '-' } },
                    label = { Text("数量(半音/音程)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("保留调号", modifier = Modifier.weight(1f))
                    Switch(checked = useKeySig, onCheckedChange = { useKeySig = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = amount.toIntOrNull() ?: 0
                val semis = if (direction == "向下") -kotlin.math.abs(n) else kotlin.math.abs(n)
                onTranspose(TransposeOptions(byInterval = mode == "按音程", semitones = semis, direction = direction, useKeySig = useKeySig))
            }) { Text("移调") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
