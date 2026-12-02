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
 * ShortcutHelpSheet.kt - 触摸手势帮助
 *
 * 桌面版 MuseScore 大量依赖键盘快捷键(Ctrl+S / Ctrl+Z / Ctrl+P 等),
 * 在 Android 端这些快捷键均不可用。本 Sheet 列出 Android 版的触摸手势对照,
 * 让桌面用户迁移到 Android 时能快速了解手势操作。
 *
 * 内容包括:
 *  - 单指拖动:平移谱面
 *  - 双指捏合:缩放
 *  - 双击:以触点为焦点放大 2×
 *  - 长按:弹出 Inspector(元素属性面板)
 *  - 双指点击:重置缩放
 *  - 三指滑动:切换页面(下一页/上一页)
 *  - 顶部工具栏按钮:缩放 / 重置 / 适配宽度
 *  - 底部工具栏:播放 / 暂停 / 停止 / 调色板 / 检查器
 *
 * @see org.musescore.android.ui.score.ScoreViewerScreen
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Pinch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** 一条手势说明项。 */
private data class ShortcutItem(
    val icon: ImageVector,
    val gesture: String,
    val action: String,
)

/** 全部手势列表(固定内容,无需国际化)。 */
private val SHORTCUTS = listOf(
    ShortcutItem(Icons.Default.TouchApp, "单指拖动", "平移谱面"),
    ShortcutItem(Icons.Default.Pinch, "双指捏合", "缩放(zoom in / out)"),
    ShortcutItem(Icons.Default.ZoomIn, "双击", "以触点为焦点放大 2×"),
    ShortcutItem(Icons.Default.TouchApp, "长按", "弹出 Inspector(元素属性面板)"),
    ShortcutItem(Icons.Default.CenterFocusStrong, "双指点击", "重置缩放与平移"),
    ShortcutItem(Icons.Default.SwapHoriz, "三指左/右滑", "切换页面(上一页 / 下一页)"),
    ShortcutItem(Icons.Default.PlayArrow, "底部 ▶", "播放 / 暂停"),
    ShortcutItem(Icons.Default.Tune, "底部 ⊞", "调出调色板(Palette)"),
    ShortcutItem(Icons.Default.Tune, "底部 ⚙", "调出检查器(Inspector)"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutHelpSheet(
    onDismiss: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "触摸手势对照",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "桌面版 MuseScore 的键盘快捷键(Ctrl+S / Ctrl+Z 等)在 Android 不可用,以下为触摸版替代操作。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SHORTCUTS) { item ->
                    ShortcutRow(item)
                }
            }
            Spacer(Modifier.padding(4.dp))
        }
    }
}

@Composable
private fun ShortcutRow(item: ShortcutItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = item.gesture,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = item.action,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
