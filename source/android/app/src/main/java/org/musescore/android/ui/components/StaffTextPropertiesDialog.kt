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
 * StaffTextPropertiesDialog.kt - 员工文本属性对话框
 *
 * 对应桌面版 StaffTextProperties。编辑员工文本属性:
 *  - 文本内容
 *  - 字体大小
 *  - 对齐方式
 *
 * Stub 模式:仅本地状态,真实属性修改由 native 接入后激活。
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
import androidx.compose.material3.Slider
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

private val ALIGNMENTS = listOf("左", "中", "右")

/**
 * 员工文本属性对话框 Composable。
 *
 * @param onDismiss 关闭回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffTextPropertiesDialog(onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    var fontSize by remember { mutableStateOf(12f) }
    var align by remember { mutableStateOf(ALIGNMENTS[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("员工文本属性") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("文本内容") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("字号: ${fontSize.toInt()} pt", style = MaterialTheme.typography.bodySmall)
                Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 6f..48f)
                Text("对齐", style = MaterialTheme.typography.labelLarge)
                ALIGNMENTS.forEach { a ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(selected = align == a, onClick = { align = a }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = align == a, onClick = null)
                        Text(a, modifier = Modifier.padding(start = Dimensions.DEFAULT_PADDING.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("应用") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
