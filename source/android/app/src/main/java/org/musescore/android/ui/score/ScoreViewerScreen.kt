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
 * ScoreViewerScreen.kt - 谱面浏览与编辑页
 *
 * 对应桌面版 notation/qml/MuseScore/NotationScene/NotationView.qml +
 * NotationToolBar + NoteInputBar + NotationStatusBar。
 *
 * 完整 UI:
 *  - 顶部:TopAppBar(标题 + 缩放控制 + 视图模式 + overflow 菜单)
 *  - 上工具栏:NotationToolBar(撤销/重做/复制/粘贴/剪切/输入模式)
 *  - NoteInputBar(音符输入模式时显示)
 *  - 中部:ScoreCanvas(谱面绘制)
 *  - 下工具栏:MainToolBar(播放/调色板/检查器)
 *  - PlaybackBar(进度/BPM/Seek)
 *  - NotationStatusBar(状态栏)
 *
 * 弹层:
 *  - InspectorSheet / PaletteBar / PartListSheet / ExportDialog / ShortcutHelpSheet
 *  - CommandPaletteSheet(命令面板,收录所有功能)
 *  - TimelineSheet / SelectionFilterSheet / MixerPanel / PianoKeyboardPanel / UndoHistorySheet
 *  - NewScoreWizardDialog / EditStyleDialog / TransposeDialog / TupletDialog
 *    / MeasurePropertiesDialog / PageSettingsDialog / ProjectPropertiesDialog
 *    / MasterPaletteDialog / DynamicPopup / VoicesPopup / CapoPopup / PlaybackSpeedPopup
 *    / ElementContextMenu / SearchPopup / ScoresPage / DrumsetPanel / BrailleView
 *    / BreaksDialog / RealizeHarmonyDialog / SelectDialog / StaffTextPropertiesDialog
 *    / EditGridSizeDialog / SelectMeasuresDialog / InsertMeasuresDialog
 */
package org.musescore.android.ui.score

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.musescore.android.EngravingBridge
import org.musescore.android.ui.components.CommandPaletteSheet
import org.musescore.android.ui.components.DrumsetPanel
import org.musescore.android.ui.components.ElementContextMenu
import org.musescore.android.ui.components.ExportDialog
import org.musescore.android.ui.components.InspectorSheet
import org.musescore.android.ui.components.MainToolBar
import org.musescore.android.ui.components.MixerPanel
import org.musescore.android.ui.components.NotationStatusBar
import org.musescore.android.ui.components.NotationToolBar
import org.musescore.android.ui.components.NoteInputBar
import org.musescore.android.ui.components.PaletteBar
import org.musescore.android.ui.components.PartListSheet
import org.musescore.android.ui.components.PianoKeyboardPanel
import org.musescore.android.ui.components.ShortcutHelpSheet
import org.musescore.android.ui.components.TimelineSheet
import org.musescore.android.ui.components.SelectionFilterSheet
import org.musescore.android.ui.components.UndoHistorySheet
import org.musescore.android.ui.components.BreaksDialog
import org.musescore.android.ui.components.CapoPopup
import org.musescore.android.ui.components.DynamicPopup
import org.musescore.android.ui.components.EditGridSizeDialog
import org.musescore.android.ui.components.EditStyleDialog
import org.musescore.android.ui.components.InsertMeasuresDialog
import org.musescore.android.ui.components.MasterPaletteDialog
import org.musescore.android.ui.components.MeasurePropertiesDialog
import org.musescore.android.ui.components.PageSettingsDialog
import org.musescore.android.ui.components.PlaybackSpeedPopup
import org.musescore.android.ui.components.ProjectPropertiesDialog
import org.musescore.android.ui.components.RealizeHarmonyDialog
import org.musescore.android.ui.components.SelectDialog
import org.musescore.android.ui.components.SelectMeasuresDialog
import org.musescore.android.ui.components.StaffTextPropertiesDialog
import org.musescore.android.ui.components.TransposeDialog
import org.musescore.android.ui.components.TupletDialog
import org.musescore.android.ui.components.VoicesPopup
import org.musescore.android.ui.components.SearchPopup
import org.musescore.android.ui.components.NewScoreWizardDialog
import org.musescore.android.ui.components.BrailleView
import org.musescore.android.ui.playback.PlaybackBar
import org.musescore.android.ui.score.gesture.scoreGestures
import org.musescore.android.ui.score.gesture.systemGestureExclusion

