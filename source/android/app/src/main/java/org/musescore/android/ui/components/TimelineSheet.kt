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
 * TimelineSheet.kt - 时间轴弹层
 *
 * 横向滑动展示当前谱面所有小节,点击单个小节可跳转到对应位置。
 * 每项显示:小节序号 + 拍号 + 速度(♩=BPM)。
 *
 * Stub 模式:数据由调用方传入(通常来自 ScoreEditViewModel.timelineMeasures),
 * 真正的小节渲染与跳转由 native 接入后激活。
 *
 * @see org.musescore.android.ui.score.TimelineMeasure
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.TimelineMeasure
import org.musescore.android.ui.theme.Dimensions

/**
 * 时间轴弹层 Composable。
 *
 * @param measures       小节列表(来自 ViewModel)
 * @param onMeasureClick 小节点击回调,参数为小节序号(1-based)
 * @param onDismiss      关闭弹层回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineSheet(
    measures: List<TimelineMeasure>,
    onMeasureClick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimensions.DEFAULT_PADDING.dp),
            verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
        ) {
            Text(
                "时间轴(${measures.size} 小节)",
                style = MaterialTheme.typography.titleMedium,
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = Dimensions.DEFAULT_PADDING.dp),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
            ) {
                items(measures, key = { it.index }) { m ->
                    Card(
                        onClick = { onMeasureClick(m.index) },
                        modifier = Modifier.width(96.dp),
                    ) {
                        Column(modifier = Modifier.padding(Dimensions.DEFAULT_PADDING.dp)) {
                            Text("小节 ${m.index}", style = MaterialTheme.typography.labelLarge)
                            Text(m.timeSignature, style = MaterialTheme.typography.bodySmall)
                            Text("♩ = ${m.tempo}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
