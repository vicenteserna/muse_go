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
 * MasterPaletteDialog.kt - 主调色板对话框
 *
 * 对应桌面版 MasterPalette。通过 TabRow 分组:
 *  - 符号
 *  - 字符
 *  - 调号
 *  - 拍号
 *  - Key Edit
 *
 * 每个 Tab 用 LazyVerticalGrid 网格展示可插入的元素。
 *
 * Stub 模式:点击网格项触发 onInsert(名称),真实符号插入由 native 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

private val TABS = listOf("符号", "字符", "调号", "拍号", "Key Edit")

private val PALETTE_CONTENTS: Map<String, List<String>> = TABS.associateWith { tab ->
    when (tab) {
        "符号" -> listOf("𝄐", "𝄒", "𝄓", "𝄔", "𝄕", "𝅀", "𝅁", "𝅂", "𝄀", "𝄁", "𝄂", "𝄃")
        "字符" -> listOf("𝄞", "𝄢", "𝄡", "𝄫", "𝄪", "𝄆", "𝄇", "𝅗𝅥", "𝅘𝅥", "𝅘𝅥𝅮", "𝅘𝅥𝅯", "𝅘𝅥𝅰")
        "调号" -> listOf("C major", "G major", "D major", "A major", "E major", "F major", "B♭ major", "E♭ major", "A♭ major", "a minor", "e minor", "b minor")
        "拍号" -> listOf("4/4", "3/4", "2/4", "6/8", "5/4", "5/8", "7/8", "12/8", "9/8", "2/2", "3/2", "4/2")
        "Key Edit" -> listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        else -> emptyList()
    }
}

/**
 * 主调色板对话框 Composable。
 *
 * @param onInsert  插入回调,参数为元素名称
 * @param onDismiss 关闭回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasterPaletteDialog(
    onInsert: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableStateOf(0) }
    val items = PALETTE_CONTENTS[TABS[tab]] ?: emptyList()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("主调色板") },
        text = {
            Column {
                TabRow(selectedTabIndex = tab) {
                    TABS.forEachIndexed { idx, name ->
                        Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(name) })
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxWidth().height(240.dp).padding(vertical = Dimensions.DEFAULT_PADDING.dp),
                    verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
                    horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
                ) {
                    items(items) { sym ->
                        Surface(
                            onClick = { onInsert(sym) },
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                sym,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(Dimensions.DEFAULT_PADDING.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
        dismissButton = {},
    )
}