/**
 * 谱面浏览/编辑页 Composable。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreViewerScreen(
    scoreUri: Uri,
    onClose: () -> Unit = {},
) {
    val viewModel: ScoreViewModel = viewModel()
    val editViewModel: ScoreEditViewModel = viewModel()
    val playbackViewModel: PlaybackViewModel = viewModel()

    LaunchedEffect(scoreUri) { viewModel.openScore(scoreUri) }

    // 弹层可见性集合
    var inspectorVisible by remember { mutableStateOf(false) }
    var paletteVisible by remember { mutableStateOf(false) }
    var partListVisible by remember { mutableStateOf(false) }
    var exportDialogVisible by remember { mutableStateOf(false) }
    var shortcutHelpVisible by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var commandPaletteVisible by remember { mutableStateOf(false) }
    var timelineVisible by remember { mutableStateOf(false) }
    var selectionFilterVisible by remember { mutableStateOf(false) }
    var mixerVisible by remember { mutableStateOf(false) }
    var pianoKeyboardVisible by remember { mutableStateOf(false) }
    var undoHistoryVisible by remember { mutableStateOf(false) }
    var elementMenuVisible by remember { mutableStateOf(false) }
    var searchVisible by remember { mutableStateOf(false) }
    var drumsetVisible by remember { mutableStateOf(false) }
    var brailleVisible by remember { mutableStateOf(false) }
    var newScoreVisible by remember { mutableStateOf(false) }
    var editStyleVisible by remember { mutableStateOf(false) }
    var transposeVisible by remember { mutableStateOf(false) }
    var tupletVisible by remember { mutableStateOf(false) }
    var measurePropsVisible by remember { mutableStateOf(false) }
    var pageSettingsVisible by remember { mutableStateOf(false) }
    var projectPropsVisible by remember { mutableStateOf(false) }
    var masterPaletteVisible by remember { mutableStateOf(false) }
    var dynamicPopupVisible by remember { mutableStateOf(false) }
    var voicesPopupVisible by remember { mutableStateOf(false) }
    var capoPopupVisible by remember { mutableStateOf(false) }
    var playbackSpeedVisible by remember { mutableStateOf(false) }
    var breaksVisible by remember { mutableStateOf(false) }
    var realizeHarmonyVisible by remember { mutableStateOf(false) }
    var selectDialogVisible by remember { mutableStateOf(false) }
    var staffTextPropsVisible by remember { mutableStateOf(false) }
    var editGridSizeVisible by remember { mutableStateOf(false) }
    var selectMeasuresVisible by remember { mutableStateOf(false) }
    var insertMeasuresVisible by remember { mutableStateOf(false) }

    // 播放状态
    val isPlaying by playbackViewModel.isPlaying.collectAsState()
    val progress by playbackViewModel.progress.collectAsState()
    val bpm by playbackViewModel.bpm.collectAsState()
    val currentMeasure by playbackViewModel.currentMeasure.collectAsState()

    // 谱面状态
    val scoreHandle by viewModel.scoreHandle.collectAsState()
    val scoreTitle by viewModel.scoreTitle.collectAsState()
    val totalMeasures by viewModel.measureCount.collectAsState()
    val partList by viewModel.partList.collectAsState()

    // 编辑状态
    val editMode by editViewModel.editMode.collectAsState()
    val viewMode by editViewModel.viewMode.collectAsState()

    LaunchedEffect(totalMeasures) { playbackViewModel.setTotalMeasures(totalMeasures) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = scoreTitle.ifEmpty { "谱面浏览" },
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "关闭")
                    }
                },
                actions = {
                    // 缩放
                    IconButton(onClick = { viewModel.onScale(0.8f) }) {
                        Icon(Icons.Default.Remove, contentDescription = "缩小")
                    }
                    IconButton(onClick = { viewModel.onScale(1.25f) }) {
                        Icon(Icons.Default.Add, contentDescription = "放大")
                    }
                    IconButton(onClick = { viewModel.onScale(1.0f) }) {
                        Icon(Icons.Default.Restore, contentDescription = "重置缩放")
                    }
                    IconButton(onClick = { /* TODO: 适配宽度 */ }) {
                        Icon(Icons.Default.Fullscreen, contentDescription = "适配宽度")
                    }
                    // 命令面板快捷入口
                    IconButton(onClick = { commandPaletteVisible = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "命令面板")
                    }
                    // overflow 菜单
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "更多")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        // 文件操作
                        DropdownMenuItem(text = { Text("分谱...") }, onClick = { menuExpanded = false; partListVisible = true })
                        DropdownMenuItem(text = { Text("导出...") }, onClick = { menuExpanded = false; exportDialogVisible = true })
                        DropdownMenuItem(text = { Text("项目属性...") }, onClick = { menuExpanded = false; projectPropsVisible = true })
                        DropdownMenuItem(text = { Text("页面设置...") }, onClick = { menuExpanded = false; pageSettingsVisible = true })
                        // 编辑
                        DropdownMenuItem(text = { Text("移调...") }, onClick = { menuExpanded = false; transposeVisible = true })
                        DropdownMenuItem(text = { Text("连音...") }, onClick = { menuExpanded = false; tupletVisible = true })
                        DropdownMenuItem(text = { Text("小节属性...") }, onClick = { menuExpanded = false; measurePropsVisible = true })
                        DropdownMenuItem(text = { Text("编辑样式...") }, onClick = { menuExpanded = false; editStyleVisible = true })
                        DropdownMenuItem(text = { Text("断行...") }, onClick = { menuExpanded = false; breaksVisible = true })
                        DropdownMenuItem(text = { Text("实现和声...") }, onClick = { menuExpanded = false; realizeHarmonyVisible = true })
                        DropdownMenuItem(text = { Text("选择...") }, onClick = { menuExpanded = false; selectDialogVisible = true })
                        DropdownMenuItem(text = { Text("选择小节数...") }, onClick = { menuExpanded = false; selectMeasuresVisible = true })
                        DropdownMenuItem(text = { Text("插入小节...") }, onClick = { menuExpanded = false; insertMeasuresVisible = true })
                        DropdownMenuItem(text = { Text("网格大小...") }, onClick = { menuExpanded = false; editGridSizeVisible = true })
                        DropdownMenuItem(text = { Text("员工文本属性...") }, onClick = { menuExpanded = false; staffTextPropsVisible = true })
                        // 视图
                        DropdownMenuItem(text = { Text("时间轴") }, onClick = { menuExpanded = false; timelineVisible = true })
                        DropdownMenuItem(text = { Text("选择过滤器") }, onClick = { menuExpanded = false; selectionFilterVisible = true })
                        DropdownMenuItem(text = { Text("撤销历史") }, onClick = { menuExpanded = false; undoHistoryVisible = true })
                        DropdownMenuItem(text = { Text("盲文视图") }, onClick = { menuExpanded = false; brailleVisible = true })
                        // 工具
                        DropdownMenuItem(text = { Text("混音器") }, onClick = { menuExpanded = false; mixerVisible = true })
                        DropdownMenuItem(text = { Text("钢琴键盘") }, onClick = { menuExpanded = false; pianoKeyboardVisible = true })
                        DropdownMenuItem(text = { Text("鼓组面板") }, onClick = { menuExpanded = false; drumsetVisible = true })
                        DropdownMenuItem(text = { Text("主调色板") }, onClick = { menuExpanded = false; masterPaletteVisible = true })
                        DropdownMenuItem(text = { Text("搜索") }, onClick = { menuExpanded = false; searchVisible = true })
                        // 弹窗
                        DropdownMenuItem(text = { Text("力度...") }, onClick = { menuExpanded = false; dynamicPopupVisible = true })
                        DropdownMenuItem(text = { Text("声部...") }, onClick = { menuExpanded = false; voicesPopupVisible = true })
                        DropdownMenuItem(text = { Text("变调夹...") }, onClick = { menuExpanded = false; capoPopupVisible = true })
                        DropdownMenuItem(text = { Text("播放速度...") }, onClick = { menuExpanded = false; playbackSpeedVisible = true })
                        // 帮助
                        DropdownMenuItem(text = { Text("手势帮助") }, onClick = { menuExpanded = false; shortcutHelpVisible = true })
                        DropdownMenuItem(text = { Text("命令面板(全部功能)") }, onClick = { menuExpanded = false; commandPaletteVisible = true })
                    }
                },
            )
        },
        bottomBar = {
            Column {
                // 音符输入栏(仅 NOTE_INPUT 模式显示)
                NoteInputBar(editViewModel)
                // 主工具栏
                MainToolBar(
                    onPlayClick = { playbackViewModel.play() },
                    onPauseClick = { playbackViewModel.pause() },
                    onStopClick = { playbackViewModel.stop() },
                    onPaletteClick = { paletteVisible = true },
                    onInspectorClick = { inspectorVisible = true },
                )
                // 播放控制条
                PlaybackBar(
                    isPlaying = isPlaying,
                    progress = progress,
                    bpm = bpm,
                    currentMeasure = currentMeasure,
                    totalMeasures = totalMeasures,
                    onPlayPauseClick = { playbackViewModel.togglePlay() },
                    onStopClick = { playbackViewModel.stop() },
                    onPrevClick = { playbackViewModel.previous() },
                    onNextClick = { playbackViewModel.next() },
                    onProgressChange = { p -> playbackViewModel.seek(p) },
                    onBpmChange = { newBpm -> playbackViewModel.setBpm(newBpm) },
                )
                // 状态栏
                NotationStatusBar(
                    currentMeasure = currentMeasure,
                    totalMeasures = totalMeasures,
                    modeText = editMode.name,
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            ScoreCanvas(
                scoreHandle = scoreHandle,
                modifier = Modifier
                    .fillMaxSize()
                    .scoreGestures(
                        viewport = viewModel.viewport,
                        onLongPress = { _ ->
                            // 长按触发元素上下文菜单
                            elementMenuVisible = true
                            // 同时弹出 Inspector
                            inspectorVisible = true
                        },
                        onDoubleTap = { offset ->
                            viewModel.onScale(2.0f, offset.x, offset.y)
                        },
                    )
                    .systemGestureExclusion(),
                viewport = viewModel.viewport,
            )

            // 当前缩放比例浮动显示(右下角)
            val scalePercent = (viewModel.viewport.scale * 100).toInt()
            FloatingActionButton(
                onClick = { /* 只读 */ },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = "$scalePercent%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }

    // ===== 弹层 =====

    // Inspector 主面板
    if (inspectorVisible) {
        InspectorSheet(editViewModel) { inspectorVisible = false }
    }

    // 调色板
    if (paletteVisible) {
        ModalBottomSheet(onDismissRequest = { paletteVisible = false }) {
            PaletteBar(onPaletteItemClick = { _ -> paletteVisible = false })
        }
    }

    // 分谱列表
    if (partListVisible) {
        PartListSheet(
            parts = partList,
            onPartSelected = { _ -> /* TODO: 切换分谱 */ },
            onDismiss = { partListVisible = false },
        )
    }

    // 导出对话框
    if (exportDialogVisible) {
        ExportDialog(
            defaultName = scoreTitle.ifEmpty { "未命名" },
            stubMode = EngravingBridge.stubMode,
            onExport = { _ -> },
            onDismiss = { exportDialogVisible = false },
        )
    }

    // 手势帮助
    if (shortcutHelpVisible) {
        ShortcutHelpSheet { shortcutHelpVisible = false }
    }

    // 命令面板
    if (commandPaletteVisible) {
        CommandPaletteSheet(
            onAction = { id ->
                // 根据 id 路由到对应弹层
                when (id) {
                    "tools.timeline" -> timelineVisible = true
                    "tools.selection_filter" -> selectionFilterVisible = true
                    "tools.mixer" -> mixerVisible = true
                    "tools.piano_keyboard" -> pianoKeyboardVisible = true
                    "tools.drumset_panel" -> drumsetVisible = true
                    "tools.master_palette" -> masterPaletteVisible = true
                    "tools.search" -> searchVisible = true
                    "edit.history" -> undoHistoryVisible = true
                    "view.braille" -> brailleVisible = true
                    "file.new" -> newScoreVisible = true
                    "score.style" -> editStyleVisible = true
                    "score.page_settings" -> pageSettingsVisible = true
                    "score.measure_properties" -> measurePropsVisible = true
                    "score.transpose" -> transposeVisible = true
                    "score.realize_harmony" -> realizeHarmonyVisible = true
                    "score.select_dialog" -> selectDialogVisible = true
                    "score.select_notes" -> selectDialogVisible = true
                    "score.breaks" -> breaksVisible = true
                    "score.staff_text_properties" -> staffTextPropsVisible = true
                    "score.parts" -> partListVisible = true
                    "file.properties" -> projectPropsVisible = true
                    "file.export" -> exportDialogVisible = true
                    "add.tuplet" -> tupletVisible = true
                    "add.measure" -> insertMeasuresVisible = true
                    "add.measure.before" -> insertMeasuresVisible = true
                    "add.measure.after" -> insertMeasuresVisible = true
                    "play.speed" -> playbackSpeedVisible = true
                    "play.mixer" -> mixerVisible = true
                    "view.zoom_in" -> viewModel.onScale(1.25f)
                    "view.zoom_out" -> viewModel.onScale(0.8f)
                    "view.zoom_reset" -> viewModel.onScale(1.0f)
                    "view.page" -> editViewModel.setViewMode(ViewMode.PAGE)
                    "view.horizontal" -> editViewModel.setViewMode(ViewMode.HORIZONTAL)
                    "view.single" -> editViewModel.setViewMode(ViewMode.SINGLE)
                    "view.continuous" -> editViewModel.setViewMode(ViewMode.CONTINUOUS)
                    "view.concert_pitch" -> editViewModel.toggleConcertPitch()
                    "add.notes" -> editViewModel.toggleNoteInput()
                    "edit.undo" -> editViewModel.undo()
                    "edit.redo" -> editViewModel.redo()
                }
            },
            onDismiss = { commandPaletteVisible = false },
        )
    }

    // 时间轴
    if (timelineVisible) {
        TimelineSheet(
            measures = editViewModel.timelineMeasures.value,
            onMeasureClick = { _ -> /* TODO: 跳转到小节 */ },
            onDismiss = { timelineVisible = false },
        )
    }

    // 选择过滤器
    if (selectionFilterVisible) {
        SelectionFilterSheet(editViewModel) { selectionFilterVisible = false }
    }

    // 混音器
    if (mixerVisible) {
        MixerPanel(editViewModel) { mixerVisible = false }
    }

    // 撤销历史
    if (undoHistoryVisible) {
        UndoHistorySheet(editViewModel) { undoHistoryVisible = false }
    }

    // 元素上下文菜单
    ElementContextMenu(
        expanded = elementMenuVisible,
        elementType = editViewModel.selectedElementType.value,
        onDismiss = { elementMenuVisible = false },
        onAction = { action ->
            when (action) {
                "edit" -> inspectorVisible = true
                "props" -> inspectorVisible = true
                "measure_props" -> measurePropsVisible = true
                "tuplet" -> tupletVisible = true
                "edit_lyrics" -> inspectorVisible = true
                "edit_chord" -> inspectorVisible = true
            }
        },
    )

    // 钢琴键盘
    if (pianoKeyboardVisible) {
        ModalBottomSheet(onDismissRequest = { pianoKeyboardVisible = false }) {
            PianoKeyboardPanel(onNoteClick = { _ -> })
        }
    }

    // 鼓组
    if (drumsetVisible) {
        ModalBottomSheet(onDismissRequest = { drumsetVisible = false }) {
            DrumsetPanel(onPadClick = { _ -> })
        }
    }

    // 搜索
    if (searchVisible) {
        SearchPopup(onSelect = { _ -> }, onDismiss = { searchVisible = false })
    }

    // 盲文视图
    if (brailleVisible) {
        BrailleView(
            text = scoreTitle,
            onDismiss = { brailleVisible = false },
        )
    }

    // ===== 编辑对话框 =====
    if (newScoreVisible) {
        NewScoreWizardDialog(
            onCreate = { _ -> newScoreVisible = false },
            onDismiss = { newScoreVisible = false },
        )
    }
    if (editStyleVisible) {
        EditStyleDialog { editStyleVisible = false }
    }
    if (transposeVisible) {
        TransposeDialog(onTranspose = { _ -> transposeVisible = false }, onDismiss = { transposeVisible = false })
    }
    if (tupletVisible) {
        TupletDialog(onCreate = { _, _ -> tupletVisible = false }, onDismiss = { tupletVisible = false })
    }
    if (measurePropsVisible) {
        MeasurePropertiesDialog(measureIndex = currentMeasure, onDismiss = { measurePropsVisible = false })
    }
    if (pageSettingsVisible) {
        PageSettingsDialog { pageSettingsVisible = false }
    }
    if (projectPropsVisible) {
        ProjectPropertiesDialog { projectPropsVisible = false }
    }
    if (masterPaletteVisible) {
        MasterPaletteDialog(onInsert = { _ -> }, onDismiss = { masterPaletteVisible = false })
    }
    if (dynamicPopupVisible) {
        DynamicPopup(onSelect = { _ -> dynamicPopupVisible = false }, onDismiss = { dynamicPopupVisible = false })
    }
    if (voicesPopupVisible) {
        VoicesPopup(editViewModel) { voicesPopupVisible = false }
    }
    if (capoPopupVisible) {
        CapoPopup(onSelect = { _ -> }, onDismiss = { capoPopupVisible = false })
    }
    if (playbackSpeedVisible) {
        PlaybackSpeedPopup(currentBpm = bpm, onSelect = { playbackViewModel.setBpm(it) }, onDismiss = { playbackSpeedVisible = false })
    }
    if (breaksVisible) {
        BreaksDialog(onAction = { _ -> breaksVisible = false }, onDismiss = { breaksVisible = false })
    }
    if (realizeHarmonyVisible) {
        RealizeHarmonyDialog(onOptions = { _ -> realizeHarmonyVisible = false }, onDismiss = { realizeHarmonyVisible = false })
    }
    if (selectDialogVisible) {
        SelectDialog(onSelect = { _ -> selectDialogVisible = false }, onDismiss = { selectDialogVisible = false })
    }
    if (staffTextPropsVisible) {
        StaffTextPropertiesDialog { staffTextPropsVisible = false }
    }
    if (editGridSizeVisible) {
        EditGridSizeDialog(onSet = { _ -> editGridSizeVisible = false }, onDismiss = { editGridSizeVisible = false })
    }
    if (selectMeasuresVisible) {
        SelectMeasuresDialog(onSelect = { _ -> selectMeasuresVisible = false }, onDismiss = { selectMeasuresVisible = false })
    }
    if (insertMeasuresVisible) {
        InsertMeasuresDialog(onInsert = { _ -> insertMeasuresVisible = false }, onDismiss = { insertMeasuresVisible = false })
    }
}
