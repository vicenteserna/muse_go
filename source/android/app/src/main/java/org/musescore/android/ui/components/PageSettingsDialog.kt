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
 * PageSettingsDialog.kt - 页面设置
 *
 * 对应桌面版 PageSettings。配置:
 *  - 页面尺寸(下拉)
 *  - 方向(纵向 / 横向)
 *  - 边距(上 / 下 / 左 / 右)
 *  - 缩放
 *
 * Stub 模式:仅本地状态,真实页面参数由 native 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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

private val PAGE_SIZES = listOf("A4 (210×297)", "A3 (297×420)", "Letter (8.5×11in)", "Legal (8.5×14in)")
private val ORIENTATIONS = listOf("纵向", "横向")

/**
 * 页面设置对话框 Composable。
 *
 * @param onDismiss 关闭回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageSettingsDialog(onDismiss: () -> Unit) {
    var size by remember { mutableStateOf(PAGE_SIZES.first()) }
    var sizeExpanded by remember { mutableStateOf(false) }
    var orientation by remember { mutableStateOf(ORIENTATIONS[0]) }
    var marginTop by remember { mutableStateOf("10") }
    var marginBottom by remember { mutableStateOf("10") }
    var marginLeft by remember { mutableStateOf("15") }
    var marginRight by remember { mutableStateOf("15") }
    var scaling by remember { mutableStateOf(1.0f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("页面设置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                Text("页面尺寸", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { sizeExpanded = true }) { Text(size) }
                DropdownMenu(expanded = sizeExpanded, onDismissRequest = { sizeExpanded = false }) {
                    PAGE_SIZES.forEach { s ->
                        DropdownMenuItem(text = { Text(s) }, onClick = { size = s; sizeExpanded = false })
                    }
                }
                Text("方向", style = MaterialTheme.typography.labelLarge)
                ORIENTATIONS.forEach { o ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(selected = orientation == o, onClick = { orientation = o }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = orientation == o, onClick = null)
                        Text(o, modifier = Modifier.padding(start = Dimensions.DEFAULT_PADDING.dp))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                    OutlinedTextField(value = marginTop, onValueChange = { marginTop = it.filter { c -> c.isDigit() } }, label = { Text("上 mm") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = marginBottom, onValueChange = { marginBottom = it.filter { c -> c.isDigit() } }, label = { Text("下 mm") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                    OutlinedTextField(value = marginLeft, onValueChange = { marginLeft = it.filter { c -> c.isDigit() } }, label = { Text("左 mm") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = marginRight, onValueChange = { marginRight = it.filter { c -> c.isDigit() } }, label = { Text("右 mm") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("缩放: ${(scaling * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                Slider(value = scaling, onValueChange = { scaling = it }, valueRange = 0.5f..2f)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("应用") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
