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
 * MainActivity —— MuseScore Android 端唯一 Activity 入口。
 *
 * 设计参考:Krita `packaging/android/apk/src/org/krita/android/MainActivity.java`
 * (Krita 同样采用"单 Activity + Compose/Canvas"的精简架构,以最小化 Android 生命周期
 * 复杂度,并把渲染与事件处理下沉到 Compose / native 层)。
 *
 * 职责:
 * 1. 在 [onCreate] 中触发设备探测(防止 [MuseScoreApplication] 漏掉)并初始化
 *    [EngravingBridge];
 * 2. 处理 `.mscz/.mscx` 等 Intent URI(冷启动走 [onCreate],热启动走 [onNewIntent]);
 * 3. 监听 [onConfigurationChanged] 同步设备 profile 到 C++ 层(PPI 适配维度四);
 * 4. 在 [onPause] 启动 [MsczSaverService] 自动保存,在 [onDestroy] 通知 Service 关闭;
 * 5. 在 [onGenericMotionEvent] 中转发触控板事件(参考 Krita,后续可手动 dispatch
 *    到 Compose pointerInput);
 * 6. 启动时读取 [android.app.ApplicationExitInfo] 检测上次崩溃并上报(占位 log,
 *    后续接入 Sentry)。
 *
 * Manifest 注册(Task 1 已完成):
 * ```xml
 * <activity
 *     android:name="org.musescore.android.MainActivity"
 *     android:launchMode="singleTask"
 *     android:resizeableActivity="true"
 *     android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|density|fontScale|uiMode">
 *     ...
 * </activity>
 * ```
 *
 * @see EngravingBridge
 * @see DeviceClassifier
 * @see MsczSaverService
 * @see MuseScoreApp
 */
package org.musescore.android

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import org.musescore.android.ppi.DeviceClassifier
import org.musescore.android.ui.MuseScoreApp  // Task 12 提供
import org.musescore.android.ui.theme.MuseScoreTheme

class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    /** 冷启动 / onNewIntent 接收到的待打开 Score URI,会传给 [MuseScoreApp]。 */
    private var pendingScoreUri: Uri? = null

    /** 标记 [MsczSaverService] 是否已启动,避免重复启动。 */
    private var serviceStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // 启用 edge-to-edge 沉浸式状态栏(Android 15+ 默认强制,这里显式启用以兼容低版本)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // 1. 探测设备(防止 Application 漏掉)
        DeviceClassifier.detect(this)

        // 2. 初始化 EngravingBridge
        try {
            EngravingBridge.nativeInit(DeviceClassifier.current)
            Log.i(TAG, "EngravingBridge initialized")
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to init EngravingBridge", e)
        }

        // 3. 处理 Intent 中的 URI(冷启动路径)
        intent?.data?.let { uri ->
            pendingScoreUri = uri
            Log.i(TAG, "Pending score URI from cold start: $uri")
        }

        // 4. 检查上次崩溃
        checkLastCrash()

        // 5. 设置 Compose 内容
        setContent {
            MuseScoreTheme {
                verifyDensityConsistency()
                MuseScoreApp(initialScoreUri = pendingScoreUri)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // 热启动路径:应用已在运行,直接加载文件
        intent.data?.let { uri ->
            Log.i(TAG, "Opening score from new intent: $uri")
            // 通过 Compose state 传递给 MuseScoreApp
            pendingScoreUri = uri
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // PPI 适配维度四:重新探测设备 profile
        DeviceClassifier.onConfigurationChanged(newConfig)
        // 同步到 C++ 层
        try {
            EngravingBridge.setDeviceProfile(DeviceClassifier.current)
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to sync device profile after configuration change", e)
        }
    }

    override fun onStart() {
        super.onStart()
        // 注意:此前在此处调用 startMsczSaverServiceCompat(ACTION_KILL_PROCESS)
        // 会导致 Android 8+ 上 startForegroundService 启动后 5s 内未调 startForeground,
        // 系统抛 ForegroundServiceDidNotStartInTimeException 使 App 崩溃。
        // ACTION_KILL_PROCESS 本身无意义,直接移除;Service 由 onPause 按需启动。
    }

    override fun onPause() {
        super.onPause()
        // onPause 时触发自动保存
        // 注意:handle/path 应从当前 ScoreViewModel 获取,此处占位
        startMsczSaverServiceCompat(MsczSaverService.ACTION_START_SAVING)
    }

    override fun onDestroy() {
        // 通知 Service 关闭
        startMsczSaverServiceCompat(MsczSaverService.ACTION_KILL_PROCESS)
        super.onDestroy()
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        // 触控板事件手动转发(参考 Krita)
        if (event.isFromSource(InputDevice.SOURCE_TOUCHPAD)) {
            Log.d(TAG, "Touchpad motion event: ${event.action}")
            // 在 Compose 中,事件由 Compose pointerInput 处理,这里仅打印 log
            // 后续如有需要可手动 dispatch 到 Compose Modifier.pointerInput
        }
        return super.onGenericMotionEvent(event)
    }

    /**
     * 检查上次进程退出原因(Android 11+ [ActivityManager.getHistoricalProcessExitReasons])。
     *
     * 若检测到非正常退出(如 `ApplicationExitInfo.REASON_CRASH_NATIVE` 等),
     * 当前仅打印 warning log;后续接入 Sentry 时在此上报。
     */
    private fun checkLastCrash() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val am = getSystemService(ActivityManager::class.java)
                val exitReasons = am?.getHistoricalProcessExitReasons(packageName, 0, 1)
                if (!exitReasons.isNullOrEmpty()) {
                    val lastExit = exitReasons[0]
                    Log.w(TAG, "Last app exit: reason=${lastExit.reason}, " +
                        "importance=${lastExit.importance}, " +
                        "timestamp=${lastExit.timestamp}")
                    // TODO: 上报到 Sentry(上游已用 Sentry)
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to get application exit info", e)
            }
        }
    }
}

@Composable
private fun verifyDensityConsistency() {
    val composeDensity = LocalDensity.current.density
    val profileDensity = DeviceClassifier.current.density
    if (kotlin.math.abs(composeDensity - profileDensity) > 0.01f) {
        Log.w("MainActivity", "Density mismatch: Compose=$composeDensity, DeviceProfile=$profileDensity")
    }
}
