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
 * AboutScreen.kt - 关于页面
 *
 * 展示应用信息:
 *  - 应用图标与名称
 *  - 版本号
 *  - 开源协议(GPL-3.0)
 *  - 第三方组件列表
 *  - 版权信息
 *  - 致谢
 *
 * 与 [MuseScoreApp] 的 `about` 路由对应。
 *
 * @see SettingsScreen
 * @see MuseScoreApp
 */
package org.musescore.android.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("关于") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // —— 应用图标 ——
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(96.dp),
            )

            Spacer(modifier = Modifier.padding(top = 16.dp))

            // —— 应用名称 ——
            Text(
                text = "muses_go",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "基于 MuseScore 4.5 的 Android 移植版",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.padding(top = 8.dp))

            Text(
                text = "版本 0.1.0 (Skeleton)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "构建于 2026-07-19",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.padding(top = 24.dp))

            // —— 简介 ——
            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text(
                        text = "项目简介",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    Text(
                        text = "muses_go 是 MuseScore 4.5 在 Android 平台的移植版本。" +
                            "项目目标是将桌面端完整的乐谱编辑能力扩展到 Android 平板," +
                            "通过触控优化、PPI 智能适配、JNI 桥接等技术," +
                            "让移动端用户也能进行专业的乐谱编辑与回放。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Spacer(modifier = Modifier.padding(top = 16.dp))

            // —— 关键技术 ——
            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text(
                        text = "技术栈",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    BulletItem("UI: Kotlin + Jetpack Compose + Material 3")
                    BulletItem("Native: C++ + Qt6 + NDK r25c + JNI")
                    BulletItem("音频: Oboe / FluidSynth (规划中)")
                    BulletItem("构建: Gradle 8.7 + AGP 8.5.0 + CMake 3.22.1")
                    BulletItem("minSdk 28 (Android 9) / targetSdk 34 (Android 14)")
                }
            }

            Spacer(modifier = Modifier.padding(top = 16.dp))

            // —— 第三方组件 ——
            Card(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text(
                        text = "第三方组件",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    BulletItem("MuseScore 4.5 (GPL-3.0) - MuseScore BVBA")
                    BulletItem("Qt 6.7.3 (LGPL-3.0) - The Qt Company")
                    BulletItem("Android NDK r25c - Google")
                    BulletItem("Jetpack Compose (Apache-2.0) - Google")
                    BulletItem("Kotlin 1.9.24 (Apache-2.0) - JetBrains")
                    BulletItem("Material 3 Components (Apache-2.0) - Google")
                }
            }

            Spacer(modifier = Modifier.padding(top = 16.dp))

            // —— 开源协议 ——
            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.gnu.org/licenses/gpl-3.0.html"))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                },
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text(
                        text = "开源协议",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    Text(
                        text = "本应用遵循 GPL-3.0-only 协议开源。" +
                            "源代码与编译产物可自由获取、修改与分发," +
                            "但衍生作品必须同样以 GPL-3.0 协议发布。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    Text(
                        text = "查看 GPL-3.0 完整协议 ›",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.padding(top = 16.dp))

            // —— 版权 ——
            Text(
                text = "© 2026 muses_go contributors\n" +
                    "© 2024 MuseScore Limited (original work)\n" +
                    "MuseScore 是 MuseScore BVBA 的商标。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.padding(top = 24.dp))

            // —— 致谢 ——
            Text(
                text = "致谢",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.padding(top = 8.dp))
            Text(
                text = "感谢 MuseScore 开源社区为本项目提供的坚实基础。" +
                    "感谢 Qt Company 提供跨平台 C++ 框架。" +
                    "感谢 JetBrains 提供 Kotlin 语言与开发工具。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun BulletItem(text: String) {
    ListItem(
        headlineContent = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        leadingContent = { Text("•", style = MaterialTheme.typography.bodyLarge) },
    )
}
