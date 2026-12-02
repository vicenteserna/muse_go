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
 * SettingsScreen.kt - 设置页面
 *
 * 提供应用级配置入口:
 *  - 主题切换(跟随系统 / 浅色 / 深色)
 *  - 动态取色开关(Android 12+)
 *  - 关于 → 跳转 About 页
 *  - 反馈 / 帮助(打开外部浏览器)
 *  - 版本信息
 *
 * 与 [MuseScoreApp] 的 `settings` 路由对应。
 *
 * @see AboutScreen
 * @see MuseScoreApp
 */
package org.musescore.android.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 主题模式枚举。 */
enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
}

/** 主题状态(全局可变,实际项目应放在 ViewModel + DataStore 中)。 */
var appThemeMode = mutableStateOf(ThemeMode.SYSTEM)
    private set
var appDynamicColor = mutableStateOf(true)
    private set

/** 版本号占位(实际项目应从 BuildConfig 读取)。 */
private const val APP_VERSION = "0.1.0 (Skeleton)"
private const val APP_BUILD_DATE = "2026-07-19"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit = {},
    onAboutClick: () -> Unit = {},
) {
    val context = LocalContext.current
    var themeMode by remember { appThemeMode }
    var dynamicColor by remember { appDynamicColor }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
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
                .verticalScroll(rememberScrollState()),
        ) {
            // —— 外观 Section ——
            SectionHeader("外观")
            ListItem(
                leadingContent = { Icon(Icons.Default.Palette, contentDescription = null) },
                headlineContent = { Text("主题模式") },
                supportingContent = { Text(themeMode.label) },
                trailingContent = {
                    IconButton(onClick = {
                        // 循环切换:SYSTEM → LIGHT → DARK → SYSTEM
                        themeMode = when (themeMode) {
                            ThemeMode.SYSTEM -> ThemeMode.LIGHT
                            ThemeMode.LIGHT -> ThemeMode.DARK
                            ThemeMode.DARK -> ThemeMode.SYSTEM
                        }
                        appThemeMode.value = themeMode
                    }) {
                        Text(
                            when (themeMode) {
                                ThemeMode.SYSTEM -> "☀ ☾"
                                ThemeMode.LIGHT -> "☀"
                                ThemeMode.DARK -> "☾"
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ListItem(
                    leadingContent = { Icon(Icons.Default.BrightnessAuto, contentDescription = null) },
                    headlineContent = { Text("动态取色") },
                    supportingContent = { Text("从壁纸提取主色调(Android 12+)") },
                    trailingContent = {
                        Switch(
                            checked = dynamicColor,
                            onCheckedChange = {
                                dynamicColor = it
                                appDynamicColor.value = it
                            },
                        )
                    },
                )
            }

            HorizontalDivider()

            // —— 信息 Section ——
            SectionHeader("关于")
            ListItem(
                leadingContent = { Icon(Icons.Default.Info, contentDescription = null) },
                headlineContent = { Text("关于 muses_go") },
                supportingContent = { Text("版本 $APP_VERSION") },
                modifier = Modifier.fillMaxWidth(),
                trailingContent = { Text("›") },
            )
            // 用 ButtonBox 形式:点击整行触发 onAboutClick
            Spacer(modifier = Modifier.padding(top = 0.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                IconButton(onClick = onAboutClick) {
                    Icon(Icons.Default.Info, contentDescription = "关于")
                }
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text(
                        "关于 muses_go",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        "版本 $APP_VERSION (build $APP_BUILD_DATE)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider()

            // —— 帮助 Section ——
            SectionHeader("帮助")
            ListItem(
                leadingContent = { Icon(Icons.Default.QuestionMark, contentDescription = null) },
                headlineContent = { Text("用户手册") },
                supportingContent = { Text("在线查看 MuseScore 官方文档") },
                trailingContent = { Text("›") },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                IconButton(onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://musescore.org/en/handbook"))
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }) {
                    Icon(Icons.Default.QuestionMark, contentDescription = "用户手册")
                }
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text(
                        "用户手册",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        "https://musescore.org/en/handbook",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HorizontalDivider()

            // —— 设备信息 Section ——
            SectionHeader("设备信息")
            ListItem(
                leadingContent = { Icon(Icons.Default.Smartphone, contentDescription = null) },
                headlineContent = { Text("Android 版本") },
                supportingContent = { Text("${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})") },
            )
            ListItem(
                headlineContent = { Text("设备型号") },
                supportingContent = { Text("${Build.MANUFACTURER} ${Build.MODEL}") },
            )
            ListItem(
                headlineContent = { Text("ABI") },
                supportingContent = { Text(Build.SUPPORTED_ABIS.joinToString(", ")) },
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
