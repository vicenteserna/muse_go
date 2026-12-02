// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - ElementContextMenu
 *
 * 对应桌面版右键菜单。在 Android 端以长按触发的 DropdownMenu 实现。
 *
 * 根据当前选中元素类型,显示对应的编辑操作:
 *  - 音符:编辑 / 删除 / 复制 / 剪切 / 翻转 / 改变声部 / 转为休止符
 *  - 小节:删除 / 插入 / 拆分 / 合并 / 属性
 *  - 谱号/调号/拍号:删除 / 属性
 *  - 文本:编辑 / 删除 / 字体
 *  - 全局:剪切/复制/粘贴/撤销/重做
 */
package org.musescore.android.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.ElementType

/**
 * 元素上下文菜单。在长按位置由 DropdownMenu 展示。
 *
 * @param expanded 是否展开
 * @param elementType 当前选中元素类型(决定菜单项)
 * @param onDismiss 关闭回调
 * @param onAction 菜单项回调(action 为字符串标识)
 */
@Composable
fun ElementContextMenu(
    expanded: Boolean,
    elementType: ElementType,
    onDismiss: () -> Unit,
    onAction: (String) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        // 通用项
        DropdownMenuItem(
            text = { Text("编辑") },
            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
            onClick = { onDismiss(); onAction("edit") },
        )
        DropdownMenuItem(
            text = { Text("剪切") },
            leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
            onClick = { onDismiss(); onAction("cut") },
        )
        DropdownMenuItem(
            text = { Text("复制") },
            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
            onClick = { onDismiss(); onAction("copy") },
        )
        DropdownMenuItem(
            text = { Text("粘贴") },
            leadingIcon = { Icon(Icons.Default.ContentPaste, contentDescription = null) },
            onClick = { onDismiss(); onAction("paste") },
        )
        DropdownMenuItem(
            text = { Text("删除") },
            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
            onClick = { onDismiss(); onAction("delete") },
        )

        // 根据元素类型追加专属项
        when (elementType) {
            ElementType.NOTE, ElementType.CHORD -> {
                DropdownMenuItem(
                    text = { Text("翻转符干") },
                    leadingIcon = { Icon(Icons.Default.FlipCameraAndroid, contentDescription = null) },
                    onClick = { onDismiss(); onAction("flip_stem") },
                )
                DropdownMenuItem(
                    text = { Text("改为休止符") },
                    leadingIcon = { Icon(Icons.Default.Pause, contentDescription = null) },
                    onClick = { onDismiss(); onAction("to_rest") },
                )
                DropdownMenuItem(
                    text = { Text("转连音") },
                    leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                    onClick = { onDismiss(); onAction("tuplet") },
                )
                DropdownMenuItem(
                    text = { Text("添加发音记号") },
                    leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null) },
                    onClick = { onDismiss(); onAction("articulation") },
                )
                DropdownMenuItem(
                    text = { Text("添加装饰音") },
                    leadingIcon = { Icon(Icons.Default.AcUnit, contentDescription = null) },
                    onClick = { onDismiss(); onAction("ornament") },
                )
            }
            ElementType.REST -> {
                DropdownMenuItem(
                    text = { Text("改为音符") },
                    leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null) },
                    onClick = { onDismiss(); onAction("to_note") },
                )
            }
            ElementType.MEASURE -> {
                DropdownMenuItem(
                    text = { Text("小节属性") },
                    leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                    onClick = { onDismiss(); onAction("measure_props") },
                )
                DropdownMenuItem(
                    text = { Text("拆分小节") },
                    leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                    onClick = { onDismiss(); onAction("split_measure") },
                )
                DropdownMenuItem(
                    text = { Text("合并小节") },
                    leadingIcon = { Icon(Icons.Default.Merge, contentDescription = null) },
                    onClick = { onDismiss(); onAction("merge_measure") },
                )
                DropdownMenuItem(
                    text = { Text("插入小节") },
                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                    onClick = { onDismiss(); onAction("insert_measure") },
                )
            }
            ElementType.CLEF, ElementType.KEYSIG, ElementType.TIMESIG -> {
                DropdownMenuItem(
                    text = { Text("属性") },
                    leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                    onClick = { onDismiss(); onAction("props") },
                )
            }
            ElementType.LYRICS -> {
                DropdownMenuItem(
                    text = { Text("编辑歌词") },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    onClick = { onDismiss(); onAction("edit_lyrics") },
                )
            }
            ElementType.CHORD_SYMBOL -> {
                DropdownMenuItem(
                    text = { Text("编辑和弦符号") },
                    leadingIcon = { Icon(Icons.Default.Audiotrack, contentDescription = null) },
                    onClick = { onDismiss(); onAction("edit_chord") },
                )
            }
            ElementType.SLUR, ElementType.TIE, ElementType.GLISSANDO -> {
                DropdownMenuItem(
                    text = { Text("反转方向") },
                    leadingIcon = { Icon(Icons.Default.FlipCameraAndroid, contentDescription = null) },
                    onClick = { onDismiss(); onAction("flip_direction") },
                )
            }
            else -> {
                DropdownMenuItem(
                    text = { Text("属性") },
                    leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                    onClick = { onDismiss(); onAction("props") },
                )
            }
        }
    }
}
