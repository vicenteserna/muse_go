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
 * MuseScoreApp.kt - 应用根 Composable(NavHost 导航宿主)
 *
 * 作为 [androidx.activity.ComponentActivity] `setContent` 中的根 Composable,持有
 * [androidx.navigation.NavHost] 并定义四条路由:
 *
 *  - `home`           → [HomeScreen](最近文件列表 + 打开文件入口)
 *  - `viewer/{uri}`   → [ScoreViewerScreen](`uri` 为 URL 编码的文件 URI 字符串)
 *  - `settings`       → [SettingsScreen](主题切换 + 关于入口)
 *  - `about`          → [AboutScreen](应用信息 + 开源协议)
 *
 * 路由参数 `uri` 使用 [androidx.navigation.NavType.StringType] 传递,因原始 URI
 * 中可能包含 `/`、`:`、`?`、`#` 等需转义的字符,故在跳转前用 [Uri.encode] 编码,
 * 在目标页用 [Uri.parse] 解码。
 *
 * 主题模式由 [SettingsScreen.appThemeMode] 与 [SettingsScreen.appDynamicColor] 全局状态控制,
 * 此处读取并传递给 [MuseScoreTheme]。
 *
 * 使用方式(MainActivity.kt 中):
 * ```
 * setContent {
 *     MuseScoreApp()
 * }
 * ```
 *
 * @see HomeScreen
 * @see ScoreViewerScreen
 * @see SettingsScreen
 * @see AboutScreen
 * @see org.musescore.android.ui.theme.MuseScoreTheme
 */
package org.musescore.android.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.musescore.android.ui.home.HomeScreen
import org.musescore.android.ui.score.ScoreViewerScreen
import org.musescore.android.ui.settings.AboutScreen
import org.musescore.android.ui.settings.SettingsScreen
import org.musescore.android.ui.settings.ThemeMode
import org.musescore.android.ui.settings.appDynamicColor
import org.musescore.android.ui.settings.appThemeMode
import org.musescore.android.ui.theme.MuseScoreTheme

/**
 * 应用根 Composable,持有 NavHost 与导航状态。
 *
 * @param initialScoreUri 冷启动时由 [org.musescore.android.MainActivity] 传入的
 *   `Intent.data`。若非 null,App 启动后会立即导航到 `viewer/{uri}`,
 *   而非默认的 `home` 路由。此参数仅冷启动场景下使用一次;热启动通过
 *   `onNewIntent` 传入的新 URI 当前未处理(后续可扩展为观察 Flow)。
 */
@Composable
fun MuseScoreApp(
    initialScoreUri: Uri? = null,
) {
    val navController = rememberNavController()

    // 主题状态(从 SettingsScreen 共享的全局 mutableStateOf 读取)
    val themeMode by remember { appThemeMode }
    val dynamicColor by remember { appDynamicColor }

    // 解析主题模式
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // 冷启动收到 VIEW Intent 时,直接导航到谱面浏览页
    LaunchedEffect(initialScoreUri) {
        if (initialScoreUri != null) {
            val encoded = Uri.encode(initialScoreUri.toString())
            navController.navigate("viewer/$encoded") {
                popUpTo("home") { inclusive = false }
            }
        }
    }

    MuseScoreTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
    ) {
        NavHost(
            navController = navController,
            startDestination = "home",
        ) {
            // 首页:最近文件列表
            composable("home") {
                HomeScreen(
                    onFileClick = { file ->
                        // 将文件 URI 编码后作为路径参数传入 viewer/{uri}
                        val encoded = Uri.encode(file.uri)
                        navController.navigate("viewer/$encoded")
                    },
                    onSettingsClick = {
                        navController.navigate("settings")
                    },
                )
            }

            // 谱面浏览页:viewer/{uri},uri 为 URL 编码的字符串
            composable(
                route = "viewer/{uri}",
                arguments = listOf(
                    navArgument("uri") { type = NavType.StringType },
                ),
            ) { backStackEntry ->
                val uriString = backStackEntry.arguments?.getString("uri").orEmpty()
                val scoreUri = Uri.parse(uriString)
                ScoreViewerScreen(
                    scoreUri = scoreUri,
                    onClose = { navController.popBackStack() },
                )
            }

            // 设置页
            composable("settings") {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onAboutClick = { navController.navigate("about") },
                )
            }

            // 关于页
            composable("about") {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
