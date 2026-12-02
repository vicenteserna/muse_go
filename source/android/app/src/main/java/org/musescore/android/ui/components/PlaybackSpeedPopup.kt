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
 * PlaybackSpeedPopup.kt - 播放速度弹窗
 *
 * 通过 Slider(40-240 BPM)或预设按钮(50 / 75 / 100 / 120 / 150 / 200)
 * 选择回放速度。当前 BPM 由 [currentBpm] 传入。
 *
 * Stub 模式:仅返回数字,真实速度应用由 AudioBridge 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

private val PRESETS = listOf(50, 75, 100, 120, 150, 200)

/**
 * 播放速度弹窗 Composable。
 *
 * @param currentBpm 当前 BPM
 * @param onSelect   选中回调,参数为目标 BPM
 * @param onDismiss  关闭回调
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PlaybackSpeedPopup(
    currentBpm: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var bpm by remember { mutableStateOf(currentBpm.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("播放速度") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                Text("♩ = ${bpm.toInt()} BPM", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = bpm,
                    onValueChange = { bpm = it },
                    valueRange = 40f..240f,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimensions.DEFAULT_PADDING.dp),
                    horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
                    verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
                ) {
                    PRESETS.forEach { p ->
                        TextButton(onClick = { bpm = p.toFloat() }) { Text("$p") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSelect(bpm.toInt())
                onDismiss()
            }) { Text("应用") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
