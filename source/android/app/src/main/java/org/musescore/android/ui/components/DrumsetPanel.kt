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
 * DrumsetPanel.kt - 鼓组面板
 *
 * 4×4 网格鼓垫(Bass Drum / Snare / Hi-Hat / Crash 等),点击触发对应鼓件名。
 *
 * Stub 模式:仅回调字符串,真实鼓声触发由 AudioBridge 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

private val DRUM_PADS = listOf(
    "Bass Drum", "Snare", "Hi-Hat (Closed)", "Hi-Hat (Open)",
    "Crash", "Ride", "Tom 1", "Tom 2",
    "Floor Tom", "Hi-Hat Pedal", "Cowbell", "Tambourine",
    "Splash", "China", "Stack", "Bell",
)

/**
 * 鼓组面板 Composable。
 *
 * @param onPadClick 鼓垫点击回调,参数为鼓件名
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrumsetPanel(
    onPadClick: (String) -> Unit = {},
) {
    var visible by remember { mutableStateOf(true) }
    if (!visible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { visible = false }, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Dimensions.DEFAULT_PADDING.dp),
            verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
        ) {
            Text("鼓组", style = MaterialTheme.typography.titleMedium)
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
                horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp),
            ) {
                items(DRUM_PADS) { pad ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onPadClick(pad) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            pad,
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
