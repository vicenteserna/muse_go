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
 * RealizeHarmonyDialog.kt - 实现和声对话框
 *
 * 对应桌面版 RealizeHarmonyDialog。把和弦符号(Chord Symbol)转换为实际声部音符。
 * 配置选项:
 *  - Voice leading(声部进行)
 *  - Chord mode(和弦模式:Literal / Simplified)
 *  - Rootless(无根音)
 *
 * Stub 模式:仅生成 [RealizeOptions] 回调,真实和声实现由 native 接入后激活。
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

/** 和声实现参数。 */
data class RealizeOptions(
    val voiceLeading: String,
    val chordMode: String,
    val rootless: Boolean,
)

private val VOICE_LEADINGS = listOf("自动", "近邻", "合唱风格")
private val CHORD_MODES = listOf("Literal", "Simplified")

/**
 * 实现和声对话框 Composable。
 *
 * @param onOptions 确认回调,参数为 [RealizeOptions]
 * @param onDismiss 取消回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealizeHarmonyDialog(
    onOptions: (RealizeOptions) -> Unit,
    onDismiss: () -> Unit,
) {
    var vl by remember { mutableStateOf(VOICE_LEADINGS[0]) }
    var mode by remember { mutableStateOf(CHORD_MODES[0]) }
    var rootless by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("实现和声") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                Text("声部进行", style = MaterialTheme.typography.labelLarge)
                VOICE_LEADINGS.forEach { v ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(selected = vl == v, onClick = { vl = v }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = vl == v, onClick = null)
                        Text(v, modifier = Modifier.padding(start = Dimensions.DEFAULT_PADDING.dp))
                    }
                }
                Text("和弦模式", style = MaterialTheme.typography.labelLarge)
                CHORD_MODES.forEach { c ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(selected = mode == c, onClick = { mode = c }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = mode == c, onClick = null)
                        Text(c, modifier = Modifier.padding(start = Dimensions.DEFAULT_PADDING.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("无根音 (Rootless)", modifier = Modifier.weight(1f))
                    Switch(checked = rootless, onCheckedChange = { rootless = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onOptions(RealizeOptions(vl, mode, rootless))
                onDismiss()
            }) { Text("实现") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
