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
 * ScoreCanvas.kt - PPI 适配维度二:Compose 谱面绘制 Composable
 *
 * 在 Compose 中渲染谱面位图,并通过 [ScoreViewport] 提供的 2D 仿射变换实现矢量缩放语义:
 *  - `BoxWithConstraints` 获取可用尺寸(像素),传给 [EngravingBridge.renderToBitmap];
 *  - `LaunchedEffect` 监听 viewport 状态(scoreHandle / scale / tx / ty / 尺寸),
 *    任一变化即触发 C++ 端按当前 scale 重新光栅化谱面;
 *  - `Canvas` 中通过 `withTransform` 应用 `T(tx, ty) * S(scale)` 变换后绘制位图;
 *  - 根据 [LodStrategy.levelFor] 当前 LOD 档位,决定是否绘制额外细节(占位)。
 *
 * 错误处理:[EngravingBridge.renderToBitmap] 调用包裹在 try-catch 中,失败时
 * 显示空 Canvas(不抛异常,后续 LaunchedEffect 会自动重试)。
 *
 * 注意:[EngravingBridge] 为占位 import,由 Task 4 创建;在此之前代码不参与编译。
 *
 * @see ScoreViewport
 * @see LodStrategy
 * @see org.musescore.android.EngravingBridge
 */
package org.musescore.android.ui.score

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.musescore.android.EngravingBridge
import org.musescore.android.ui.score.gesture.systemGestureExclusion

/**
 * 谱面绘制 Composable。
 *
 * @param scoreHandle 由 [EngravingBridge.openScore] 返回的 64 位句柄;为 0 表示未加载,
 *                    此时显示空 Canvas 或 stub 提示
 * @param modifier    Compose [Modifier]
 * @param viewport    视口状态,默认通过 `remember { ScoreViewport() }` 在组合内创建;
 *                    调用方也可注入共享的 [ScoreViewport](例如来自 [ScoreViewModel])
 */
