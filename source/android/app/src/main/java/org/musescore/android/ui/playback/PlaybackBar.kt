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
 * PlaybackBar.kt - 播放控制条
 *
 * 横向排列的播放控制条,供 [ScoreViewerScreen] 在播放模式下使用。包含:
 *  - Play/Pause 切换按钮(根据 [isPlaying] 状态切换图标);
 *  - Stop 按钮;
 *  - BPM 显示与调节(40-240,默认 120);
 *  - 当前位置/总小节数显示;
 *  - 进度 [Slider](取值范围 0f..1f,由调用方传入归一化后的进度)。
 *
 * 设计要点:
 *  - 进度条使用 [Slider] 的 `value` + `onValueChange` 双向绑定,便于用户拖拽 seek;
 *  - 内部对 [progress] 做 `coerceIn(0f, 1f)` 防御,避免上游传入越界值导致 Slider 异常;
 *  - 按钮未显式设置 `Modifier.size`,沿用 [IconButton] 默认的 48dp 触控目标,
 *    与 [Dimensions.MIN_TAP_TARGET] 一致。
 *
 * @see ScoreViewerScreen
 * @see MainToolBar
 */
package org.musescore.android.ui.playback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

/**
 * 播放控制条。
 *
 * @param isPlaying         当前是否正在播放(决定 Play/Pause 按钮图标)
 * @param progress          播放进度,0f..1f(归一化),由调用方维护
 * @param bpm               当前 BPM(显示用)
 * @param currentMeasure    当前小节序号(1-based)
 * @param totalMeasures     总小节数
 * @param onPlayPauseClick  Play/Pause 按钮回调
 * @param onStopClick       Stop 按钮回调
 * @param onPrevClick       上一小节按钮回调
 * @param onNextClick       下一小节按钮回调
 * @param onProgressChange  进度条变化回调(参数为新的归一化进度 0f..1f)
 * @param onBpmChange       BPM 变化回调(参数为新 BPM)
 */
@Composable
fun PlaybackBar(
    isPlaying: Boolean = false,
    progress: Float = 0f,
    bpm: Int = 120,
    currentMeasure: Int = 1,
    totalMeasures: Int = 0,
    onPlayPauseClick: () -> Unit = {},
    onStopClick: () -> Unit = {},
    onPrevClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onProgressChange: (Float) -> Unit = {},
    onBpmChange: (Int) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Dimensions.DEFAULT_PADDING.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
    ) {
        // 上一小节
        IconButton(onClick = onPrevClick) {
            Icon(Icons.Default.SkipPrevious, contentDescription = "上一小节")
        }

        // Play/Pause 切换
        IconButton(onClick = onPlayPauseClick) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "暂停" else "播放",
            )
        }

        // Stop
        IconButton(onClick = onStopClick) {
            Icon(Icons.Default.Stop, contentDescription = "停止")
        }

        // 下一小节
        IconButton(onClick = onNextClick) {
            Icon(Icons.Default.SkipNext, contentDescription = "下一小节")
        }

        // 进度条
        Slider(
            value = progress.coerceIn(0f, 1f),
            onValueChange = onProgressChange,
            modifier = Modifier.weight(1f),
        )

        // 当前位置 / 总小节数
        Text(
            text = if (totalMeasures > 0) "$currentMeasure / $totalMeasures" else "$currentMeasure",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Spacer(modifier = Modifier.width(8.dp))

        // BPM 显示 + 点击切换档位
        IconButton(onClick = {
            // BPM 在 40..240 之间循环切换(每次 +20)
            val newBpm = when {
                bpm >= 240 -> 40
                else -> bpm + 20
            }
            onBpmChange(newBpm)
        }) {
            Text(
                text = "♩=$bpm",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        // 循环播放(占位)
        IconButton(onClick = {}) {
            Icon(
                Icons.Default.Repeat,
                contentDescription = "循环",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
