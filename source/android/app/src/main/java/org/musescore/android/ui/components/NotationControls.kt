// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - ZoomControl / ViewModeControl / UndoRedoToolBar / NotationStatusBar
 *
 * 对应桌面版 NotationToolBar 内嵌的缩放、视图模式、撤销重做、状态栏。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlignHorizontalCenter
import androidx.compose.material.icons.filled.AlignVerticalTop
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.ScoreEditViewModel
import org.musescore.android.ui.score.ViewMode
import org.musescore.android.ui.theme.Dimensions

/** 缩放控件 —— 对应桌面版 ZoomControl.qml。 */
@Composable
fun ZoomControl(
    scale: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onReset: () -> Unit,
    onFit: () -> Unit,
) {
    Row(
        modifier = Modifier.padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onZoomOut) { Icon(Icons.Default.Remove, contentDescription = "缩小") }
        Text(
            text = "${(scale * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        IconButton(onClick = onZoomIn) { Icon(Icons.Default.Add, contentDescription = "放大") }
        IconButton(onClick = onReset) { Icon(Icons.Default.Restore, contentDescription = "重置") }
        IconButton(onClick = onFit) { Icon(Icons.Default.FitScreen, contentDescription = "适配宽度") }
    }
}

/** 视图模式切换 —— 对应桌面版 ViewModeControl.qml。 */
@Composable
fun ViewModeControl(viewModel: ScoreEditViewModel) {
    val viewMode by viewModel.viewMode.collectAsState()
    Row(
        modifier = Modifier.padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ViewMode.values().forEach { mode ->
            IconButton(onClick = { viewModel.setViewMode(mode) }) {
                Icon(
                    when (mode) {
                        ViewMode.PAGE -> Icons.Default.Web
                        ViewMode.HORIZONTAL -> Icons.Default.ViewAgenda
                        ViewMode.SINGLE -> Icons.Default.AlignHorizontalCenter
                        ViewMode.CONTINUOUS -> Icons.Default.AlignVerticalTop
                    },
                    contentDescription = mode.label,
                    tint = if (viewMode == mode)
                        MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        IconButton(onClick = { viewModel.toggleConcertPitch() }) {
            Icon(Icons.Default.Fullscreen, contentDescription = "音乐会音高")
        }
    }
}

/** 谱面底部状态栏 —— 对应桌面版 NotationStatusBar.qml。 */
@Composable
fun NotationStatusBar(
    currentMeasure: Int,
    totalMeasures: Int,
    pitch: String = "C5",
    keySig: String = "C major",
    timeSig: String = "4/4",
    voice: Int = 1,
    modeText: String = "选择",
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Dimensions.DEFAULT_PADDING.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
        ) {
            Text("小节: $currentMeasure/$totalMeasures", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.width(8.dp))
            Text("音高: $pitch", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.width(8.dp))
            Text("调号: $keySig", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.width(8.dp))
            Text("拍号: $timeSig", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.width(8.dp))
            Text("声部: $voice", style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.width(8.dp))
            Text("模式: $modeText", style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** 撤销重做工具栏 —— 对应桌面版 UndoRedoToolBar.qml。 */
@Composable
fun UndoRedoToolBar(
    viewModel: ScoreEditViewModel,
    onShowHistory: () -> Unit = {},
) {
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    Row(
        modifier = Modifier.padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = { viewModel.undo() }, enabled = canUndo) {
            Icon(Icons.Default.Restore, contentDescription = "撤销")
        }
        IconButton(onClick = { viewModel.redo() }, enabled = canRedo) {
            Icon(Icons.Default.Restore, contentDescription = "重做")
        }
        IconButton(onClick = onShowHistory) {
            Icon(Icons.Default.ViewAgenda, contentDescription = "历史")
        }
    }
}

/** 浮动缩放滑块。 */
@Composable
fun ZoomSlider(
    scale: Float,
    onScaleChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier.padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "${(scale * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
        )
        Slider(
            value = scale,
            onValueChange = onScaleChange,
            valueRange = 0.25f..4f,
        )
    }
}
