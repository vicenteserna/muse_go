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
 * ScoreViewModel.kt - PPI 适配维度二:谱面视图模型
 *
 * 作为 [ScoreCanvas] 与业务层(手势库、Activity、Service)之间的中间层,集中持有:
 *  - [viewport]:当前 [ScoreViewport] 实例,手势库通过 [onScale] / [onPan] 间接驱动;
 *  - [scoreHandle]:当前已打开的谱面句柄([EngravingBridge.openScore] 返回),
 *    通过 [StateFlow] 暴露,UI 层可订阅以驱动 [ScoreCanvas] 重渲染。
 *
 * 注意:[EngravingBridge] 为占位 import,由 Task 4 创建;在此之前代码不参与编译。
 *
 * @see ScoreViewport
 * @see ScoreCanvas
 * @see org.musescore.android.EngravingBridge
 */
package org.musescore.android.ui.score

import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.musescore.android.EngravingBridge

/**
 * 谱面视图模型。
 *
 * 持有一个 [ScoreViewport] 与当前 score 句柄,提供打开 / 关闭 / 缩放 / 平移的统一入口。
 * UI 层(Compose)通过 `viewModel<ScoreViewModel>()` 获取实例,并将 [viewport] 传给
 * [ScoreCanvas]。
 */
class ScoreViewModel : ViewModel() {

    /** 当前视口状态。手势库与 UI 共享此实例,修改后由 [ScoreCanvas] 的 LaunchedEffect 感知。 */
    val viewport = ScoreViewport()

    /** 当前已打开的谱面句柄(0 表示未加载)。 */
    private val _scoreHandle = MutableStateFlow<Long>(0L)

    /** 对外暴露的只读 [StateFlow],供 Compose 订阅以驱动 [ScoreCanvas] 重渲染。 */
    val scoreHandle: StateFlow<Long> = _scoreHandle.asStateFlow()

    /** 当前已打开的 [EngravingBridge.ScoreHandle](用于走 high-level API 在 stub 模式下也生效)。 */
    private var currentHandle: EngravingBridge.ScoreHandle? = null

    /** 当前谱面标题(stub 模式下由 EngravingBridge 生成)。 */
    private val _scoreTitle = MutableStateFlow<String>("")
    val scoreTitle: StateFlow<String> = _scoreTitle.asStateFlow()

    /** 当前谱面小节数(stub 模式下由 EngravingBridge 生成)。 */
    private val _measureCount = MutableStateFlow<Int>(0)
    val measureCount: StateFlow<Int> = _measureCount.asStateFlow()

    /** 当前谱面包含的分谱(乐器声部)列表(stub 模式下由 EngravingBridge 生成)。 */
    private val _partList = MutableStateFlow<List<EngravingBridge.PartInfo>>(emptyList())
    val partList: StateFlow<List<EngravingBridge.PartInfo>> = _partList.asStateFlow()

    /**
     * 打开指定 URI 的谱面文件(.mscz / .mscx / .musicxml 等)。
     *
     * 调用 [EngravingBridge.openScore] 通过 C++ 端 `MscReader` 解析文件,
     * 并将返回的句柄写入 [_scoreHandle]。失败时(返回 0)UI 层会显示空 Canvas。
     *
     * Stub 模式下返回虚拟句柄 + 随机小节数,UI 完整可演示。
     *
     * @param uri 文件 URI,通常来自 SAF 或 Intent
     */
    fun openScore(uri: Uri) {
        val handle = EngravingBridge.openScore(uri)
        if (handle != null) {
            currentHandle = handle
            _scoreHandle.value = handle.value
            // 走 high-level API,使 stub 模式也生效
            _scoreTitle.value = EngravingBridge.getScoreTitle(handle) ?: ""
            _measureCount.value = EngravingBridge.getMeasureCount(handle)
            _partList.value = EngravingBridge.getPartList(handle)
        } else {
            currentHandle = null
            _scoreHandle.value = 0L
            _scoreTitle.value = ""
            _measureCount.value = 0
            _partList.value = emptyList()
        }
    }

    /**
     * 关闭当前谱面并释放 C++ 端资源。
     *
     * 仅在 [scoreHandle] 非零时调用 [EngravingBridge.closeScore],避免误传 0 句柄
     * 给 native 层(可能引发空指针解引用)。关闭后句柄清零。
     */
    fun closeScore() {
        val handle = _scoreHandle.value
        if (handle != 0L) {
            EngravingBridge.closeScore(EngravingBridge.ScoreHandle(handle))
            _scoreHandle.value = 0L
        }
    }

    /**
     * 缩放手势回调,转发到 [ScoreViewport.scale]。
     *
     * @param factor 缩放因子(>1 放大,<1 缩小)
     * @param focalX 焦点 X 屏幕坐标(像素)
     * @param focalY 焦点 Y 屏幕坐标(像素)
     */
    fun onScale(factor: Float, focalX: Float, focalY: Float) {
        viewport.scale(factor, focalX, focalY)
    }

    /**
     * 缩放(以视口中心为焦点)。
     *
     * 重载:工具栏按钮触发的缩放无明确焦点,以视口中心为默认焦点。
     * 当 factor == 1.0 时重置缩放与平移到默认值。
     *
     * @param factor 缩放因子(0.8 缩小 20%,1.25 放大 25%,1.0 重置)
     */
    fun onScale(factor: Float) {
        if (factor == 1.0f) {
            viewport.reset()
        } else {
            // 焦点取屏幕中心(实际坐标由 ScoreCanvas 的 BoxWithConstraints 决定,
            // 这里用 0,0 保守:ScoreViewport.scale 内部会做平移补偿)
            viewport.scale(factor, 0f, 0f)
        }
    }

    /**
     * 平移手势回调,转发到 [ScoreViewport.pan]。
     *
     * @param dx X 轴位移(像素)
     * @param dy Y 轴位移(像素)
     */
    fun onPan(dx: Float, dy: Float) {
        viewport.pan(dx, dy)
    }
}
