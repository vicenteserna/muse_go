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
 * 设备分类器(PPI 适配维度四:运行时动态探测)
 *
 * 进程内单例,负责在 Application 启动时一次性探测设备配置并贯穿全应用;
 * 在 [android.content.res.Configuration] 发生变化(旋转、折叠、密度变更)时,
 * 通过 [onConfigurationChanged] 重新探测并广播新的 [DeviceProfile]。
 *
 * 调用约定:
 * 1. [org.musescore.android.MuseScoreApplication.onCreate] 中调用 [detect] 完成首次采集;
 * 2. 通过 [profile] (StateFlow) 在 Compose / 业务层观察变更;
 * 3. 通过 [current] 同步获取当前快照(若未探测将抛出 [IllegalStateException])。
 *
 * @see DeviceProfile
 * @see org.musescore.android.MuseScoreApplication
 */
package org.musescore.android.ppi

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// 占位:后续接入 Jetpack WindowManager 实现折叠屏检测时启用此 import。
// import androidx.window.layout.WindowInfoTracker
// import androidx.window.layout.FoldingFeature

/**
 * 设备分类器单例。
 *
 * 持有当前 [DeviceProfile] 作为 [StateFlow],供 Compose 与业务层订阅;
 * 同时提供 [current] 同步访问入口,便于在不便订阅的场景直接读取。
 */
object DeviceClassifier {

    /** 当前设备配置档案(可空,在 [detect] 调用前为 null)。 */
    private val _profile = MutableStateFlow<DeviceProfile?>(null)

    /** 对外暴露的只读 StateFlow,用于响应式订阅配置变更。 */
    val profile: StateFlow<DeviceProfile?> = _profile.asStateFlow()

    /**
     * 当前设备配置档案(同步访问入口)。
     *
     * 在 [detect] 调用之前访问将抛出 [IllegalStateException]。
     */
    val current: DeviceProfile
        get() = _profile.value
            ?: throw IllegalStateException("DeviceClassifier.detect() must be called first")

    /**
     * 由 [org.musescore.android.MuseScoreApplication] 注入的 Application Context,
     * 供 [onConfigurationChanged] 在缺少 Context 参数时重新读取 Resources。
     */
    @Volatile
    private var attachedApplicationContext: Context? = null

    /**
     * 探测设备配置并写入 [_profile]。
     *
     * 采集来源:
     * - Android 11+(API 30+):用平台 [WindowManager.getCurrentWindowMetrics]
     *   (即 currentWindowMetrics)的 bounds 获取物理像素;
     * - Android 9/10 回退:用 [Display.getRealMetrics] 获取物理像素;
     * - [Context.getResources].displayMetrics:densityDpi / xdpi / ydpi / scaledDensity / density;
     * - [Context.getResources].configuration:screenWidthDp / screenHeightDp /
     *   smallestScreenWidthDp / orientation;
     * - [Context.getDisplay] 的 refreshRate(回退 60f);
     * - [checkFoldable] 折叠屏判定(占位,始终返回 false)。
     *
     * @param context 任意 Context(内部使用 applicationContext 避免泄漏)
     * @return 探测到的 [DeviceProfile]
     */
    fun detect(context: Context): DeviceProfile {
        val appContext = context.applicationContext
        // 缓存 applicationContext,供 onConfigurationChanged 复用。
        attachedApplicationContext = appContext

        val metrics = appContext.resources.displayMetrics
        val configuration = appContext.resources.configuration

        // —— 物理像素采集(Android 11+ 优先 currentWindowMetrics,回退 getRealMetrics)——
        val (widthPxFallback, heightPxFallback) = physicalPixels(appContext)

        // —— displayMetrics 提供密度相关信息 ——
        val densityDpi = metrics.densityDpi
        val density = metrics.density
        val xdpi = metrics.xdpi
        val ydpi = metrics.ydpi
        val scaledDensity = metrics.scaledDensity

        // —— configuration 提供屏幕 dp / 方向 / 最小宽度 ——
        // Configuration.screenWidthDp / screenHeightDp 在某些极端场景可能为 0(SN_UNDEF),
        // 此时通过物理像素 / density 兜底估算。
        val widthDp = configuration.screenWidthDp.takeIf { it > 0 }
            ?: ((widthPxFallback / density).toInt().coerceAtLeast(0))
        val heightDp = configuration.screenHeightDp.takeIf { it > 0 }
            ?: ((heightPxFallback / density).toInt().coerceAtLeast(0))
        val smallestScreenWidthDp = configuration.smallestScreenWidthDp
        val orientation = configuration.orientation

        // —— 刷新率 ——
        val refreshRate = getDisplay(appContext)?.refreshRate ?: 60f

        // —— 折叠屏(占位)——
        val isFoldable = checkFoldable(appContext)

        val profile = DeviceProfile(
            widthDp = widthDp,
            heightDp = heightDp,
            densityDpi = densityDpi,
            density = density,
            xdpi = xdpi,
            ydpi = ydpi,
            scaledDensity = scaledDensity,
            smallestScreenWidthDp = smallestScreenWidthDp,
            isFoldable = isFoldable,
            orientation = orientation,
            refreshRate = refreshRate,
        )

        _profile.value = profile
        return profile
    }

