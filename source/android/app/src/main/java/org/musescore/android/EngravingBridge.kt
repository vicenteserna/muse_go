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
 * EngravingBridge —— Kotlin 单例,封装所有到 `libmusescore_jni.so` 的 JNI 调用。
 *
 * 职责:
 * 1. 在 [init] 块中加载 native 库,失败时降级为 stub(仅记录日志,不抛异常,
 *    以保证 App 在缺失 .so 的开发环境下仍可启动 UI);
 * 2. 暴露与 C++ 端 `src/engraving/jni/engraving_jni.cpp` 一一对应的 [external] 方法;
 * 3. 在其之上提供类型安全的高层 API,使用 [ScoreHandle] 包装类代替裸 long,
 *    避免把无关 long 值(如时间戳、文件大小)误传为 Score 句柄;
 * 4. 通过 [lastErrorFlow] 暴露最近一次错误信息,便于 UI 层订阅展示。
 *
 * 调用链:
 * ```
 * Kotlin (本文件)
 *   -> JNI 边界 (engraving_jni.cpp)
 *     -> mu::engraving C++ API (MasterScore / MscReader / MscWriter / Painter)
 * ```
 *
 * 使用示例:
 * ```kotlin
 * if (EngravingBridge.nativeInit(profile)) {
 *     val handle = EngravingBridge.openScore(uri)
 *     if (handle != null) {
 *         val bmp = EngravingBridge.renderToBitmap(handle, w, h, 1f)
 *         EngravingBridge.closeScore(handle)
 *     }
 * }
 * ```
 *
 * @see ScoreHandle
 * @see org.musescore.android.ppi.DeviceProfile
 */
package org.musescore.android

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.musescore.android.ppi.DeviceProfile

object EngravingBridge {

    private const val TAG = "EngravingBridge"

    /**
     * native 库 `libmusescore_jni.so` 是否成功加载。
     *
     * 加载失败时所有 native 调用均会短路:
     * - 返回引用类型的方法返回 null;
     * - 返回 Boolean 的方法返回 false;
     * - 返回 Unit 的方法直接返回;
     * - 返回 Int 的方法返回 0。
     */
    @Volatile
    var isLoaded: Boolean = false
        private set

    /**
     * Stub 模式开关:即便 native 库加载成功,只要 stub 模式开启就会短路到 mock 数据。
     *
     * 用于 skeleton APK 阶段让 UI 完整测试(native 加载但 openScore 返回 0 时,
     * 让 stub 介入返回一个虚拟句柄与合理的小节数,使 ScoreViewer 不显示空白)。
     *
     * 后续接入完整 engraving C++ 后将默认改为 false。
     */
    @Volatile
    var stubMode: Boolean = true

    /** Stub 模式下返回的虚拟句柄(非零,使 UI 认为加载成功)。 */
    private const val STUB_HANDLE: Long = 0x576_0000_0001L

    /**
     * Stub 模式下记录的 URI → 标题 映射,从文件名提取。
     */
    private val stubTitles = mutableMapOf<Long, String>()

    /** Stub 模式下记录的 URI → 小节数 映射。 */
    private val stubMeasures = mutableMapOf<Long, Int>()

    /**
     * Stub 模式下记录的 URI → 分谱列表 映射。
     *
     * 由 [getPartList] 在 stub 模式下读取,让 UI 演示分谱管理功能。
     */
    private val stubParts = mutableMapOf<Long, List<PartInfo>>()

    /**
     * 最近一次错误信息(可空,null 表示无错误)。
     *
     * 内部代码通过 `lastError.value = ...` 更新;外部消费者应只读 [lastErrorFlow]。
     */
    val lastError: MutableStateFlow<String?> = MutableStateFlow(null)

    /** 只读错误流,供 UI / 业务层订阅。 */
    val lastErrorFlow: StateFlow<String?> = lastError.asStateFlow()

    init {
        try {
            System.loadLibrary("musescore_jni")
            isLoaded = true
            Log.i(TAG, "libmusescore_jni.so loaded")
        } catch (e: UnsatisfiedLinkError) {
            // 开发环境下 .so 可能尚未构建完成,或 ABI 不匹配。
            // 不抛异常,保证 UI 层可独立调试。
            isLoaded = false
            Log.e(TAG, "Failed to load libmusescore_jni.so", e)
        }
    }

