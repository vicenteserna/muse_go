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
 * CapoPopup.kt - 变调夹弹窗
 *
 * 选择吉他变调夹(Capo)位置:0(无) ~ 12 品。
 *
 * Stub 模式:仅返回数字,真实变调夹计算由 native 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

/**
 * 变调夹弹窗 Composable。
 *
 * @param onSelect  选中回调,参数为 0-12 的品位
 * @param onDismiss 关闭回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapoPopup(
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val frets = (0..12).toList()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("变调夹 (Capo)") },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth().height(280.dp),
                verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
            ) {
                items(frets) { fret ->
                    Surface(
                        onClick = {
                            onSelect(fret)
                            onDismiss()
                        },
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(Dimensions.DEFAULT_PADDING.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (fret == 0) "无" else fret.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
