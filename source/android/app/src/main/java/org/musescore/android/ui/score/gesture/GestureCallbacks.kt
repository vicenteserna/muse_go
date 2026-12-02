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
 * GestureCallbacks.kt - Phase 3: 谱面手势回调接口与配置
 *
 * 定义解耦的手势回调接口与可配置参数,使 [ScoreGestureDetector] 不直接依赖
 * 具体的 BottomSheet / Zoom 实现细节,便于:
 *  - 在测试中替换 Mock 实现,验证手势分发逻辑;
 *  - 后续扩展(例如替换为基于 View 体系的手势处理)而不破坏调用方 API。
 *
 * 所有回调均使用 `fun interface`(Kotlin 1.9.24 + Compose 1.5.14),支持
 * SAM 转换,调用方可直接传 lambda:`OnScoreLongPressListener { offset -> ... }`。
 *
 * @see ScoreGestureDetector
 */
package org.musescore.android.ui.score.gesture

import androidx.compose.ui.geometry.Offset

/**
 * 单击回调。
 *
 * 当前 [ScoreGestureDetector.scoreGestures] 未直接触发单击(谱面以长按 / 双击为主),
 * 本接口保留供未来扩展使用(例如点击音符选择)。
 */
fun interface OnScoreTapListener {
    /**
     * @param position 触点屏幕坐标(像素,相对 Compose 根)
     */
    fun onTap(position: Offset)
}

/**
 * 长按回调 —— 触发上下文菜单 / BottomSheet。
 *
 * 与 spec "触控手势库" Scenario "长按触发上下文菜单" 一致:用户在谱面元素上
 * 长按 ≥ 500ms 时,先触发 HapticFeedback.LongPress,再回调本接口。
 */
fun interface OnScoreLongPressListener {
    /**
     * @param position 触点屏幕坐标(像素,相对 Compose 根)
     */
    fun onLongPress(position: Offset)
}

/**
 * 双击回调 —— 调用方据此执行 zoom × 2.0。
 *
 * 与 spec "触控手势库" SubTask 9.5 一致:双击应放大到 [ScoreGestureConfig.doubleTapZoomFactor]。
 * 实际缩放操作不在此接口内执行,由调用方通过 [org.musescore.android.ui.score.ScoreViewport.scale]
 * 完成,保持接口纯回调语义。
 */
fun interface OnScoreDoubleTapListener {
    /**
     * @param position 触点屏幕坐标(像素,相对 Compose 根)
     */
    fun onDoubleTap(position: Offset)
}

/**
 * 缩放回调 —— Pinch 触发。
 *
 * 参数为本次手势的增量缩放因子(>1 放大,<1 缩小)与焦点屏幕坐标。
 * 调用方据此调用 [org.musescore.android.ui.score.ScoreViewport.scale]。
 */
fun interface OnScoreScaleListener {
    /**
     * @param factor     本次缩放因子(增量,非累计)
     * @param focalPoint 缩放焦点屏幕坐标(像素)
     */
    fun onScale(factor: Float, focalPoint: Offset)
}

/**
 * 平移回调 —— 双指 / 单指拖拽触发。
 *
 * 参数为本次手势的增量位移(像素)。
 */
fun interface OnScorePanListener {
    /**
     * @param dx X 轴位移(像素,正值向右)
     * @param dy Y 轴位移(像素,正值向下)
     */
    fun onPan(dx: Float, dy: Float)
}

/**
 * 手势检测器可配置参数。
 *
 * 集中管理阈值与开关,便于:
 *  - 在不同设备档位(手机 / 平板)下使用不同阈值;
 *  - 在测试中关闭触觉反馈以避免依赖物理设备。
 *
 * @property longPressDurationMs   长按触发阈值(默认 500ms,与 combinedClickable 默认一致;
 *                                 实际由 `ViewConfiguration.getLongPressTimeout()` 提供)
 * @property doubleTapZoomFactor   双击放大因子(默认 2.0×,调用方在 [OnScoreDoubleTapListener]
 *                                 回调中据此调用 [org.musescore.android.ui.score.ScoreViewport.scale])
 * @property enableHapticFeedback  是否在长按时触发 HapticFeedback(默认 true)
 */
data class ScoreGestureConfig(
    val longPressDurationMs: Long = 500,
    val doubleTapZoomFactor: Float = 2.0f,
    val enableHapticFeedback: Boolean = true,
)
