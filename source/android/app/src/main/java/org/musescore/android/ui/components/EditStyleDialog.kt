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
 * EditStyleDialog.kt - 全局样式编辑器
 *
 * 对应桌面版 EditStyle。通过 AlertDialog + TabRow 分组展示样式选项:
 *  - 临时音
 *  - 连音
 *  - 谱号/调号/拍号
 *  - 指板
 *
 * 每个 Tab 至少包含 3 个 Switch / Slider,用于演示样式控制能力。
 *
 * Stub 模式:仅本地状态,真实样式持久化由 native 接入后激活。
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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

private val TABS = listOf("临时音", "连音", "谱号/调号/拍号", "指板")

/**
 * 全局样式编辑器 Composable。
 *
 * @param onDismiss 关闭对话框回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditStyleDialog(onDismiss: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    var s1 by remember { mutableStateOf(true) }
    var s2 by remember { mutableStateOf(false) }
    var s3 by remember { mutableStateOf(true) }
    var v1 by remember { mutableStateOf(0.5f) }
    var v2 by remember { mutableStateOf(0.7f) }
    var v3 by remember { mutableStateOf(0.3f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("全局样式") },
        text = {
            Column {
                TabRow(selectedTabIndex = tab) {
                    TABS.forEachIndexed { idx, name ->
                        Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(name) })
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimensions.DEFAULT_PADDING.dp),
                    verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("选项 1", modifier = Modifier.weight(1f))
                        Switch(checked = s1, onCheckedChange = { s1 = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("选项 2", modifier = Modifier.weight(1f))
                        Switch(checked = s2, onCheckedChange = { s2 = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("选项 3", modifier = Modifier.weight(1f))
                        Switch(checked = s3, onCheckedChange = { s3 = it })
                    }
                    Text("数值 1: ${(v1 * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(value = v1, onValueChange = { v1 = it })
                    Text("数值 2: ${(v2 * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(value = v2, onValueChange = { v2 = it })
                    Text("数值 3: ${(v3 * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(value = v3, onValueChange = { v3 = it })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("确定") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
