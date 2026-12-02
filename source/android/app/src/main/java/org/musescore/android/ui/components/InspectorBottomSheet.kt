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
 * InspectorBottomSheet.kt - 检查器底部弹层
 *
 * 替代桌面版 MuseScore 的右侧 Inspector 侧栏。在 Android 端,通过 Material 3
 * [ModalBottomSheet] 自下而上弹出,展示选中元素(音符、小节、谱表等)的属性面板。
 *
 * 当前为骨架实现,提供三组实际可点击的属性控件:
 *  - 音高(Pitch): 12 半音选择,支持切换
 *  - 时值(Duration): 全/二/四/八/十六分音符
 *  - 力度(Velocity): pianissimo → fortissimo 7 档
 *
 * 注意:实际生效需 EngravingBridge 接入完整 native 后,
 * 通过 onChanged 回调写入 Score element 属性。
 *
 * @see Dimensions
 * @see ScoreViewerScreen
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

/** 音高名称(C → B,12 半音)。 */
private val PITCH_NAMES = listOf(
    "C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B"
)

/** 时值标签 → 占比(全/二/四/八/十六分音符)。 */
private val DURATION_OPTIONS = listOf(
    "𝅝 全音符" to "whole",
    "𝅗𝅥 二分音符" to "half",
    "𝅘𝅥 四分音符" to "quarter",
    "𝅘𝅥𝅮 八分音符" to "eighth",
    "𝅘𝅥𝅯 十六分音符" to "16th",
)

/** 力度档位(ppp → fff)。 */
private val VELOCITY_OPTIONS = listOf("ppp", "pp", "p", "mp", "mf", "f", "ff", "fff")

/**
 * 检查器底部弹层。
 *
 * @param visible   是否显示;false 时本 Composable 不绘制任何内容
 * @param onDismiss 用户点击遮罩 / 下滑关闭时的回调
 * @param onPropertyChange 属性变更回调,参数为 (key, value) 字符串对
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun InspectorBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit = {},
    onPropertyChange: (String, String) -> Unit = { _, _ -> },
) {
    if (!visible) return

    var selectedPitch by remember { mutableStateOf(0) }      // 默认 C
    var selectedDuration by remember { mutableStateOf("quarter") }
    var selectedVelocity by remember { mutableStateOf("mf") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimensions.BOTTOM_SHEET_PEEK_HEIGHT.dp)
                .verticalScroll(rememberScrollState())
                .padding(Dimensions.DEFAULT_PADDING.dp),
        ) {
            Text(
                text = "Inspector",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.padding(top = 8.dp))

            // —— 音高(Pitch) ——
            Text(
                text = "音高",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PITCH_NAMES.forEachIndexed { idx, name ->
                    FilterChip(
                        selected = selectedPitch == idx,
                        onClick = {
                            selectedPitch = idx
                            onPropertyChange("pitch", idx.toString())
                        },
                        label = { Text(name) },
                    )
                }
            }

            Spacer(modifier = Modifier.padding(top = 12.dp))

            // —— 时值(Duration) ——
            Text(
                text = "时值",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DURATION_OPTIONS.forEach { (label, value) ->
                    FilterChip(
                        selected = selectedDuration == value,
                        onClick = {
                            selectedDuration = value
                            onPropertyChange("duration", value)
                        },
                        label = { Text(label) },
                    )
                }
            }

            Spacer(modifier = Modifier.padding(top = 12.dp))

            // —— 力度(Velocity) ——
            Text(
                text = "力度",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                VELOCITY_OPTIONS.forEach { v ->
                    FilterChip(
                        selected = selectedVelocity == v,
                        onClick = {
                            selectedVelocity = v
                            onPropertyChange("velocity", v)
                        },
                        label = { Text(v) },
                    )
                }
            }

            Spacer(modifier = Modifier.padding(top = 16.dp))

            // 提示信息
            AssistChip(
                onClick = {},
                label = {
                    Text(
                        "Stub 模式:属性变更尚未写入 Score",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
            )
        }
    }
}
