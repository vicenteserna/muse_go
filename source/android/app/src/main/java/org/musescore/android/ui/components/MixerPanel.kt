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
 * MixerPanel.kt - 混音器面板
 *
 * 显示当前总谱所有分谱通道,每行包含:
 *  - 通道名
 *  - 音量 Slider(0-127)
 *  - 声相 Slider(-64 ~ +63)
 *  - 静音 / 独奏 Switch
 *
 * 调用 viewModel.setMixerVolume / setMixerPan / toggleMixerMute / toggleMixerSolo
 * 更新状态。
 *
 * Stub 模式:数据来自 ScoreEditViewModel.mixerChannels,实际音频路由由
 * AudioBridge 接入后激活。
 *
 * @see org.musescore.android.ui.score.MixerChannel
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.ScoreEditViewModel
import org.musescore.android.ui.theme.Dimensions

/**
 * 混音器面板 Composable。
 *
 * @param viewModel 谱面编辑 ViewModel
 * @param onDismiss 关闭弹层回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MixerPanel(
    viewModel: ScoreEditViewModel,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val channels by viewModel.mixerChannels.collectAsState()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimensions.DEFAULT_PADDING.dp),
            verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
        ) {
            Text("混音器(${channels.size} 通道)", style = MaterialTheme.typography.titleMedium)
            LazyColumn(
                contentPadding = PaddingValues(vertical = Dimensions.DEFAULT_PADDING.dp),
                verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
            ) {
                items(channels, key = { it.id }) { ch ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(ch.name, style = MaterialTheme.typography.labelLarge)
                        Text("音量 ${ch.volume}", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = ch.volume.toFloat(),
                            onValueChange = { viewModel.setMixerVolume(ch.id, it.toInt()) },
                            valueRange = 0f..127f,
                        )
                        Text("声相 ${ch.pan}", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = ch.pan.toFloat(),
                            onValueChange = { viewModel.setMixerPan(ch.id, it.toInt()) },
                            valueRange = -64f..63f,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("静音", modifier = Modifier.padding(end = 4.dp))
                            Switch(
                                checked = ch.mute,
                                onCheckedChange = { viewModel.toggleMixerMute(ch.id) },
                            )
                            Text("独奏", modifier = Modifier.padding(start = 16.dp, end = 4.dp))
                            Switch(
                                checked = ch.solo,
                                onCheckedChange = { viewModel.toggleMixerSolo(ch.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}
