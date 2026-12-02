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
 * DynamicPopup.kt - 力度弹窗
 *
 * 选择力度记号:ppp / pp / p / mp / mf / f / ff / fff 等。
 *
 * Stub 模式:仅返回字符串,真实力度写入由 native 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

private val DYNAMICS = listOf("ppp", "pp", "p", "mp", "mf", "f", "ff", "fff", "fp", "sfz", "sfp", "rfz")

/**
 * 力度弹窗 Composable。
 *
 * @param onSelect  选中回调,参数为力度字符串(如 "mf")
 * @param onDismiss 关闭回调
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun DynamicPopup(
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("力度") },
        text = {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(Dimensions.DEFAULT_PADDING.dp),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
                verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
            ) {
                DYNAMICS.forEach { d ->
                    AssistChip(
                        onClick = {
                            onSelect(d)
                            onDismiss()
                        },
                        label = { Text(d, style = MaterialTheme.typography.titleMedium) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
