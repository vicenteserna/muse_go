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
 * MuseScoreTheme.kt - PPI 适配维度一:Compose Material 3 主题
 *
 * 提供 MuseScore Android 端统一的 Compose 主题入口:
 *  - Android 12+(API 31+)启用动态取色(Material You),从壁纸提取主色调
 *  - 低版本回退到品牌色([MuseScoreBlue] / [MuseScoreOrange])构建的静态 ColorScheme
 *  - 自定义 [Typography],以 sp 为单位定义字号,保障字号随用户系统设置缩放
 *
 * 使用方式:
 * ```
 * MuseScoreTheme {
 *     // Composable 内容
 * }
 * ```
 *
 * @see Color
 * @see Dimensions
 */
package org.musescore.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * MuseScore 主题入口。
 *
 * @param darkTheme 是否使用暗色主题,默认跟随系统
 * @param dynamicColor 是否启用 Android 12+ 动态取色(Material You),默认开启
 * @param content 主题包裹的 Composable 内容
 */
@Composable
fun MuseScoreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    // 颜色方案:Android 12+ 优先使用动态取色,否则回退到 MuseScore 品牌色静态方案
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = MuseScoreBlue,
            onPrimary = Color.White,
            primaryContainer = MuseScoreBlueDark,
            secondary = MuseScoreOrange,
            background = MuseScoreDarkBg,
            surface = MuseScoreDarkBg
        )
        else -> lightColorScheme(
            primary = MuseScoreBlue,
            onPrimary = Color.White,
            primaryContainer = MuseScoreBlueDark,
            secondary = MuseScoreOrange,
            background = MuseScoreLightBg,
            surface = MuseScoreLightBg
        )
    }

    // 排版:基于 Material 3 Typography,自定义关键文本样式字号(sp 单位,跟随用户字号设置)
    val typography = Typography(
        bodyLarge = TextStyle(
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 24.sp
        ),
        titleLarge = TextStyle(
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 28.sp
        ),
        labelLarge = TextStyle(
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 20.sp
        )
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        content = content
    )
}
