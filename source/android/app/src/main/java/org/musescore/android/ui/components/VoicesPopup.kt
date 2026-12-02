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
 * VoicesPopup.kt - 声部弹窗
 *
 * 选择当前编辑声部(1 / 2 / 3 / 4),高亮当前选中项。
 * 调用 viewModel.setVoice(voiceIndex) 切换。
 *
 * Stub 模式:状态保存在 ScoreEditViewModel.currentVoice,真实声部路由由
 * native 接入后激活。
 *
 * @see org.musescore.android.ui.score.ScoreEditViewModel.setVoice
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.ScoreEditViewModel
import org.musescore.android.ui.theme.Dimensions

/**
 * 声部弹窗 Composable。
 *
 * @param viewModel 谱面编辑 ViewModel
 * @param onDismiss 关闭回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicesPopup(
    viewModel: ScoreEditViewModel,
    onDismiss: () -> Unit,
) {
    val current by viewModel.currentVoice.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("声部") },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(Dimensions.DEFAULT_PADDING.dp),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
            ) {
                for (v in 0..3) {
                    Button(
                        onClick = {
                            viewModel.setVoice(v)
                            onDismiss()
                        },
                        colors = if (current == v) ButtonDefaults.buttonColors()
                        else ButtonDefaults.outlinedButtonColors(),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Text("${v + 1}", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
