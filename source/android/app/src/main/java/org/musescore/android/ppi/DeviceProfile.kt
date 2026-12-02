// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore
 * Music Composition & Notation
 *
 * Copyright (C) MuseScore BVBA and others
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3 as
 * published by the Free Software Foundation.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

/**
 * 设备配置档案(PPI 适配维度四:运行时动态探测)
 *
 * 不可变的设备屏幕与显示特征快照,由 [DeviceClassifier.detect] 一次性采集,
 * 贯穿整个应用生命周期。所有依赖 PPI / dp / sp / 刷新率的决策都应基于此 data class,
 * 而不是直接读取 Resources,以确保旋转、折叠等配置变更后能整体替换。
 *
 * @see DeviceClassifier
 */
package org.musescore.android.ppi

import android.content.res.Configuration
import kotlin.math.roundToInt

/**
 * 设备配置档案。
 *
 * @param widthDp               屏幕宽度(dp),来自 Configuration.screenWidthDp
 * @param heightDp              屏幕高度(dp),来自 Configuration.screenHeightDp
 * @param densityDpi            屏幕密度 DPI(如 160 / 240 / 320 / 480)
 * @param density               密度比例(densityDpi / 160),如 1.0 / 2.0 / 3.0
 * @param xdpi                  X 轴物理像素密度(精确 DPI),来自 DisplayMetrics.xdpi
 * @param ydpi                  Y 轴物理像素密度(精确 DPI),来自 DisplayMetrics.ydpi
 * @param scaledDensity         字号缩放比例(scaledDensity = density * fontScale)
 * @param smallestScreenWidthDp 最小屏幕宽度(dp),用于平板判定(sw600dp)
 * @param isFoldable            是否为折叠屏(占位,当前始终为 false)
 * @param orientation           屏幕方向,见 [Configuration.ORIENTATION_PORTRAIT] /
 *                              [Configuration.ORIENTATION_LANDSCAPE]
 * @param refreshRate           屏幕刷新率(Hz),如 60.0 / 90.0 / 120.0
 */
data class DeviceProfile(
    val widthDp: Int,
    val heightDp: Int,
    val densityDpi: Int,
    val density: Float,
    val xdpi: Float,
    val ydpi: Float,
    val scaledDensity: Float,
    val smallestScreenWidthDp: Int,
    val isFoldable: Boolean = false,
    val orientation: Int = Configuration.ORIENTATION_PORTRAIT,
    val refreshRate: Float = 60f,
) {
    /** 是否为平板(sw ≥ 600dp)。 */
    val isTablet: Boolean
        get() = smallestScreenWidthDp >= 600

    /**
     * 推荐的谱面字号(sp)。
     *
     * - 平板(sw ≥ 600dp):14f
     * - 手机且 widthDp < 360:10f(小屏低端机)
     * - 其他手机:12f
     *
     * 最终乘以 [scaledDensity],以兼容系统字号设置。
     */
    val recommendedScoreSp: Float
        get() {
            val base = when {
                isTablet -> 14f
                widthDp < 360 -> 10f
                else -> 12f
            }
            return base * scaledDensity
        }

    /** 工具栏按钮尺寸(dp):平板 56,手机 48。 */
    val toolbarButtonSize: Int
        get() = if (isTablet) 56 else 48

    /**
     * 是否启用 LOD(细节层次)分级渲染。
     *
     * 高刷新率(≥ 90Hz)或宽屏(≥ 720dp)时启用,以在缩放过程中降低渲染负担。
     */
    val enableLod: Boolean
        get() = refreshRate >= 90f || widthDp >= 720

    /** 屏幕宽度像素 = (widthDp * density) 四舍五入。 */
    val widthPx: Int
        get() = (widthDp * density).roundToInt()

    /** 屏幕高度像素 = (heightDp * density) 四舍五入。 */
    val heightPx: Int
        get() = (heightDp * density).roundToInt()
}
