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
 * MainToolBar.kt - 主底部浮动工具栏
 *
 * 谱面浏览页 [ScoreViewerScreen] 的 `bottomBar`,替代桌面版的顶部工具栏。
 * 横向排列 5 个 48dp 触控目标的 [IconButton],符合 Material 推荐的最小可触控尺寸
 * (参见 [Dimensions.TOOLBAR_BUTTON_SIZE]):
 *
 *  - 播放 [onPlayClick]   → [Icons.Default.PlayArrow]
 *  - 暂停 [onPauseClick]  → [Icons.Default.Pause]
 *  - 停止 [onStopClick]   → [Icons.Default.Stop]
 *  - 调色板 [onPaletteClick] → [Icons.Default.List]
 *  - 检查器 [onInspectorClick] → [Icons.Default.Build]
 *
 * 依赖提醒:
 *  - `Icons.Default.Pause` / `Stop` / `List` / `Build` 等图标可能位于
 *    `androidx.compose.material:material-icons-extended` 中;
 *  - 若编译期出现 `Unresolved reference: Pause`(或其他图标),请在 `app/build.gradle.kts`
 *    的 `dependencies` 块添加:
 *    ```
 *    implementation("androidx.compose.material:material-icons-extended")
 *    ```
 *  - 本任务不修改 build.gradle.kts,留给后续依赖整理任务统一处理。
 *
 * @see ScoreViewerScreen
 * @see Dimensions
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

/**
 * 主底部工具栏。
 *
 * @param onPlayClick     播放按钮回调
 * @param onPauseClick    暂停按钮回调
 * @param onStopClick     停止按钮回调
 * @param onPaletteClick  调色板按钮回调(打开 [PaletteBar] 容器)
 * @param onInspectorClick 检查器按钮回调(打开 [InspectorBottomSheet])
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainToolBar(
    onPlayClick: () -> Unit = {},
    onPauseClick: () -> Unit = {},
    onStopClick: () -> Unit = {},
    onPaletteClick: () -> Unit = {},
    onInspectorClick: () -> Unit = {},
) {
    BottomAppBar {
        IconButton(
            onClick = onPlayClick,
            modifier = Modifier.size(Dimensions.TOOLBAR_BUTTON_SIZE.dp),
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "播放")
        }
        IconButton(
            onClick = onPauseClick,
            modifier = Modifier.size(Dimensions.TOOLBAR_BUTTON_SIZE.dp),
        ) {
            Icon(Icons.Default.Pause, contentDescription = "暂停")
        }
        IconButton(
            onClick = onStopClick,
            modifier = Modifier.size(Dimensions.TOOLBAR_BUTTON_SIZE.dp),
        ) {
            Icon(Icons.Default.Stop, contentDescription = "停止")
        }
        IconButton(
            onClick = onPaletteClick,
            modifier = Modifier.size(Dimensions.TOOLBAR_BUTTON_SIZE.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.List, contentDescription = "调色板")
        }
        IconButton(
            onClick = onInspectorClick,
            modifier = Modifier.size(Dimensions.TOOLBAR_BUTTON_SIZE.dp),
        ) {
            Icon(Icons.Default.Build, contentDescription = "检查器")
        }
    }
}
