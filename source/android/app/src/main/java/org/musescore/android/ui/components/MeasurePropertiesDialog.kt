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
 * MeasurePropertiesDialog.kt - 小节属性
 *
 * 对应桌面版 MeasureProperties。展示与编辑单个小节的属性:
 *  - 实际长度(Actual duration)
 *  - 是否不规则(Nominal duration != Actual)
 *  - 拉伸(Stretch)
 *  - Repeat Count(重复次数)
 *
 * Stub 模式:仅本地状态,真实属性修改由 native 接入后激活。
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

/**
 * 小节属性对话框 Composable。
 *
 * @param measureIndex 目标小节索引(0-based 或 1-based 由调用方约定)
 * @param onDismiss    关闭回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurePropertiesDialog(
    measureIndex: Int,
    onDismiss: () -> Unit,
) {
    var actual by remember { mutableStateOf("4/4") }
    var irregular by remember { mutableStateOf(false) }
    var stretch by remember { mutableStateOf("1.0") }
    var repeatCount by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("小节属性 #${measureIndex + 1}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                OutlinedTextField(
                    value = actual,
                    onValueChange = { actual = it },
                    label = { Text("实际长度") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("不规则小节", modifier = Modifier.weight(1f))
                    Switch(checked = irregular, onCheckedChange = { irregular = it })
                }
                OutlinedTextField(
                    value = stretch,
                    onValueChange = { stretch = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("拉伸 (Stretched)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = repeatCount,
                    onValueChange = { repeatCount = it.filter { c -> c.isDigit() } },
                    label = { Text("Repeat Count") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Stub 模式:实际属性由 native 接入后激活", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("应用") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
