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
 * BrailleView.kt - 盲文视图(占位)
 *
 * 显示当前谱面对应的盲文文本。Stub 模式下仅展示占位文本,实际功能待后续接入。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

/**
 * 盲文视图 Composable。
 *
 * @param text     待显示的盲文文本
 * @param onDismiss 关闭回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrailleView(
    text: String = "",
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("盲文视图") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimensions.DEFAULT_PADDING.dp),
                verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
            ) {
                Text(
                    text = text.ifBlank { "Stub:盲文渲染待后续接入,此处仅展示占位文本。" },
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = "提示:native 接入后将从当前谱面元素自动生成盲文序列。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
        dismissButton = {},
    )
}