    /**
     * Score 句柄包装类,避免裸 long 在 Kotlin 层误用
     * (如把其他 long 值当作 Score 句柄传入 native 层)。
     *
     * [value] 为 0 表示无效句柄(由 C++ 端 `openScore` 在加载失败时返回);
     * 业务层一般不直接构造 [ScoreHandle],而是通过 [openScore] 获取。
     */
    data class ScoreHandle(val value: Long)

    /**
     * 分谱(乐器声部)信息。
     *
     * 一份总谱(MasterScore)可包含多个 Part(如钢琴 + 小提琴 + 大提琴),
     * 每个 Part 对应一条五线谱行,且可单独导出/打印为分谱。
     *
     * @param id       Part 在 C++ 端的标识(由 [getPartList] 返回)
     * @param name     乐器显示名(如 "Piano" / "Violin")
     * @param program  MIDI Program Number(0-127,0 = Acoustic Grand Piano)
     * @param staves   该 Part 占用的五线谱行数(钢琴 = 2,单声部乐器 = 1)
     */
    data class PartInfo(
        val id: Int,
        val name: String,
        val program: Int,
        val staves: Int,
    )

    // ==========================================================================
    // external native 方法
    //
    // 与 src/engraving/jni/engraving_jni.cpp 中的 JNIEXPORT 函数一一对应,
    // 包名 `org.musescore.android.EngravingBridge` 自动映射到
    // `Java_org_musescore_android_EngravingBridge_*` 符号。
    // ==========================================================================

    /** 初始化 native 层(Qt offscreen / muse IoC 占位,Phase 1 接入)。 */
    external fun nativeInit(): Boolean

    /** 加载 .mscz / .mscx 文件,返回 64 位句柄(0 表示失败)。 */
    external fun openScore(uri: String): Long

    /** 释放句柄对应的 MasterScore。 */
    external fun closeScore(handle: Long)

    /** 返回谱面标题(来自 metaTag "workTitle",缺失时回退到文件名)。 */
    external fun getScoreTitle(handle: Long): String

    /** 返回小节数。 */
    external fun getMeasureCount(handle: Long): Int

    /**
     * 把谱面第 0 页渲染到 Android Bitmap。
     *
     * @param handle Score 句柄
     * @param width  目标位图像素宽度
     * @param height 目标位图像素高度
     * @param scale  额外缩放因子(1.0 表示不缩放)
     * @return 渲染后的 Bitmap;失败返回 null
     */
    external fun renderToBitmap(handle: Long, width: Int, height: Int, scale: Float): Bitmap?

    /** 更新视口状态(下次 renderToBitmap 时使用)。 */
    external fun setViewport(handle: Long, scale: Float, tx: Float, ty: Float)

    /**
     * 设置设备 profile,供 engraving 内核 spatium 计算使用。
     *
     * @param densityDpi 屏幕密度 DPI(如 160 / 240 / 320 / 480)
     * @param density    密度比例(densityDpi / 160)
     * @param xdpi       X 轴物理像素密度(精确 DPI)
     * @param ydpi       Y 轴物理像素密度(精确 DPI)
     * @param widthPx    屏幕宽度像素
     * @param heightPx   屏幕高度像素
     * @param isTablet   是否为平板(sw ≥ 600dp)
     */
    external fun setDeviceProfile(
        densityDpi: Int,
        density: Float,
        xdpi: Float,
        ydpi: Float,
        widthPx: Int,
        heightPx: Int,
        isTablet: Boolean
    )

    /** 把 MasterScore 写入 .mscz 文件。 */
    external fun saveScore(handle: Long, path: String): Boolean

    // ==========================================================================
    // 高层 API(类型安全包装)
    // ==========================================================================

    /**
     * 初始化 native 层并同步设备 profile。
     *
     * 顺序:
     * 1. 调用 native [nativeInit];
     * 2. 成功后调用 [setDeviceProfile] 把 [DeviceProfile] 推送到 C++ 层。
     *
     * @param profile 当前 [DeviceProfile]
     * @return native 初始化是否成功
     */
    fun nativeInit(profile: DeviceProfile): Boolean {
        if (!checkLoaded()) return false
        return try {
            val ok = nativeInit()
            if (ok) {
                setDeviceProfile(profile)
            } else {
                lastError.value = "nativeInit returned false"
            }
            ok
        } catch (e: Throwable) {
            handleError("nativeInit", e)
            false
        }
    }

