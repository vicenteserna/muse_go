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
 * LodStrategy.kt - PPI 适配维度二:谱面细节层次(LOD)策略
 *
 * 根据当前视口缩放系数 [ScoreViewport.scale] 将谱面渲染分档为 4 个 LOD 等级,
 * 在缩放过程中动态调整渲染细节,平衡视觉精度与渲染开销:
 *
 * | LOD 等级   | scale 区间      | 渲染内容                          |
 * |-----------|-----------------|----------------------------------|
 * | FULL      | scale ≥ 1.0     | 全部细节(装饰音、连音线、力度等)  |
 * | STANDARD  | 0.5 ≤ s < 1.0   | 省略装饰音,保留主要记号           |
 * | MINIMAL   | 0.25 ≤ s < 0.5  | 仅音符头 + 节奏(无连音线/力度)   |
 * | OVERVIEW  | scale < 0.25    | 仅小节线 + 段落(鸟瞰模式)        |
 *
 * 与 spec 维度二 Scenario 一致:scale < 0.5 时切换到 "Minimal" 档位。
 *
 * @see ScoreViewport
 * @see ScoreCanvas
 */
package org.musescore.android.ui.score

/**
 * LOD 等级枚举。
 *
 * 等级按细节丰富度从高到低排列,值序与 [LodStrategy.levelFor] 的判定逻辑无关,
 * 仅作为可读标识使用。
 */
enum class LodLevel {
    /** 全部细节 —— scale ≥ 1.0,完整渲染所有记号。 */
    FULL,

    /** 标准细节 —— 0.5 ≤ scale < 1.0,省略装饰音等次要元素。 */
    STANDARD,

    /** 最小细节 —— 0.25 ≤ scale < 0.5,仅保留音符头与节奏。 */
    MINIMAL,

    /** 鸟瞰 —— scale < 0.25,仅小节线与段落,用于全局导航。 */
    OVERVIEW,
}

/**
 * LOD 分档策略(无状态单例)。
 *
 * 所有方法均为纯函数,可安全跨线程调用。建议在渲染前根据当前
 * [ScoreViewport.scale] 调用 [levelFor] 获取档位,再据此决定渲染分支。
 */
object LodStrategy {

    /**
     * 根据缩放系数返回对应的 LOD 档位。
     *
     * 分档边界(与 spec 维度二 Scenario 一致):
     *  - scale ≥ 1.0  → [LodLevel.FULL]
     *  - 0.5 ≤ s < 1.0 → [LodLevel.STANDARD]
     *  - 0.25 ≤ s < 0.5 → [LodLevel.MINIMAL]
     *  - scale < 0.25 → [LodLevel.OVERVIEW]
     *
     * @param scale 当前视口缩放系数(无需预先 clamp,函数内部按区间判定)
     * @return 对应的 [LodLevel]
     */
    fun levelFor(scale: Float): LodLevel = when {
        scale >= 1.0f -> LodLevel.FULL
        scale >= 0.5f -> LodLevel.STANDARD
        scale >= 0.25f -> LodLevel.MINIMAL
        else -> LodLevel.OVERVIEW
    }

    /**
     * 是否绘制"细节"层(装饰音、连音线、力度记号等)。
     *
     * 仅在 [LodLevel.FULL] 档位返回 true,其余档位省略以降低渲染负担。
     *
     * @param level 当前 LOD 档位
     * @return true 表示应绘制细节
     */
    fun shouldShowDetails(level: LodLevel): Boolean = level == LodLevel.FULL

    /**
     * 是否绘制"装饰"层(表情记号、 articulation、 ornaments 等)。
     *
     * 在 [LodLevel.FULL] 与 [LodLevel.STANDARD] 档位返回 true;
     * [LodLevel.MINIMAL] 及以下省略。
     *
     * @param level 当前 LOD 档位
     * @return true 表示应绘制装饰
     */
    fun shouldShowDecorations(level: LodLevel): Boolean =
        level == LodLevel.FULL || level == LodLevel.STANDARD
}
