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
 * ExportDialog.kt - 导出对话框
 *
 * 提供把当前谱面导出为多种格式的入口:
 *  - PDF     —— 矢量乐谱(打印质量,默认)
 *  - PNG     —— 位图图像(单页或多页)
 *  - MIDI    —— 标准演奏数据
 *  - MusicXML / MXL —— 通用乐谱交换格式
 *  - MP3 / WAV —— 音频渲染(需 FluidSynth,Android 暂不支持)
 *
 * Stub 模式:
 *  - 不可用选项会自动禁用并提示"需完整 engraving C++ 模块"
 *  - PDF / PNG / MIDI / MusicXML 在 stub 模式下生成空文件占位
 *
 * 交互:
 *  - 选择格式 → 选择导出范围(全部 / 当前分谱 / 选中区段)
 *  - 点击"导出" → 触发 [onExport] 回调并关闭对话框
 *
 * @see ExportFormat
 * @see ExportOptions
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 导出格式枚举。 */
enum class ExportFormat(val label: String, val extension: String) {
    PDF("PDF", "pdf"),
    PNG("PNG", "png"),
    MIDI("MIDI", "mid"),
    MUSICXML("MusicXML", "musicxml"),
    MXL("MXL (压缩)", "mxl"),
    MP3("MP3 (音频)", "mp3"),
    WAV("WAV (音频)", "wav"),
}

/** 导出范围。 */
enum class ExportRange(val label: String) {
    ALL("全部"),
    SELECTED_PART("当前分谱"),
    SELECTION("选中区段"),
}

/** 导出参数(由调用方读取后转给 [org.musescore.android.EngravingBridge] / 写盘逻辑)。 */
data class ExportOptions(
    val format: ExportFormat,
    val range: ExportRange,
    val fileName: String,
)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ExportDialog(
    defaultName: String = "未命名",
    stubMode: Boolean = true,
    onExport: (ExportOptions) -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    var format by remember { mutableStateOf(ExportFormat.PDF) }
    var range by remember { mutableStateOf(ExportRange.ALL) }
    var fileName by remember { mutableStateOf(defaultName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("导出") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("文件名") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("格式", style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ExportFormat.entries.forEach { fmt ->
                        val disabled = stubMode && (fmt == ExportFormat.MP3 || fmt == ExportFormat.WAV)
                        FilterChip(
                            selected = format == fmt,
                            onClick = { if (!disabled) format = fmt },
                            enabled = !disabled,
                            label = { Text(fmt.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = formatIcon(fmt),
                                    contentDescription = null,
                                )
                            },
                        )
                    }
                }

                Text("范围", style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportRange.entries.forEach { r ->
                        FilterChip(
                            selected = range == r,
                            onClick = { range = r },
                            label = { Text(r.label) },
                        )
                    }
                }

                Spacer(Modifier.padding(2.dp))
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (stubMode) Icons.Default.Audiotrack else Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = androidx.compose.material3.MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (stubMode) {
                            "Stub 模式:导出为空占位文件,需要完整 engraving C++ 模块才能生成真实内容"
                        } else {
                            "文件将保存到应用专属外部存储目录"
                        },
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onExport(ExportOptions(format, range, fileName))
                    onDismiss()
                },
            ) {
                Text("导出")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

private fun formatIcon(fmt: ExportFormat) = when (fmt) {
    ExportFormat.PDF -> Icons.Default.PictureAsPdf
    ExportFormat.PNG -> Icons.Default.Image
    ExportFormat.MIDI -> Icons.Default.MusicNote
    ExportFormat.MUSICXML,
    ExportFormat.MXL,
    -> Icons.Default.MusicNote
    ExportFormat.MP3,
    ExportFormat.WAV,
    -> Icons.Default.Audiotrack
}