    /**
     * 打开 Score 文件。
     *
     * Stub 模式下不真正解析文件,而是返回一个虚拟句柄 [STUB_HANDLE],
     * 并记录从文件名提取的标题、随机生成的小节数(20-80)、以及一组示例分谱,
     * 使 UI 在没有完整 engraving C++ 模块时也能演示完整流程(谱面/分谱列表/导出)。
     *
     * @param uri 文件 URI(支持 `file://` 与 `content://`)
     * @return 加载成功返回 [ScoreHandle];失败时设置 lastError 并返回 null
     */
    fun openScore(uri: Uri): ScoreHandle? {
        // Stub 模式:即便 native 库未加载也返回虚拟句柄
        if (stubMode) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "未命名"
            val title = fileName.substringBeforeLast('.').ifEmpty { fileName }
            val measures = (20..80).random()
            stubTitles[STUB_HANDLE] = title
            stubMeasures[STUB_HANDLE] = measures
            stubParts[STUB_HANDLE] = pickStubParts(fileName)
            Log.i(
                TAG,
                "openScore (stub): '$title' | $measures measures | " +
                    "${stubParts[STUB_HANDLE]?.size ?: 0} parts"
            )
            return ScoreHandle(STUB_HANDLE)
        }

        if (!checkLoaded()) return null
        return try {
            val handle = openScore(uri.toString())
            if (handle == 0L) {
                lastError.value = "openScore returned 0 for uri=$uri"
                null
            } else {
                ScoreHandle(handle)
            }
        } catch (e: Throwable) {
            handleError("openScore", e)
            null
        }
    }

    /**
     * 根据文件名特征选取一组示例分谱(Stub 模式专用)。
     *
     * 命中规则(大小写不敏感):
     *  - 包含 `piano` / `sonata` / `nocturne` → 钢琴独奏
     *  - 包含 `quartet` / `string`           → 弦乐四重奏
     *  - 包含 `trio`                          → 钢琴三重奏
     *  - 包含 `wind` / `woodwind`             → 木管四重奏
     *  - 包含 `orchestra` / `symphony`        → 小型管弦乐
     *  - 其他                                  → 默认 4 件:钢琴/小提琴/大提琴/长笛
     */
    private fun pickStubParts(fileName: String): List<PartInfo> {
        val name = fileName.lowercase()
        return when {
            "piano" in name || "sonata" in name || "nocturne" in name -> listOf(
                PartInfo(0, "Piano", 0, 2),
            )
            "quartet" in name || "string" in name -> listOf(
                PartInfo(0, "Violin I", 40, 1),
                PartInfo(1, "Violin II", 40, 1),
                PartInfo(2, "Viola", 41, 1),
                PartInfo(3, "Violoncello", 42, 1),
            )
            "trio" in name -> listOf(
                PartInfo(0, "Piano", 0, 2),
                PartInfo(1, "Violin", 40, 1),
                PartInfo(2, "Violoncello", 42, 1),
            )
            "wind" in name || "woodwind" in name -> listOf(
                PartInfo(0, "Flute", 73, 1),
                PartInfo(1, "Oboe", 68, 1),
                PartInfo(2, "Clarinet", 71, 1),
                PartInfo(3, "Bassoon", 70, 1),
            )
            "orchestra" in name || "symphony" in name -> listOf(
                PartInfo(0, "Flute", 73, 1),
                PartInfo(1, "Oboe", 68, 1),
                PartInfo(2, "Clarinet", 71, 1),
                PartInfo(3, "Bassoon", 70, 1),
                PartInfo(4, "French Horn", 60, 1),
                PartInfo(5, "Trumpet", 56, 1),
                PartInfo(6, "Timpani", 47, 1),
                PartInfo(7, "Violin I", 40, 1),
                PartInfo(8, "Violin II", 40, 1),
                PartInfo(9, "Viola", 41, 1),
                PartInfo(10, "Violoncello", 42, 1),
                PartInfo(11, "Contrabass", 43, 1),
            )
            else -> listOf(
                PartInfo(0, "Piano", 0, 2),
                PartInfo(1, "Violin", 40, 1),
                PartInfo(2, "Violoncello", 42, 1),
                PartInfo(3, "Flute", 73, 1),
            )
        }
    }

    /**
     * 关闭 Score(防御性调用,即使 handle 失效也不抛)。
     */
    fun closeScore(handle: ScoreHandle) {
        if (!checkLoaded()) return
        try {
            closeScore(handle.value)
        } catch (e: Throwable) {
            handleError("closeScore", e)
        }
    }

    /**
     * 获取谱面标题。
     *
     * Stub 模式下返回 [stubTitles] 中记录的文件名。
     *
     * @return 标题字符串;失败时设置 lastError 并返回 null
     */
    fun getScoreTitle(handle: ScoreHandle): String? {
        if (stubMode) {
            return stubTitles[handle.value] ?: "未命名谱面"
        }
        if (!checkLoaded()) return null
        return try {
            getScoreTitle(handle.value)
        } catch (e: Throwable) {
            handleError("getScoreTitle", e)
            null
        }
    }

    /**
     * 获取小节数。
     *
     * Stub 模式下返回 [stubMeasures] 中记录的随机值(20-80)。
     *
     * @return 小节数;失败时返回 0 并设置 lastError
     */
    fun getMeasureCount(handle: ScoreHandle): Int {
        if (stubMode) {
            return stubMeasures[handle.value] ?: 32
        }
        if (!checkLoaded()) return 0
        return try {
            getMeasureCount(handle.value)
        } catch (e: Throwable) {
            handleError("getMeasureCount", e)
            0
        }
    }

    /**
     * 获取谱面包含的分谱(乐器声部)列表。
     *
     * Stub 模式下返回 [stubParts] 中根据文件名特征生成的乐器组合
     * (钢琴独奏 / 弦乐四重奏 / 钢琴三重奏 / 木管四重奏 / 管弦乐)。
     *
     * @return 分谱列表;失败时返回空列表并设置 lastError
     */
    fun getPartList(handle: ScoreHandle): List<PartInfo> {
        if (stubMode) {
            return stubParts[handle.value] ?: emptyList()
        }
        if (!checkLoaded()) return emptyList()
        // TODO(stub→native): 接入 native getPartList(handle: Long): Array<PartInfo>
        // 当前 native stub 未实现此方法,暂时返回空列表
        return try {
            // native getPartList(handle.value)
            emptyList()
        } catch (e: Throwable) {
            handleError("getPartList", e)
            emptyList()
        }
    }

    /**
     * 把谱面渲染到 Bitmap。
     *
     * @return 渲染后的 Bitmap;失败时设置 lastError 并返回 null
     */
    fun renderToBitmap(handle: ScoreHandle, width: Int, height: Int, scale: Float): Bitmap? {
        if (!checkLoaded()) return null
        return try {
            val bmp = renderToBitmap(handle.value, width, height, scale)
            if (bmp == null) {
                lastError.value = "renderToBitmap returned null"
            }
            bmp
        } catch (e: Throwable) {
            handleError("renderToBitmap", e)
            null
        }
    }

    /**
     * 设置视口(下次 renderToBitmap 时使用)。
     */
    fun setViewport(handle: ScoreHandle, scale: Float, tx: Float, ty: Float) {
        if (!checkLoaded()) return
        try {
            setViewport(handle.value, scale, tx, ty)
        } catch (e: Throwable) {
            handleError("setViewport", e)
        }
    }

    /**
     * 同步设备 profile 到 C++ 层。
     *
     * 在以下时机调用:
     * - [nativeInit] 之后;
     * - 旋转 / 折叠触发 `onConfigurationChanged` 后由 `MuseScoreApplication` 调用。
     */
    fun setDeviceProfile(profile: DeviceProfile) {
        if (!checkLoaded()) return
        try {
            setDeviceProfile(
                densityDpi = profile.densityDpi,
                density = profile.density,
                xdpi = profile.xdpi,
                ydpi = profile.ydpi,
                widthPx = profile.widthPx,
                heightPx = profile.heightPx,
                isTablet = profile.isTablet
            )
        } catch (e: Throwable) {
            handleError("setDeviceProfile", e)
        }
    }

    /**
     * 保存谱面到 .mscz 文件。
     *
     * @return 写盘是否成功;失败时设置 lastError 并返回 false
     */
    fun saveScore(handle: ScoreHandle, path: String): Boolean {
        if (!checkLoaded()) return false
        return try {
            saveScore(handle.value, path)
        } catch (e: Throwable) {
            handleError("saveScore", e)
            false
        }
    }

    // ==========================================================================
    // 内部辅助
    // ==========================================================================

    /** 检查 native lib 是否加载;未加载时设置 lastError 并返回 false。 */
    private fun checkLoaded(): Boolean {
        if (!isLoaded) {
            lastError.value = "Native library not loaded"
            Log.e(TAG, "Native library not loaded")
            return false
        }
        return true
    }

    /** 统一记录异常并写入 lastError。 */
    private fun handleError(op: String, e: Throwable) {
        lastError.value = "$op failed: ${e.message}"
        Log.e(TAG, "$op failed", e)
    }
}
