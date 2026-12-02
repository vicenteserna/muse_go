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
 * ScoreViewport.kt - PPI 适配维度二:谱面矢量缩放视口状态
 *
 * 持有谱面在屏幕上的 2D 仿射变换参数(scale + translate),并提供以焦点为中心的缩放、
 * 平移与重置等操作。所有变换以矩阵形式输出,供 [ScoreCanvas] 在 Compose `Canvas`
 * 中应用,实现"矢量缩放"语义:无论缩放倍数多大,谱面始终通过 C++ 渲染层按当前 scale
 * 重新光栅化,而不是简单放大已渲染好的位图。
 *
 * 设计要点:
 *  - 内部状态可变(`_scale` / `_tx` / `_ty`),对外仅暴露只读快照属性,避免外部
 *    误改状态后忘记触发重渲染;
 *  - scale 严格 clamp 到 [MIN_SCALE, MAX_SCALE],与 spec 维度二 Scenario 一致:
 *    s ∈ [0.25, 8.0];
 *  - [scale] (以焦点缩放)通过反推焦点对应的世界坐标,在变换后保持焦点屏幕坐标不变,
 *    与双指 Pinch 手势自然对齐;
 *  - [snapshot] 返回不可变数据,便于跨线程传递、记录撤销栈或与 LOD 策略联动。
 *
 * @see LodStrategy
 * @see ScoreCanvas
 */
package org.musescore.android.ui.score

import android.graphics.Matrix

/**
 * 谱面视口状态。
 *
 * 持有当前缩放与平移参数。所有写操作原地修改内部状态;调用方若需要响应式重渲染,
 * 应在 Compose 中通过 `LaunchedEffect(viewport.scale, viewport.tx, viewport.ty)`
 * 监听快照属性(参见 [ScoreCanvas] 实现)。
 */
class ScoreViewport {

    /** 当前缩放系数(可变,内部使用)。 */
    private var _scale: Float = DEFAULT_SCALE

    /** 当前 X 轴平移(像素,内部使用)。 */
    private var _tx: Float = 0f

    /** 当前 Y 轴平移(像素,内部使用)。 */
    private var _ty: Float = 0f

    /** 当前缩放系数(只读快照)。 */
    val scale: Float get() = _scale

    /** 当前 X 轴平移(只读快照,单位:像素)。 */
    val tx: Float get() = _tx

    /** 当前 Y 轴平移(只读快照,单位:像素)。 */
    val ty: Float get() = _ty

    companion object {
        /** 最小缩放 —— 与 spec 维度二 Scenario 一致(0.25×)。 */
        const val MIN_SCALE = 0.25f

        /** 最大缩放 —— 与 spec 维度二 Scenario 一致(8.0×)。 */
        const val MAX_SCALE = 8.0f

        /** 默认缩放(1.0×,即原始大小)。 */
        const val DEFAULT_SCALE = 1.0f
    }

    /**
     * 直接设置缩放系数,自动 clamp 到 [MIN_SCALE, MAX_SCALE]。
     *
     * 注意:本方法不调整 `_tx` / `_ty`,因此缩放中心为世界原点 (0, 0)。
     * 如需以指定焦点缩放(例如双指 Pinch),应使用 [scale] 方法。
     *
     * @param newScale 期望的缩放系数,允许越界,内部会自动 clamp
     */
    fun setScale(newScale: Float) {
        _scale = newScale.coerceIn(MIN_SCALE, MAX_SCALE)
    }

    /**
     * 以指定焦点为中心缩放。
     *
     * 设变换前世界点 w 对应屏幕点 p:`p = old_scale * w + old_t`
     * 缩放后希望焦点 f 对应的世界点不变:`f = new_scale * w_f + new_t`
     * 其中 `w_f = (f - old_t) / old_scale`,因此:
     * `new_t = f - (new_scale / old_scale) * (f - old_t)`
     *
     * 当 [factor] 导致 [newScale] 触发 clamp 边界时,实际缩放比例 [actualFactor]
     * 会自动校正为 `newScale / oldScale`,避免焦点漂移。
     *
     * @param factor 缩放因子(>1 放大,<1 缩小)
     * @param focalX 焦点 X 屏幕坐标(像素)
     * @param focalY 焦点 Y 屏幕坐标(像素)
     */
    fun scale(factor: Float, focalX: Float, focalY: Float) {
        val oldScale = _scale
        val newScale = (oldScale * factor).coerceIn(MIN_SCALE, MAX_SCALE)
        // 实际生效的缩放比例(考虑 clamp 后的边界)
        val actualFactor = if (oldScale == 0f) 1f else newScale / oldScale
        _tx = focalX - actualFactor * (focalX - _tx)
        _ty = focalY - actualFactor * (focalY - _ty)
        _scale = newScale
    }

    /**
     * 平移视口。
     *
     * @param dx X 轴位移(像素,正值向右)
     * @param dy Y 轴位移(像素,正值向下)
     */
    fun pan(dx: Float, dy: Float) {
        _tx += dx
        _ty += dy
    }

    /**
     * 重置视口到默认状态(scale = 1.0×,tx = ty = 0)。
     */
    fun reset() {
        _scale = DEFAULT_SCALE
        _tx = 0f
        _ty = 0f
    }

    /**
     * 输出当前变换为 Android [Matrix]。
     *
     * 组合顺序为 `T(tx, ty) * S(scale)`,即先对世界坐标按 [_scale] 缩放、
     * 再按 (_tx, _ty) 平移,与 [scale] 方法中的推导一致。
     *
     * 调用方可直接将其设置到 `Canvas.concat(matrix)` 或转换为 Compose 矩阵后应用。
     *
     * @return 新建的 [Matrix](每次调用都返回新实例,调用方可安全修改)
     */
    fun toMatrix(): Matrix {
        val matrix = Matrix()
        // 先按 (_scale, _scale) 缩放
        matrix.setScale(_scale, _scale)
        // 再 postTranslate(tx, ty) —— 等价于 T(tx, ty) * S(scale)
        matrix.postTranslate(_tx, _ty)
        return matrix
    }

    /**
     * 返回当前状态的不可变快照。
     *
     * 用于跨线程传递、记录撤销栈、与 LOD 策略联动等场景。
     *
     * @return 当前 (scale, tx, ty) 的不可变副本
     */
    fun snapshot(): ViewportSnapshot = ViewportSnapshot(_scale, _tx, _ty)

    /**
     * 视口状态不可变快照。
     *
     * @param scale 缩放系数
     * @param tx    X 轴平移(像素)
     * @param ty    Y 轴平移(像素)
     */
    data class ViewportSnapshot(
        val scale: Float,
        val tx: Float,
        val ty: Float,
    )
}
