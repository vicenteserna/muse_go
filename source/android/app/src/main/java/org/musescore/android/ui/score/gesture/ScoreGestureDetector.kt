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
 * ScoreGestureDetector.kt - Phase 3: 谱面触控手势检测器
 *
 * 封装 MuseScore Android 谱面专属手势,组合 [detectTransformGestures] 与
 * [combinedClickable] 两套 Compose Foundation 手势原语,提供:
 *  - 双指 Pinch 缩放(与 [ScoreViewport.scale] 联动,以焦点为缩放中心);
 *  - 双指 / 单指 Pan(与 [ScoreViewport.pan] 联动);
 *  - 长按(≥ 500ms)触发 [HapticFeedbackType.LongPress] + [scoreGestures] 的 `onLongPress`
 *    回调,调用方据此弹出 BottomSheet 上下文菜单;
 *  - 长按后进入"拖拽模式",通过 `isDragging` 状态暴露给上层(用于命中检测高亮等);
 *  - 双击触发 `onDoubleTap` 回调,调用方在此执行 zoom × 2.0;
 *  - Android 10+ 系统手势排除:在屏幕上下边缘留出 24dp 高度的"手势保护区",
 *    防止用户在画布边缘拖拽时被系统返回手势吞掉(参见 [systemGestureExclusion])。
 *
 * 设计参考:
 *  - Krita Android 移植的 `onGenericMotionEvent` + `PointerHandler` 模式 —— Activity
 *    层将系统触控板 / 鼠标事件统一转发到自定义 PointerInputScope;本检测器在
 *    Compose 1.5.14 基础上手写三类手势(Pinch / Pan / Tap),避免引入额外依赖
 *    (GestureDetector 等)。
 *  - spec "触控手势库" Requirement:
 *      * Long Press ≥ 500ms 触发 HapticFeedback.LongPress + 弹出 BottomSheet;
 *      * Pinch 与 Pan 互不冲突 —— [detectTransformGestures] 内部已实现该解耦,
 *        双指捏合时 `zoom != 1.0f && pan == Offset.Zero`,双指间距不变平移时反之。
 *
 * @see ScoreViewport
 * @see org.musescore.android.ui.theme.Dimensions
 * @see OnScoreLongPressListener
 * @see OnScoreDoubleTapListener
 */
package org.musescore.android.ui.score.gesture

import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.ScoreViewport
import org.musescore.android.ui.theme.Dimensions