    /**
     * 响应 [android.app.Application.onConfigurationChanged] 或
     * [android.app.Activity.onConfigurationChanged] 时,重新探测设备配置并更新 [_profile]。
     *
     * 调用方需在 [org.musescore.android.MuseScoreApplication] 中通过
     * [android.content.ComponentCallbacks2] 注册本回调。`newConfig` 仅用于触发,
     * 实际数值仍从 Resources 重新读取以确保最新。
     *
     * @param newConfig 系统下发的新 [Configuration]
     */
    fun onConfigurationChanged(newConfig: Configuration) {
        // 忽略 newConfig,直接复用 detect 时缓存的 applicationContext 重新探测。
        val appContext = attachedApplicationContext ?: return
        detect(appContext)
    }

    /**
     * 采集屏幕物理像素(widthPx, heightPx)。
     *
     * - API 30+:用平台 [WindowManager.getCurrentWindowMetrics] (即 currentWindowMetrics)
     *   的 bounds,这是包含系统栏的真实显示区域,最接近"物理屏幕"语义;
     * - API 28/29:回退到 [Display.getRealMetrics],该 API 同样返回包含系统栏的物理像素。
     */
    private fun physicalPixels(context: Context): Pair<Int, Int> {
        val windowManager = ContextCompat.getSystemService(context, WindowManager::class.java)
            ?: return 0 to 0

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+:使用 currentWindowMetrics.bounds
            val windowMetrics = windowManager.currentWindowMetrics
            val bounds = windowMetrics.bounds
            return bounds.width() to bounds.height()
        }

        // Android 9 / 10 回退:getRealMetrics
        @Suppress("DEPRECATION")
        val display = windowManager.defaultDisplay ?: return 0 to 0
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        display.getRealMetrics(dm)
        return dm.widthPixels to dm.heightPixels
    }

    /**
     * 折叠屏检测(占位实现)。
     *
     * 当前始终返回 false。后续将接入 Jetpack WindowManager
     * (`androidx.window:window` 的 `WindowInfoTracker` / `FoldingFeature`)实现:
     *
     * ```kotlin
     * val windowInfoTracker = WindowInfoTracker.getOrCreate(context)
     * val foldingFeature = windowInfoTracker.windowLayoutInfo(context).first()
     *     .displayFeatures
     *     .filterIsInstance<FoldingFeature>()
     *     .firstOrNull()
     * return foldingFeature != null
     * ```
     *
     * @return 当前始终 false
     */
    private fun checkFoldable(@Suppress("UNUSED_PARAMETER") context: Context): Boolean = false

    /**
     * 获取当前 Display 引用。
     *
     * - API 30+:使用 [Context.getDisplay];
     * - 低版本:使用 [WindowManager.getDefaultDisplay](已 deprecated,仅在旧平台回退)。
     *
     * 注意:Android 11+(API 30)起,Application Context 不再关联 Display,
     * 调用 [Context.getDisplay] 会抛 `UnsupportedOperationException`。
     * 本方法用 try-catch 容错,失败时返回 null(调用方 refreshRate 回退 60f)。
     * Activity Context 仍可正常获取 Display。
     */
    private fun getDisplay(context: Context): Display? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return try {
                context.display
            } catch (e: UnsupportedOperationException) {
                // Application context 不关联 Display,回退到 WindowManager
                val windowManager = ContextCompat.getSystemService(context, WindowManager::class.java)
                @Suppress("DEPRECATION")
                windowManager?.defaultDisplay
            }
        }
        val windowManager = ContextCompat.getSystemService(context, WindowManager::class.java)
            ?: return null
        @Suppress("DEPRECATION")
        return windowManager.defaultDisplay
    }
}
