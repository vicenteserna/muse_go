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
 * NewScoreWizardDialog.kt - 新建谱面向导
 *
 * 对应桌面版 NewScoreWizard。通过 AlertDialog + 步骤指示 + 表单收集:
 *  - 标题 / 作曲
 *  - 调号(下拉)
 *  - 拍号(下拉)
 *  - 速度名 / BPM
 *  - 小节数
 *
 * Stub 模式:仅生成 [NewScoreOptions] 回调,真实谱面创建由 native 接入后激活。
 */
package org.musescore.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import org.musescore.android.ui.theme.Dimensions

/** 新建谱面参数。 */
data class NewScoreOptions(
    val title: String,
    val composer: String,
    val keySig: String,
    val timeSig: String,
    val tempo: String,
    val bpm: Int,
    val measures: Int,
)

private val KEY_SIGS = listOf("C major", "G major", "F major", "D major", "A minor", "E minor")
private val TIME_SIGS = listOf("4/4", "3/4", "2/4", "6/8", "5/4", "12/8")
private val TEMPO_NAMES = listOf("Largo", "Andante", "Moderato", "Allegro", "Presto")

/**
 * 新建谱面向导 Composable。
 *
 * @param onCreate  创建回调,参数为填写的 [NewScoreOptions]
 * @param onDismiss 取消回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewScoreWizardDialog(
    onCreate: (NewScoreOptions) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var composer by remember { mutableStateOf("") }
    var keySig by remember { mutableStateOf(KEY_SIGS.first()) }
    var timeSig by remember { mutableStateOf(TIME_SIGS.first()) }
    var tempo by remember { mutableStateOf(TEMPO_NAMES[3]) }
    var bpm by remember { mutableStateOf("120") }
    var measures by remember { mutableStateOf("32") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建谱面 · 步骤 1/1") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_PADDING.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("标题") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = composer, onValueChange = { composer = it }, label = { Text("作曲") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DropdownField("调号", KEY_SIGS, keySig) { keySig = it }
                DropdownField("拍号", TIME_SIGS, timeSig) { timeSig = it }
                DropdownField("速度", TEMPO_NAMES, tempo) { tempo = it }
                OutlinedTextField(value = bpm, onValueChange = { bpm = it.filter { c -> c.isDigit() } }, label = { Text("BPM") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = measures, onValueChange = { measures = it.filter { c -> c.isDigit() } }, label = { Text("小节数") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onCreate(
                    NewScoreOptions(
                        title = title.ifBlank { "未命名" },
                        composer = composer,
                        keySig = keySig,
                        timeSig = timeSig,
                        tempo = tempo,
                        bpm = bpm.toIntOrNull() ?: 120,
                        measures = measures.toIntOrNull() ?: 32,
                    ),
                )
            }) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun DropdownField(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(label, modifier = Modifier.padding(end = Dimensions.DEFAULT_MARGIN.dp), style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { expanded = true }) { Text(selected) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { o -> DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(o); expanded = false }) }
        }
    }
}
