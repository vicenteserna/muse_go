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
 * Color.kt - MuseScore 品牌色板
 *
 * 集中定义 MuseScore Android 端品牌色,供 [MuseScoreTheme] 构建 Material 3 ColorScheme
 * 以及自定义品牌元素(启动图标背景、强调按钮、谱面选区高亮等)使用。
 *
 * 颜色取值参考 MuseScore 官方品牌指南,所有颜色为 sRGB 色彩空间。
 *
 * @see MuseScoreTheme
 */
package org.musescore.android.ui.theme

import androidx.compose.ui.graphics.Color

/** 主品牌色 —— MuseScore 蓝(用于主按钮、强调链接、品牌图标) */
val MuseScoreBlue = Color(0xFF4E5FCC)

/** 主品牌色暗色变体 —— 用于暗色主题下的状态栏、标题栏 */
val MuseScoreBlueDark = Color(0xFF2E3F9C)

/** 强调色 —— MuseScore 橙(用于播放控件、CTA、进度条) */
val MuseScoreOrange = Color(0xFFFF8A3D)

/** 暗色主题背景色 —— 深靛蓝,降低谱面长时间阅读的视觉疲劳 */
val MuseScoreDarkBg = Color(0xFF1A1A2E)

/** 亮色主题背景色 —— 近白浅灰,避免纯白反光 */
val MuseScoreLightBg = Color(0xFFF5F5F7)
