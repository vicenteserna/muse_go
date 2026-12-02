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
 * HomeScreen.kt - 首页(最近文件列表)
 *
 * 应用启动后默认展示的页面,作为 `NavHost` 的 `home` 路由目标(参见 [MuseScoreApp])。
 *
 * 布局:
 *  - 顶部 [TopAppBar]:固定标题 `MuseScore`,右侧"打开文件"按钮(触发 [onOpenFileClick]);
 *  - 中间 [LazyColumn]:展示 [RecentFile] 列表,每项为一张 [Card],显示文件名 + 修改时间;
 *  - 右下角 [FloatingActionButton]:第二个"打开"入口,与顶部按钮行为一致。
 *
 * 占位策略:
 *  - 当 [recentFiles] 为空(初始调用未传入数据)时,内部使用
 *    `remember { mutableStateListOf(...) }` 注入 3 条假数据用于 UI 预览;
 *  - 后续接入真实数据库 / SAF 历史记录后,调用方应直接传入 [recentFiles] 覆盖占位数据。
 *
 * 依赖提醒:
 *  - [TopAppBar] / [FloatingActionButton] / [Card] 在 Material 3 中标记为
 *    `@ExperimentalMaterial3Api`,本 Composable 已 `@OptIn`;
 *  - `Icons.Default.MusicNote` / `Folder` 等可能位于 `material-icons-extended`,
 *    若编译期 `Unresolved reference`,请添加:
 *    ```
 *    implementation("androidx.compose.material:material-icons-extended")
 *    ```
 *
 * @see RecentFile
 * @see MuseScoreApp
 */
package org.musescore.android.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.theme.Dimensions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 首页 Composable。
 *
 * @param recentFiles      最近文件列表;为空时使用占位假数据
 * @param onFileClick      文件项点击回调(参数为被点击的 [RecentFile])
 * @param onSettingsClick  "设置"按钮回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    recentFiles: List<RecentFile> = emptyList(),
    onFileClick: (RecentFile) -> Unit = {},
    onSettingsClick: () -> Unit = {},
) {
    // SAF 文件选择器:点击顶部"打开文件"或右下角 FAB 时触发
    // 选中文件后构造 RecentFile 调用 onFileClick,与点击列表项走同一路径
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            // 从 URI 末段提取文件名作为显示标题与 name 字段
            val displayName = uri.lastPathSegment?.substringAfterLast('/')
                ?: uri.toString().substringAfterLast('/')
            val newFile = RecentFile(
                uri = uri.toString(),
                name = displayName,
                lastModified = System.currentTimeMillis(),
                title = displayName.substringBeforeLast('.').ifEmpty { displayName },
            )
            onFileClick(newFile)
        }
    }

    // SAF 启动入口:同时给 TopAppBar 与 FAB 用
    val launchSaF = {
        // MIME 类型:.mscz/.mscx/.musicxml/.mxl/.mid/.midi/.kar
        openDocumentLauncher.launch(
            arrayOf(
                "application/x-musescore",
                "application/x-musescore+xml",
                "application/vnd.recordare.musicxml",
                "application/vnd.recordare.musicxml+xml",
                "audio/midi",
                "audio/x-midi",
                "audio/kar",
                "application/octet-stream",
            )
        )
    }

    // 占位假数据:外层未提供 recentFiles 时,注入 3 条用于 UI 预览。
    val placeholderFiles = remember {
        mutableStateListOf(
            RecentFile(
                uri = "content://placeholder/reunion.mscz",
                name = "Reunion.mscz",
                lastModified = System.currentTimeMillis() - 86_400_000L,
                title = "Reunion",
            ),
            RecentFile(
                uri = "content://placeholder/amazing_grace.mscz",
                name = "Amazing_grace.mscz",
                lastModified = System.currentTimeMillis() - 2L * 86_400_000L,
                title = "Amazing Grace",
            ),
            RecentFile(
                uri = "content://placeholder/triumph.mscz",
                name = "Triumph.mscz",
                lastModified = System.currentTimeMillis() - 7L * 86_400_000L,
                title = "Triumph",
            ),
        )
    }
    val displayFiles = if (recentFiles.isEmpty()) placeholderFiles else recentFiles

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MuseScore") },
                actions = {
                    IconButton(onClick = { launchSaF() }) {
                        Icon(Icons.Default.Folder, contentDescription = "打开文件")
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { launchSaF() }) {
                Icon(Icons.Default.Add, contentDescription = "打开")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(Dimensions.DEFAULT_PADDING.dp),
            verticalArrangement = Arrangement.spacedBy(Dimensions.DEFAULT_MARGIN.dp),
        ) {
            items(displayFiles) { file ->
                RecentFileCard(file = file, onClick = { onFileClick(file) })
            }
        }
    }
}

/**
 * 最近文件卡片项。
 *
 * 左侧谱面图标 + 右侧两行文本(标题 / 修改时间),整体可点击。
 *
 * @param file    文件数据
 * @param onClick 点击回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecentFileCard(
    file: RecentFile,
    onClick: () -> Unit,
) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val dateText = remember(file.lastModified) {
        dateFormat.format(Date(file.lastModified))
    }

    Card(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimensions.DEFAULT_PADDING.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                modifier = Modifier.size(Dimensions.ICON_SIZE_LARGE.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(Dimensions.DEFAULT_PADDING.dp))
            Column {
                Text(
                    text = file.title.ifEmpty { file.name },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
