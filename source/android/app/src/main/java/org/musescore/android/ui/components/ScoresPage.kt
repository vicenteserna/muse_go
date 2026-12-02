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
 * ScoresPage.kt - 谱面浏览页(对应桌面 ScoresPage)
 *
 * 展示最近谱面缩略图(网格),并通过 SAF(ActivityResultContracts.OpenDocument)
 * 选择本地文件打开。
 *
 * Stub 模式:缩略图用占位 Box 替代,真实缩略图渲染由 native 接入后激活。
 */
package org.musescore.android.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions

private data class ScoreItem(val title: String, val composer: String)

private val PLACEHOLDER_SCORES = listOf(
    ScoreItem("Reunion", "T. Conrady"),
    ScoreItem("Amazing Grace", "Trad."),
    ScoreItem("Triumph", "T. Conrady"),
    ScoreItem("Moonlight Sonata", "L. v. Beethoven"),
    ScoreItem("Für Elise", "L. v. Beethoven"),
    ScoreItem("Canon in D", "J. Pachelbel"),
)

/**
 * 谱面浏览页 Composable。
 *
 * @param onOpenScore 打开文件回调,参数为用户选择的 URI
 * @param onClose     关闭页面回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoresPage(
    onOpenScore: (android.net.Uri) -> Unit,
    onClose: () -> Unit,
) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) onOpenScore(uri)
    }
    val launchSaF = {
        launcher.launch(
            arrayOf(
                "application/x-musescore",
                "application/x-musescore+xml",
                "application/vnd.recordare.musicxml",
                "application/vnd.recordare.musicxml+xml",
                "audio/midi",
                "application/octet-stream",
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("我的谱面") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { launchSaF() }) {
                        Icon(Icons.Default.Folder, contentDescription = "打开文件")
                    }
                },
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Dimensions.DEFAULT_PADDING.dp),
            verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
        ) {
            items(PLACEHOLDER_SCORES) { item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
                            .padding(Dimensions.DEFAULT_PADDING.dp),
                    ) {
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            item.composer,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
    }
}
