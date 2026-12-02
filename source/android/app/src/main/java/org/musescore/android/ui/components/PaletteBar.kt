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
 * PaletteBar.kt - 横向滑动调色板条
 *
 * 桌面版 MuseScore 的左侧调色板在 Android 端改为顶部 / 底部横向滑动条,方便触控
 * 滑动浏览。每个调色板项为一个 [IconButton],尺寸 [Dimensions.PALETTE_ITEM_SIZE]
 * (56dp),略大于工具栏按钮以便识别图标。
 *
 * 本实现按分类提供常见谱面符号:
 *  - 时值:全/二/四/八/十六分音符
 *  - 调号:升号、降号、还原号
 *  - 力度:p、f、sfz
 *  - 装饰音:颤音、波音、回音
 *  - 节奏:三连音、连音
 *
 * 顶部用 [TabRow] 切换分类,下方 [LazyRow] 显示该分类下的符号。
 *
 * 依赖提醒:
 *  - `Icons.Default.*` 中部分图标可能位于 `material-icons-extended`,
 *    已在 build.gradle.kts 中添加该依赖。
 *
 * @see Dimensions
 * @see MainToolBar
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

/** 调色板分类。 */
private data class PaletteCategory(
    val name: String,
    val items: List<PaletteItem>,
)

/** 调色板项。 */
private data class PaletteItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

/** 调色板分类数据(参考 MuseScore 桌面版调色板默认分类)。 */
private val PALETTE_CATEGORIES = listOf(
    PaletteCategory(
        name = "时值",
        items = listOf(
            PaletteItem("whole", "全音符", Icons.Default.Star),
            PaletteItem("half", "二分音符", Icons.Default.Pause),
            PaletteItem("quarter", "四分音符", Icons.Default.MusicNote),
            PaletteItem("eighth", "八分音符", Icons.Default.GraphicEq),
            PaletteItem("16th", "十六分音符", Icons.Default.Equalizer),
        ),
    ),
    PaletteCategory(
        name = "调号",
        items = listOf(
            PaletteItem("sharp", "升号", Icons.Default.Add),
            PaletteItem("flat", "降号", Icons.Default.Remove),
            PaletteItem("natural", "还原号", Icons.Default.AutoAwesome),
        ),
    ),
    PaletteCategory(
        name = "力度",
        items = listOf(
            PaletteItem("piano", "p", Icons.Default.Waves),
            PaletteItem("forte", "f", Icons.Default.Speed),
            PaletteItem("sfz", "sfz", Icons.Default.GraphicEq),
        ),
    ),
    PaletteCategory(
        name = "装饰音",
        items = listOf(
            PaletteItem("trill", "颤音", Icons.Default.Waves),
            PaletteItem("mordent", "波音", Icons.Default.AutoAwesome),
            PaletteItem("turn", "回音", Icons.Default.Repeat),
        ),
    ),
    PaletteCategory(
        name = "节奏",
        items = listOf(
            PaletteItem("tuplet3", "三连音", Icons.Default.AccountTree),
            PaletteItem("slur", "连音", Icons.AutoMirrored.Filled.QueueMusic),
            PaletteItem("tie", "延音", Icons.Default.Tune),
        ),
    ),
)

/**
 * 横向滑动调色板条(含分类 Tab + 符号 LazyRow)。
 *
 * @param onPaletteItemClick 调色板项点击回调,参数为项的唯一标识
 */
@Composable
fun PaletteBar(
    onPaletteItemClick: (String) -> Unit = {},
) {
    var selectedCategory by remember { mutableStateOf(0) }
    val category = PALETTE_CATEGORIES[selectedCategory]

    Column(modifier = Modifier.fillMaxWidth()) {
        TabRow(
            selectedTabIndex = selectedCategory,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            PALETTE_CATEGORIES.forEachIndexed { idx, cat ->
                Tab(
                    selected = selectedCategory == idx,
                    onClick = { selectedCategory = idx },
                    text = { Text(cat.name, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = Dimensions.DEFAULT_PADDING.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
            modifier = Modifier.padding(vertical = 4.dp),
        ) {
            items(category.items) { item ->
                Column(
                    modifier = Modifier
                        .size(Dimensions.PALETTE_ITEM_SIZE.dp)
                        .padding(2.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    IconButton(
                        onClick = { onPaletteItemClick(item.id) },
                        modifier = Modifier.size(Dimensions.PALETTE_ITEM_SIZE.dp),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