@Composable
fun ScoreCanvas(
    scoreHandle: Long,
    modifier: Modifier = Modifier,
    viewport: ScoreViewport = remember { ScoreViewport() },
) {
    BoxWithConstraints(modifier = modifier.systemGestureExclusion()) {
        // constraints.maxWidth / maxHeight 为像素,直接传给 native 渲染层
        val widthPx = constraints.maxWidth
        val heightPx = constraints.maxHeight

        // 当前已渲染到位图(可能为 null:首次进入、scoreHandle 为 0、渲染失败、stub 模式等)
        var bitmapState by remember(scoreHandle) {
            mutableStateOf<ImageBitmap?>(null)
        }

        // 监听 viewport 与尺寸变化,触发 C++ 端重渲染
        LaunchedEffect(
            viewport.scale,
            viewport.tx,
            viewport.ty,
            scoreHandle,
            widthPx,
            heightPx,
        ) {
            // Stub 模式或无有效句柄/尺寸时,清空位图(走 stub 渲染分支)
            if (EngravingBridge.stubMode || scoreHandle == 0L || widthPx <= 0 || heightPx <= 0) {
                bitmapState = null
                return@LaunchedEffect
            }
            try {
                // 通过 EngravingBridge 调用 C++ 渲染:按当前 scale 重新光栅化谱面到位图
                val bitmap = EngravingBridge.renderToBitmap(
                    scoreHandle,
                    widthPx,
                    heightPx,
                    viewport.scale,
                )
                bitmapState = bitmap?.asImageBitmap()
            } catch (t: Throwable) {
                // EngravingBridge 调用失败:native 库未加载 / 渲染异常 / OOM 等。
                // 显示空 Canvas,后续 LaunchedEffect 会在状态再次变化时自动重试。
                bitmapState = null
            }
        }

        // 渲染位图(若存在)
        val image = bitmapState
        if (image != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lodLevel = LodStrategy.levelFor(viewport.scale)

                // 应用 viewport 矩阵变换:T(tx, ty) * S(scale),与 ScoreViewport.toMatrix 等价。
                // pivot = Offset.Zero 确保以世界原点为缩放中心(与 android.graphics.Matrix.setScale 一致)。
                withTransform({
                    translate(left = viewport.tx, top = viewport.ty)
                    scale(viewport.scale, viewport.scale, pivot = Offset.Zero)
                }) {
                    drawImage(image)
                }

                // 根据 LOD 决定是否绘制额外细节(占位)。
                if (LodStrategy.shouldShowDetails(lodLevel)) {
                    // TODO: 完整 native 接入后绘制装饰音、连音线、力度记号等
                }
            }
        } else if (EngravingBridge.stubMode && scoreHandle != 0L) {
            // Stub 模式下绘制示例五线谱图案(让 UI 不空白,演示视觉效果)
            StubScoreCanvas(
                viewport = viewport,
                widthPx = widthPx,
                heightPx = heightPx,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // 未加载谱面(scoreHandle=0):显示空状态提示
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(16.dp),
                    )
                    Text(
                        text = "等待加载谱面",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Engraving 桥接处于 Stub 模式\n" +
                            "需要完整 MuseScore C++ 模块才能加载 .mscz/.mscx 文件",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                    if (!EngravingBridge.isLoaded) {
                        Text(
                            text = "libmusescore_jni.so 未加载",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Stub 模式下的示例五线谱绘制。
 *
 * 在 EngravingBridge.stubMode = true 时,scoreHandle 非零(虚拟句柄)但
 * renderToBitmap 返回 null。此时绘制示例五线谱图案,让 UI 视觉上不空白。
 *
 * 绘制内容:
 *  - 5 条等距横线(五线谱)
 *  - 高音谱号位置标注
 *  - 4/4 拍号
 *  - 8 个示例音符位置(用圆点表示)
 *  - 小节线
 *
 * 应用 viewport 的 scale/tx/ty 变换,与真实渲染一致。
 */
@Composable
private fun StubScoreCanvas(
    viewport: ScoreViewport,
    widthPx: Int,
    heightPx: Int,
    modifier: Modifier = Modifier,
) {
    val staffColor = MaterialTheme.colorScheme.onSurface
    val noteColor = MaterialTheme.colorScheme.primary
    val barlineColor = MaterialTheme.colorScheme.onSurfaceVariant

    Canvas(modifier = modifier) {
        withTransform({
            translate(left = viewport.tx, top = viewport.ty)
            scale(viewport.scale, viewport.scale, pivot = Offset.Zero)
        }) {
            drawStubStaff(staffColor, noteColor, barlineColor, widthPx, heightPx)
        }
    }
}

/**
 * 实际绘制示例五线谱图案。
 */
private fun DrawScope.drawStubStaff(
    staffColor: Color,
    noteColor: Color,
    barlineColor: Color,
    widthPx: Int,
    heightPx: Int,
) {
    val staffLineSpacing = 12f
    val staffHeight = staffLineSpacing * 4
    val staffY = (heightPx / 2 - staffHeight / 2).toFloat()
    val staffStartX = 60f
    val staffEndX = (widthPx - 40).toFloat()
    val staffWidth = staffEndX - staffStartX

    // 1. 5 条横线
    for (i in 0..4) {
        val y = staffY + i * staffLineSpacing
        drawLine(
            color = staffColor,
            start = Offset(staffStartX, y),
            end = Offset(staffEndX, y),
            strokeWidth = 1.5f,
            cap = StrokeCap.Round,
        )
    }

    // 2. 左侧垂直线(谱表起始)
    drawLine(
        color = staffColor,
        start = Offset(staffStartX, staffY),
        end = Offset(staffStartX, staffY + staffHeight),
        strokeWidth = 2f,
    )

    // 3. 高音谱号位置标注(简化:画一个 G 字形占位)
    val clefX = staffStartX + 16f
    val clefCenterY = staffY + staffHeight / 2
    drawCircle(
        color = noteColor,
        radius = 6f,
        center = Offset(clefX, clefCenterY + staffLineSpacing),
    )
    drawLine(
        color = noteColor,
        start = Offset(clefX + 6f, clefCenterY + staffLineSpacing),
        end = Offset(clefX + 6f, clefCenterY - staffHeight),
        strokeWidth = 2f,
    )

    // 4. 4/4 拍号位置(简化:画两个数字)
    val timeSigX = staffStartX + 40f
    drawCircle(
        color = staffColor,
        radius = 4f,
        center = Offset(timeSigX, staffY + staffLineSpacing * 1.5f),
    )
    drawCircle(
        color = staffColor,
        radius = 4f,
        center = Offset(timeSigX, staffY + staffLineSpacing * 2.5f),
    )

    // 5. 8 个示例音符(全音符用空心圆,四分音符用实心圆)
    val noteCount = 8
    val noteSpacing = staffWidth / (noteCount + 1)
    val noteYs = listOf(
        staffY + staffLineSpacing * 0,    // 第 5 线(F5)
        staffY + staffLineSpacing * 1,    // 第 4 间(E5)
        staffY + staffLineSpacing * 2,    // 第 3 线(D5)
        staffY + staffLineSpacing * 3,    // 第 2 间(C5)
        staffY + staffLineSpacing * 2,    // 第 3 线(D5)
        staffY + staffLineSpacing * 1,    // 第 4 间(E5)
        staffY + staffLineSpacing * 2,    // 第 3 线(D5)
        staffY + staffLineSpacing * 3,    // 第 2 间(C5)
    )
    for (i in 0 until noteCount) {
        val x = staffStartX + noteSpacing * (i + 1)
        val y = noteYs[i]
        // 偶数位用全音符(空心圆),奇数位用四分音符(实心圆)
        if (i % 2 == 0) {
            drawCircle(
                color = noteColor,
                radius = 5f,
                center = Offset(x, y),
                style = Stroke(width = 1.5f),
            )
        } else {
            drawCircle(
                color = noteColor,
                radius = 5f,
                center = Offset(x, y),
            )
            // 符干
            drawLine(
                color = noteColor,
                start = Offset(x + 5f, y),
                end = Offset(x + 5f, y - staffHeight),
                strokeWidth = 1.5f,
            )
        }
    }

    // 6. 小节线(每 4 个音符一条)
    for (i in 1 until noteCount / 4 + 1) {
        val x = staffStartX + noteSpacing * (i * 4) + noteSpacing / 2
        drawLine(
            color = barlineColor,
            start = Offset(x, staffY),
            end = Offset(x, staffY + staffHeight),
            strokeWidth = 1f,
        )
    }

    // 7. 最后的复纵线
    drawLine(
        color = staffColor,
        start = Offset(staffEndX - 4f, staffY),
        end = Offset(staffEndX - 4f, staffY + staffHeight),
        strokeWidth = 1f,
    )
    drawLine(
        color = staffColor,
        start = Offset(staffEndX, staffY),
        end = Offset(staffEndX, staffY + staffHeight),
        strokeWidth = 2.5f,
    )
}
