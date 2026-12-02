// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - CommandPaletteSheet
 *
 * 桌面版 MuseScore Studio 没有专门的命令面板,但功能分散在菜单栏、Inspector、
 * 调色板、各种弹窗中。Android 端因屏幕空间有限且桌面菜单栏不适用,本命令面板
 * 收录所有编辑功能入口,确保"UI 必须囊括所有功能"。
 *
 * 类似 VSCode 命令面板:支持模糊搜索,按分类分组,单击触发对应回调。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LocalActivity
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NewLabel
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

/** 命令项。 */
data class CommandItem(
    val id: String,
    val title: String,
    val category: String,
    val icon: ImageVector,
    val description: String = "",
)

/** 命令面板的所有命令清单(覆盖桌面版所有功能入口)。 */
private fun allCommands(): List<CommandItem> = listOf(
    // === 文件 ===
    CommandItem("file.new", "新建谱面", "文件", Icons.Default.NoteAdd),
    CommandItem("file.open", "打开文件", "文件", Icons.Default.LibraryMusic),
    CommandItem("file.save", "保存", "文件", Icons.Default.Save),
    CommandItem("file.save_as", "另存为...", "文件", Icons.Default.Save),
    CommandItem("file.export", "导出...", "文件", Icons.Default.Image),
    CommandItem("file.print", "打印...", "文件", Icons.Default.Print),
    CommandItem("file.properties", "项目属性...", "文件", Icons.Default.Settings),
    CommandItem("file.close", "关闭谱面", "文件", Icons.Default.Delete),

    // === 编辑 ===
    CommandItem("edit.undo", "撤销", "编辑", Icons.Default.Redo),
    CommandItem("edit.redo", "重做", "编辑", Icons.Default.Redo),
    CommandItem("edit.copy", "复制", "编辑", Icons.Default.ContentCopy),
    CommandItem("edit.cut", "剪切", "编辑", Icons.Default.ContentCut),
    CommandItem("edit.paste", "粘贴", "编辑", Icons.Default.ContentCopy),
    CommandItem("edit.delete", "删除", "编辑", Icons.Default.Delete),
    CommandItem("edit.select_all", "全选", "编辑", Icons.Default.ViewAgenda),
    CommandItem("edit.find", "查找...", "编辑", Icons.Default.Search),
    CommandItem("edit.history", "撤销历史...", "编辑", Icons.Default.History),

    // === 视图 ===
    CommandItem("view.page", "页面视图", "视图", Icons.Default.Preview),
    CommandItem("view.horizontal", "连播视图", "视图", Icons.Default.ViewAgenda),
    CommandItem("view.single", "单行视图", "视图", Icons.Default.Straighten),
    CommandItem("view.continuous", "连续视图", "视图", Icons.Default.Timeline),
    CommandItem("view.zoom_in", "放大", "视图", Icons.Default.Search),
    CommandItem("view.zoom_out", "缩小", "视图", Icons.Default.Search),
    CommandItem("view.zoom_reset", "重置缩放", "视图", Icons.Default.Tune),
    CommandItem("view.zoom_fit", "适配宽度", "视图", Icons.Default.Straighten),
    CommandItem("view.concert_pitch", "音乐会音高", "视图", Icons.Default.MusicNote),
    CommandItem("view.show_invisible", "显示不可见元素", "视图", Icons.Default.Visibility),
    CommandItem("view.show_unprintable", "显示不可打印", "视图", Icons.Default.Visibility),
    CommandItem("view.show_frames", "显示框架", "视图", Icons.Default.ViewAgenda),
    CommandItem("view.show_page_margins", "显示页边距", "视图", Icons.Default.Straighten),
    CommandItem("view.show_sound_flags", "显示声音标志", "视图", Icons.Default.VolumeUp),
    CommandItem("view.braille", "盲文视图", "视图", Icons.Default.Preview),

    // === 添加 ===
    CommandItem("add.notes", "音符输入模式", "添加", Icons.Default.Edit),
    CommandItem("add.rest", "插入休止符", "添加", Icons.Default.MusicNote),
    CommandItem("add.tuplet", "连音...", "添加", Icons.Default.Repeat),
    CommandItem("add.measure", "插入小节", "添加", Icons.Default.NoteAdd),
    CommandItem("add.measure.before", "在前插入小节", "添加", Icons.Default.NoteAdd),
    CommandItem("add.measure.after", "在后插入小节", "添加", Icons.Default.NoteAdd),
    CommandItem("add.frame.horizontal", "水平框架", "添加", Icons.Default.ViewAgenda),
    CommandItem("add.frame.vertical", "垂直框架", "添加", Icons.Default.Straighten),
    CommandItem("add.frame.text", "文本框架", "添加", Icons.Default.Edit),
    CommandItem("add.text.staff", "员工文本", "添加", Icons.Default.Edit),
    CommandItem("add.text.system", "系统文本", "添加", Icons.Default.Edit),
    CommandItem("add.text.tempo", "速度文本", "添加", Icons.Default.MusicNote),
    CommandItem("add.text.chord", "和弦符号", "添加", Icons.Default.MusicNote),
    CommandItem("add.text.lyrics", "歌词", "添加", Icons.Default.Edit),
    CommandItem("add.text.dynamics", "力度", "添加", Icons.Default.VolumeUp),
    CommandItem("add.text.fingering", "指法", "添加", Icons.Default.Edit),
    CommandItem("add.text.instrument", "乐器变更", "添加", Icons.Default.LibraryMusic),
    CommandItem("add.text.rehearsal", "排练标记", "添加", Icons.Default.LocalActivity),
    CommandItem("add.barline", "小节线", "添加", Icons.Default.ViewAgenda),
    CommandItem("add.clef", "谱号", "添加", Icons.Default.MusicNote),
    CommandItem("add.keysig", "调号", "添加", Icons.Default.MusicNote),
    CommandItem("add.timesig", "拍号", "添加", Icons.Default.MusicNote),
    CommandItem("add.slur", "连音线", "添加", Icons.Default.MusicNote),
    CommandItem("add.tie", "延音线", "添加", Icons.Default.MusicNote),
    CommandItem("add.glissando", "滑音", "添加", Icons.Default.MusicNote),
    CommandItem("add.hairpin", "力度线", "添加", Icons.Default.Equalizer),
    CommandItem("add.articulation", "发音记号", "添加", Icons.Default.GraphicEq),
    CommandItem("add.fermata", "延音记号", "添加", Icons.Default.History),
    CommandItem("add.ornament", "装饰音", "添加", Icons.Default.Brush),
    CommandItem("add.tremolo", "颤音", "添加", Icons.Default.Repeat),
    CommandItem("add.marker", "标记", "添加", Icons.Default.Bookmark),
    CommandItem("add.jump", "跳跃", "添加", Icons.Default.Repeat),
    CommandItem("add.repeat", "重复记号", "添加", Icons.Default.Repeat),
    CommandItem("add.image", "图像", "添加", Icons.Default.Image),
    CommandItem("add.fret_diagram", "指板图", "添加", Icons.Default.Piano),
    CommandItem("add.bend", "弯音", "添加", Icons.Default.GraphicEq),

    // === 谱面 ===
    CommandItem("score.style", "编辑样式...", "谱面", Icons.Default.Brush),
    CommandItem("score.page_settings", "页面设置...", "谱面", Icons.Default.Straighten),
    CommandItem("score.measure_properties", "小节属性...", "谱面", Icons.Default.Tune),
    CommandItem("score.transpose", "移调...", "谱面", Icons.Default.MusicNote),
    CommandItem("score.realize_harmony", "实现和声...", "谱面", Icons.Default.MusicNote),
    CommandItem("score.select_dialog", "选择...", "谱面", Icons.Default.Search),
    CommandItem("score.select_notes", "选择音符...", "谱面", Icons.Default.Search),
    CommandItem("score.breaks", "断行...", "谱面", Icons.Default.ViewAgenda),
    CommandItem("score.implode", "向下合并", "谱面", Icons.Default.ViewAgenda),
    CommandItem("score.explode", "向上展开", "谱面", Icons.Default.ViewAgenda),
    CommandItem("score.realize_chord_symbols", "实现和弦符号", "谱面", Icons.Default.MusicNote),
    CommandItem("score.resequencen", "重新编号小节", "谱面", Icons.Default.ViewAgenda),
    CommandItem("score.swap_cr", "交换八度", "谱面", Icons.Default.Repeat),
    CommandItem("score.parts", "分谱...", "谱面", Icons.Default.LibraryMusic),
    CommandItem("score.edit_drumset", "编辑鼓组...", "谱面", Icons.Default.MusicNote),
    CommandItem("score.staff_text_properties", "员工文本属性...", "谱面", Icons.Default.Edit),
    CommandItem("score.edit_string_data", "编辑弦数据...", "谱面", Icons.Default.Piano),

    // === 工具 ===
    CommandItem("tools.transpose", "移调工具", "工具", Icons.Default.MusicNote),
    CommandItem("tools.explore", "音程探索", "工具", Icons.Default.MusicNote),
    CommandItem("tools.piano_keyboard", "钢琴键盘面板", "工具", Icons.Default.Piano),
    CommandItem("tools.drumset_panel", "鼓组面板", "工具", Icons.Default.MusicNote),
    CommandItem("tools.timeline", "时间轴", "工具", Icons.Default.Timeline),
    CommandItem("tools.selection_filter", "选择过滤器", "工具", Icons.Default.Tune),
    CommandItem("tools.mixer", "混音器", "工具", Icons.Default.Equalizer),
    CommandItem("tools.play_panel", "播放面板", "工具", Icons.Default.VolumeUp),
    CommandItem("tools.master_palette", "主调色板", "工具", Icons.Default.Palette),
    CommandItem("tools.search", "搜索", "工具", Icons.Default.Search),

    // === 播放 ===
    CommandItem("play.play", "播放/暂停", "播放", Icons.Default.MusicNote),
    CommandItem("play.stop", "停止", "播放", Icons.Default.Delete),
    CommandItem("play.rewind", "回到开始", "播放", Icons.Default.Repeat),
    CommandItem("play.loop", "循环", "播放", Icons.Default.Repeat),
    CommandItem("play.speed", "播放速度...", "播放", Icons.Default.Tune),
    CommandItem("play.mixer", "混音器...", "播放", Icons.Default.Equalizer),
    CommandItem("play.sound_flags", "声音标志...", "播放", Icons.Default.VolumeUp),
    CommandItem("play.midi_input", "MIDI 输入", "播放", Icons.Default.Piano),

    // === 偏好 ===
    CommandItem("prefs.general", "通用偏好", "偏好", Icons.Default.Settings),
    CommandItem("prefs.appearance", "外观偏好", "偏好", Icons.Default.Brush),
    CommandItem("prefs.audio_midi", "音频 MIDI 偏好", "偏好", Icons.Default.VolumeUp),
    CommandItem("prefs.note_input", "音符输入偏好", "偏好", Icons.Default.Edit),
    CommandItem("prefs.score", "谱面偏好", "偏好", Icons.Default.MusicNote),
    CommandItem("prefs.shortcuts", "快捷键偏好", "偏好", Icons.Default.Tune),
    CommandItem("prefs.canvas", "画布偏好", "偏好", Icons.Default.Straighten),
    CommandItem("prefs.folders", "文件夹偏好", "偏好", Icons.Default.LibraryMusic),
    CommandItem("prefs.import", "导入偏好", "偏好", Icons.Default.NewLabel),
    CommandItem("prefs.save_publish", "保存与发布偏好", "偏好", Icons.Default.Save),
    CommandItem("prefs.braille", "盲文偏好", "偏好", Icons.Default.Preview),
    CommandItem("prefs.update", "更新偏好", "偏好", Icons.Default.NewLabel),
    CommandItem("prefs.advanced", "高级偏好", "偏好", Icons.Default.Tune),

    // === 关于 ===
    CommandItem("about.musicxml", "关于 MusicXML", "关于", Icons.Default.MusicNote),
    CommandItem("about.app", "关于 muses_go", "关于", Icons.Default.NewLabel),
)

/** 命令面板弹层。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandPaletteSheet(
    onAction: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val commands = remember(query) {
        val all = allCommands()
        if (query.isBlank()) all
        else all.filter {
            it.title.contains(query, ignoreCase = true) ||
            it.category.contains(query, ignoreCase = true) ||
            it.id.contains(query, ignoreCase = true)
        }
    }
    // 按分类分组
    val grouped = commands.groupBy { it.category }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimensions.DEFAULT_PADDING.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("搜索命令...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp / 2),
            ) {
                grouped.forEach { (category, items) ->
                    item {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        )
                    }
                    items(items) { cmd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                cmd.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            TextButton(
                                onClick = {
                                    onAction(cmd.id)
                                    onDismiss()
                                },
                            ) {
                                Text(cmd.title)
                            }
                        }
                    }
                }
            }
        }
    }
}
