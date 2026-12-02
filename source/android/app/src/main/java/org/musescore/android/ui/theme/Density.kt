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
 * Density.kt - PPI 适配维度一:density-independent 单位换算扩展函数
 *
 * 提供 dp / sp / px 之间的纯函数换算,供 Compose 布局与非 Compose 代码(如自定义 View、
 * Canvas 绘制、JNI 渲染参数)复用。所有函数显式接收 [density] / [scaledDensity],
 * 避免隐式依赖 [android.content.res.Resources],便于单测与离屏渲染场景使用。
 *
 * 物理尺寸换算公式(参考 Android 文档):
 *   px = dp × density           (density = densityDpi / 160)
 *   px = sp × scaledDensity     (scaledDensity 受用户字号设置影响)
 *   mm = dp × 25.4 / 160        (160 dp = 1 英寸 = 25.4 mm)
 *
 * @see Dimensions
 */
package org.musescore.android.ui.theme

import kotlin.math.roundToInt

/**
 * 将 dp(Float) 转换为像素。
 *
 * @param density DisplayMetrics.density(densityDpi / 160)
 * @return 对应的物理像素值
 */
fun Float.dpToPx(density: Float): Float = this * density

/**
 * 将 dp(Int) 转换为像素,四舍五入到整数。
 *
 * @param density DisplayMetrics.density
 * @return 对应的物理像素值(Int)
 */
fun Int.dpToPx(density: Float): Int = (this * density).roundToInt()

/**
 * 将 sp(Float) 转换为像素。
 *
 * @param scaledDensity DisplayMetrics.scaledDensity(受用户字号设置影响)
 * @return 对应的物理像素值
 */
fun Float.spToPx(scaledDensity: Float): Float = this * scaledDensity

/**
 * 将 sp(Int) 转换为像素,四舍五入到整数。
 *
 * @param scaledDensity DisplayMetrics.scaledDensity
 * @return 对应的物理像素值(Int)
 */
fun Int.spToPx(scaledDensity: Float): Int = (this * scaledDensity).roundToInt()

/**
 * 将像素(Float) 转换回 dp。
 *
 * @param density DisplayMetrics.density
 * @return 对应的 dp 值
 */
fun Float.pxToDp(density: Float): Float = this / density

/**
 * 将像素(Float) 转换回 sp。
 *
 * @param scaledDensity DisplayMetrics.scaledDensity
 * @return 对应的 sp 值
 */
fun Float.pxToSp(scaledDensity: Float): Float = this / scaledDensity
