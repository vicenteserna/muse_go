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
 * Dimensions.kt - PPI 适配维度一:全局尺寸常量集中定义
 *
 * 将 Compose 布局中所有 dp 数值集中到 [Dimensions] object,避免魔法数字散落各处,便于:
 *  - 统一审计触控目标是否满足 Material 推荐最小 48dp
 *  - 后续按平板/手机分档(sw600dp / sw720dp)切换不同常量集
 *  - 与设计师沟通时有一份单一事实来源
 *
 * 物理尺寸换算公式(mm):
 *   mm = dp × 25.4 / 160
 * 即 1 dp = 0.15875 mm。48dp 触控目标 ≈ 7.62 mm,符合 Material 与 WCAG 推荐。
 *
 * @see Density
 *
 * 经 Phase 7 修订:DEFAULT_PADDING 由 16 调整为 8,与 spec 维度一 Scenario 一致
 */
package org.musescore.android.ui.theme

/**
 * 全局布局尺寸常量(单位:dp)。
 *
 * 所有数值以 160 dpi(mdpi)基准定义,运行时通过 [Float.dpToPx] / [Int.dpToPx]
 * 换算为物理像素,保证不同 PPI 设备上物理尺寸恒定(参见 spec 维度一 Scenario)。
 */
object Dimensions {

    /** 工具栏按钮尺寸 —— Material 推荐的最小可触控目标 48dp(≈ 7.62 mm) */
    const val TOOLBAR_BUTTON_SIZE = 48

    /** 最小触控目标尺寸 —— 任何可点击元素不小于 48dp */
    const val MIN_TAP_TARGET = 48

    /** 工具栏内边距 */
    const val TOOLBAR_PADDING = 8

    /** 默认内边距 —— 卡片、对话框、列表项左右间距 */
    const val DEFAULT_PADDING = 8

    /** 默认外边距 —— 元素之间的标准间距 */
    const val DEFAULT_MARGIN = 16

    /** BottomSheet 折叠时的露出高度(peek) */
    const val BOTTOM_SHEET_PEEK_HEIGHT = 120

    /** BottomSheet 展开后最大高度占屏幕高度的比例(0.0 - 1.0) */
    const val BOTTOM_SHEET_MAX_HEIGHT_RATIO = 0.6f

    /** 调色板单格尺寸 —— 略大于工具栏按钮,便于识别图标 */
    const val PALETTE_ITEM_SIZE = 56

    /** 谱面视图四周最小留白 */
    const val SCORE_VIEW_MIN_PADDING = 16

    /** 状态栏预留高度(运行时通常用 WindowInsets 替代,此值为兜底) */
    const val STATUS_BAR_HEIGHT = 24

    /** 系统手势排除区高度 —— 屏幕边缘规避系统返回手势的高度 */
    const val GESTURE_EXCLUSION_HEIGHT = 24

    /** 标准 Material 图标尺寸 */
    const val ICON_SIZE = 24

    /** 大号图标尺寸(用于调色板、空状态插图等) */
    const val ICON_SIZE_LARGE = 32
}
