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
 * EditGridSizeDialog.kt - 网格大小对话框
 *
 * 编辑吸附网格大小(范围 0.1 - 5.0),影响音符输入时的吸附精度。
 *
 * Stub 模式:仅回调浮点数,真实吸附行为由 native 接入后激活。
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

/**
 * 网格大小对话框 Composable。
 *
 * @param onSet     确认回调,参数为网格大小(0.1 - 5.0)
 * @param onDismiss 取消回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditGridSizeDialog(
    onSet: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf("1.0") }
    var sliderValue by remember { mutableStateOf(1.0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("网格大小") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                Text("范围:0.1 - 5.0", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = value,
                    onValueChange = {
                        val filtered = it.filter { c -> c.isDigit() || c == '.' }
                        value = filtered
                        filtered.toFloatOrNull()?.let { f ->
                            if (f in 0.1f..5.0f) sliderValue = f
                        }
                    },
                    label = { Text("网格大小") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("当前: ${"%.2f".format(sliderValue)}", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = sliderValue,
                    onValueChange = {
                        sliderValue = it
                        value = "%.2f".format(it)
                    },
                    valueRange = 0.1f..5.0f,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSet(sliderValue)
                onDismiss()
            }) { Text("应用") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