/**
 * 谱面手势修饰符。
 *
 * 组合三种指针行为:
 *  1. 全局指针事件监听([pointerInput])—— 捕获最近一次指针位置(供
 *    [combinedClickable] 的 `onLongClick` / `onDoubleClick` 回调使用)+ 监听
 *    抬起([PointerEventType.Release])以复位 `isDragging` 拖拽模式;
 *  2. [detectTransformGestures] —— 双指 Pinch 缩放与双指 / 单指 Pan,直接写入 [viewport];
 *  3. [combinedClickable] —— 长按(≥ 500ms)触发触觉反馈 + `onLongPress`;双击触发
 *    `onDoubleTap`(调用方应在此回调中以 [ScoreViewport.scale] 实现 zoom × 2.0)。
 *
 * 注意:
 *  - [combinedClickable] 的 `onLongClick` / `onDoubleClick` 不直接接收 offset,
 *    故本检测器在 `pointerInput` 中预先捕获 `lastPointerPosition` 供回调使用;
 *  - `pointerInput(viewport)` 以 viewport 为 key,viewport 实例变化时重新绑定
 *    `detectTransformGestures`,避免手势处理器持有过期引用;
 *  - 长按阈值(500ms)由 [combinedClickable] 默认的
 *    `ViewConfiguration.getLongPressTimeout()` 提供,与 spec "触控手势库" Scenario 一致;
 *  - 多个 `pointerInput` 修饰符同时存在时,Compose 会将同一指针事件
 *    分发给所有处理器,各自按需消费,互不阻塞。
 *
 * @param viewport     谱面视口状态,Pinch / Pan 直接调用其 [ScoreViewport.scale] / [ScoreViewport.pan]
 * @param onLongPress  长按回调(参数为触点屏幕坐标,调用方可据此弹出 BottomSheet)
 * @param onDoubleTap  双击回调(参数为触点屏幕坐标,调用方应据此执行 zoom × 2.0)
 * @return 应用了手势处理的 [Modifier]
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.scoreGestures(
    viewport: ScoreViewport,
    onLongPress: (Offset) -> Unit,
    onDoubleTap: (Offset) -> Unit,
): Modifier {
    val hapticFeedback = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    // 最近一次指针位置 —— combinedClickable 的 lambda 不接收 offset,
    // 需通过 pointerInput 预先捕获
    var lastPointerPosition by remember { mutableStateOf(Offset.Zero) }

    return this
        // 全局指针事件监听:捕获指针位置 + 复位拖拽模式
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    // 捕获最近一次指针位置(供 onLongClick / onDoubleClick 回调使用)
                    event.changes.firstOrNull()?.let { change: PointerInputChange ->
                        lastPointerPosition = change.position
                    }
                    // 抬起(ACTION_UP)复位拖拽模式
                    if (event.type == PointerEventType.Release) {
                        isDragging = false
                    }
                }
            }
        }
        // 双指 Pinch 缩放 + Pan,与 ScoreViewport 联动
        .pointerInput(viewport) {
            detectTransformGestures { centroid, pan, zoom, _ ->
                if (zoom != 1.0f) {
                    viewport.scale(zoom, centroid.x, centroid.y)
                }
                if (pan != Offset.Zero) {
                    viewport.pan(pan.x, pan.y)
                }
            }
        }
        // 长按 / 双击 / 单击
        .combinedClickable(
            onLongClick = {
                // 阈值 500ms 由 combinedClickable 默认 ViewConfiguration.longPressTimeout 提供
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                isDragging = true
                onLongPress(lastPointerPosition)
            },
            onDoubleClick = {
                // 调用方在此回调中以 viewport.scale(doubleTapZoomFactor, ...) 实现 zoom × 2.0
                onDoubleTap(lastPointerPosition)
            },
            onClick = { /* 谱面不响应单击事件,但 combinedClickable 要求提供 */ },
        )
}

/**
 * 系统手势排除修饰符。
 *
 * 在 Android 10+(API 29+)上,通过 [android.view.View.setSystemGestureExclusionRects]
 * 告知系统在指定矩形区域内不要触发系统手势(主要是边缘返回手势),从而避免画布
 * 边缘的拖拽事件被系统吞掉。
 *
 * 排除区在节点的顶部和底部边缘各留出 [Dimensions.GESTURE_EXCLUSION_HEIGHT] dp 高度
 * 的矩形,与 spec "触控手势库" SubTask 9.6 一致。
 *
 * 注意:
 *  - 系统对单一边缘的排除区总高度有上限(≤ 200dp),24dp 远低于上限,安全;
 *  - 在低于 Android 10 的设备上为 no-op;
 *  - 排除区矩形在节点全局布局发生变化时([onGloballyPositioned] 回调)自动更新。
 *
 * @return 应用了系统手势排除的 [Modifier]
 */
@Composable
fun Modifier.systemGestureExclusion(): Modifier {
    val view = LocalView.current
    val density = LocalDensity.current
    val exclusionHeightPx = with(density) {
        Dimensions.GESTURE_EXCLUSION_HEIGHT.dp.toPx()
    }.toInt()

    return this.onGloballyPositioned { coordinates: LayoutCoordinates ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // 获取节点在窗口中的边界(boundsInWindow 为 LayoutCoordinates 成员函数)
            val bounds = coordinates.boundsInWindow()
            val left = bounds.left.toInt()
            val top = bounds.top.toInt()
            val right = bounds.right.toInt()
            val bottom = bounds.bottom.toInt()

            // 顶部边缘排除区
            val topRect = android.graphics.Rect(
                left,
                top,
                right,
                top + exclusionHeightPx,
            )
            // 底部边缘排除区
            val bottomRect = android.graphics.Rect(
                left,
                bottom - exclusionHeightPx,
                right,
                bottom,
            )

            view.setSystemGestureExclusionRects(listOf(topRect, bottomRect))
        }
    }
}
