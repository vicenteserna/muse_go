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
 * MuseScore Android Application 入口(PPI 适配维度四:运行时动态探测)。
 *
 * 职责:
 * 1. 在 [onCreate] 中调用 [DeviceClassifier.detect] 完成首次设备配置探测;
 * 2. 通过 [EngravingBridge.setDeviceProfile] 将探测结果同步到 C++ 层;
 * 3. 安装 [ComponentCallbacks2] 监听全局配置变更,转发到
 *    [DeviceClassifier.onConfigurationChanged] 实现重新探测。
 *
 * Manifest 注册提醒:
 *   Task 1 创建 `MuseScore/android/app/src/main/AndroidManifest.xml` 后,
 *   需在 `<application>` 标签上添加 `android:name=".MuseScoreApplication"` 引用,
 *   否则系统不会使用本类作为 Application 入口。
 *
 *   示例:
 *   ```xml
 *   <application
 *       android:name=".MuseScoreApplication"
 *       ...>
 *   ```
 *
 * @see DeviceClassifier
 * @see org.musescore.android.EngravingBridge
 */
package org.musescore.android

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import org.musescore.android.ppi.DeviceClassifier

/**
 * MuseScore Application 入口。
 *
 * 在 [onCreate] 中:
 * 1. 触发 [DeviceClassifier.detect] 一次性探测设备;
 * 2. 尝试同步 [DeviceProfile] 到 C++ 层(可能因 EngravingBridge 尚未初始化而失败,
 *    故用 try-catch 包裹;此调用会在 [EngravingBridge.nativeInit] 之后由
 *    [MainActivity] 再次执行,以确保 C++ 侧拿到最新 profile);
 * 3. 注册 [ComponentCallbacks2] 监听系统配置变更并转发给 [DeviceClassifier]。
 */
class MuseScoreApplication : Application() {

    /**
     * 全局配置变更回调,转发到 [DeviceClassifier.onConfigurationChanged]。
     *
     * 使用 [ComponentCallbacks2] 而非仅 [ComponentCallbacks] 是为了同时接收
     * `onLowMemory` / `onTrimMemory` 等内存压力信号(本类当前不做实际处理,
     * 但保留接口便于后续扩展,例如清理 GlyphCache)。
     */
    private val configCallbacks = object : ComponentCallbacks2 {
        override fun onConfigurationChanged(newConfig: Configuration) {
            // 转发到 DeviceClassifier,触发重新探测并广播 DeviceProfileChanged。
            DeviceClassifier.onConfigurationChanged(newConfig)

            // 重新同步到 C++ 层。这里同样用 try-catch 容错:若 native 层尚未初始化,
            // 此次调用会失败,等 EngravingBridge.nativeInit 之后会重新执行。
            try {
                EngravingBridge.setDeviceProfile(DeviceClassifier.current)
            } catch (t: Throwable) {
                // EngravingBridge 未加载 / native 未注册 / Class 尚未初始化等场景,
                // 忽略;后续 EngravingBridge.nativeInit 完成后会重新 setDeviceProfile。
            }
        }

        override fun onLowMemory() {
            // 当前不处理;后续可用于清理 GlyphCache / 谱面缓存。
        }

        override fun onTrimMemory(level: Int) {
            // 当前不处理;level >= TRIM_MEMORY_RUNNING_CRITICAL 时可考虑释放渲染缓存。
        }
    }

    override fun onCreate() {
        super.onCreate()

        // 1. 一次性探测设备配置并写入 DeviceClassifier._profile。
        //    用 try-catch 兜底:Android 11+ 上 Application Context 不再关联 Display,
        //    某些探测路径可能抛异常。失败时 MainActivity.onCreate 会再次尝试探测。
        //    Application 启动失败会直接 crash 进程,绝不能让本块抛出。
        try {
            DeviceClassifier.detect(this)
        } catch (t: Throwable) {
            android.util.Log.e("MuseScoreApplication", "DeviceClassifier.detect failed", t)
        }

        // 2. 同步 DeviceProfile 到 C++ 层。
        //    用 try-catch 容错:Application.onCreate 早于 EngravingBridge.nativeInit,
        //    native lib 可能尚未加载,会抛 UnsatisfiedLinkError / NoClassDefFoundError。
        //    此调用会在 EngravingBridge.nativeInit(MainActivity.onCreate)之后重新执行,
        //    以确保 C++ 侧拿到最终的 profile。
        try {
            EngravingBridge.setDeviceProfile(DeviceClassifier.current)
        } catch (t: Throwable) {
            // 预期失败:native 库尚未加载或 EngravingBridge 类尚未初始化,或 DeviceClassifier 尚未探测成功。
            // 后续 EngravingBridge.nativeInit 完成后会再次调用 setDeviceProfile。
        }

        // 3. 注册全局 ComponentCallbacks2,监听旋转 / 密度变更 / 折叠等配置事件。
        //    不需要在 onTerminate 中 unregister:Application 进程结束时整个 VM 都会销毁。
        registerComponentCallbacks(configCallbacks)
    }
}
