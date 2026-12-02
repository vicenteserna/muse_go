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
 * PianoKeyboardPanel.kt - 屏幕钢琴键盘
 *
 * 固定底部高度 96dp 的横向虚拟钢琴键盘,白键与黑键叠加,支持点击触发对应音名。
 * 至少显示 2 个八度(C4 - B5)。
 *
 * Stub 模式:仅触发音名回调,实际 MIDI 输入由 AudioBridge 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** 白键音名(2 个八度,C4-B5)。 */
private val WHITE_NOTES = listOf(
    "C4", "D4", "E4", "F4", "G4", "A4", "B4",
    "C5", "D5", "E5", "F5", "G5", "A5", "B5",
)

/**
 * 屏幕钢琴键盘 Composable。
 *
 * @param onNoteClick 点击琴键回调,参数为音名(如 "C4"、"C#4")
 */
@Composable
fun PianoKeyboardPanel(
    onNoteClick: (String) -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .background(Color.Black),
    ) {
        // 白键层
        Row(modifier = Modifier.fillMaxSize()) {
            WHITE_NOTES.forEach { note ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color.White)
                        .clickable { onNoteClick(note) }
                        .padding(end = 1.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Text(
                        note,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        // 黑键层叠加
        Row(modifier = Modifier.fillMaxSize()) {
            WHITE_NOTES.forEachIndexed { idx, _ ->
                val oct = if (idx < 7) 4 else 5
                val blackNote = when (idx % 7) {
                    0 -> "C#$oct"
                    1 -> "D#$oct"
                    3 -> "F#$oct"
                    4 -> "G#$oct"
                    5 -> "A#$oct"
                    else -> null
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (blackNote != null) {
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .fillMaxHeight(0.6f)
                                .background(Color.Black)
                                .clickable { onNoteClick(blackNote) }
                                .align(Alignment.CenterEnd),
                        )
                    }
                }
            }
        }
    }
}
