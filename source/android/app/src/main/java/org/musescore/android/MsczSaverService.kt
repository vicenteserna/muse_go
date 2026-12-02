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
 * MsczSaverService —— 在 Activity `onPause` 时将当前 Score 序列化到磁盘。
 *
 * 设计参考:Krita `DocumentSaverService`(packaging/android/apk/src/org/krita/android/DocumentSaverService.java)。
 *
 * 关键点:
 * 1. Service 类型为 `shortService`(Android 12+ 引入),允许在后台短暂运行;
 *    Manifest 中通过 `android:foregroundServiceType="shortService"` 声明。
 * 2. 在 [android.app.Activity.onPause] 时由调用方启动,并携带 [EXTRA_ACTION] = [ACTION_START_SAVING]
 *    以及当前 score handle 与目标保存路径。
 * 3. 收到 [ACTION_KILL_PROCESS] 时调用 [stopSelf] 自我终止(用于 Activity onDestroy)。
 * 4. Android 12+(API 31+)对后台启动 Foreground Service 有严格限制,
 *    调用方应使用 [startMsczSaverServiceCompat] 启动,内部已做双 try-catch 容错。
 *
 * Manifest 注册(Task 1 已完成):
 * ```xml
 * <service
 *     android:name="org.musescore.android.MsczSaverService"
 *     android:foregroundServiceType="shortService"
 *     android:exported="false" />
 * ```
 *
 * 使用示例(在 MainActivity):
 * ```kotlin
 * override fun onPause() {
 *     super.onPause()
 *     startMsczSaverServiceCompat(
 *         action = MsczSaverService.ACTION_START_SAVING,
 *         handle = currentScoreHandle,
 *         path = currentScorePath
 *     )
 * }
 *
 * override fun onDestroy() {
 *     startMsczSaverServiceCompat(action = MsczSaverService.ACTION_KILL_PROCESS)
 *     super.onDestroy()
 * }
 * ```
 *
 * @see EngravingBridge
 */
package org.musescore.android

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

/**
 * 自动保存 Service,在 Activity `onPause` 时通过 JNI 将当前 Score 写入 .mscz 文件。
 *
 * 行为:
 * - 收到 [ACTION_START_SAVING]:拉起 foreground notification,调用 [EngravingBridge.saveScore]
 *   同步写盘,完成后 `stopSelf`。
 * - 收到 [ACTION_KILL_PROCESS]:直接 `stopSelf`(由 MainActivity `onDestroy` 触发)。
 */
class MsczSaverService : Service() {

    companion object {
        private const val TAG = "MsczSaverService"
        private const val CHANNEL_ID = "musescore_save_channel"
        private const val NOTIFICATION_ID = 1001

        /** Intent extra:指定本次启动的行为(`START_SAVING` 或 `KILL_PROCESS`)。 */
        const val EXTRA_ACTION = "extra_action"

        /** Intent extra:Score 句柄(`EngravingBridge.openScore` 返回的 long)。 */
        const val EXTRA_SCORE_HANDLE = "extra_score_handle"

        /** Intent extra:目标保存路径(绝对路径,通常指向 `.mscz`)。 */
        const val EXTRA_SAVE_PATH = "extra_save_path"

        /** Action:执行一次保存。 */
        const val ACTION_START_SAVING = "action_start_saving"

        /** Action:终止 Service(由 Activity `onDestroy` 触发)。 */
        const val ACTION_KILL_PROCESS = "action_kill_process"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.getStringExtra(EXTRA_ACTION)) {
            ACTION_START_SAVING -> {
                val handle = intent.getLongExtra(EXTRA_SCORE_HANDLE, 0L)
                val path = intent.getStringExtra(EXTRA_SAVE_PATH)
                // 必须先 startForeground,否则 Android 12+ 会抛 ForegroundServiceStartNotAllowedException
                startSavingForeground()
                performSave(handle, path)
                stopSelf()
            }
            ACTION_KILL_PROCESS -> {
                Log.i(TAG, "Received KILL_PROCESS, stopping self")
                stopSelf()
            }
        }
        // 不需要被系统自动重启:保存任务是一次性的
        return START_NOT_STICKY
    }

    /**
     * 拉起 foreground notification。
     *
     * - Android 14+(API 34,UPSIDE_DOWN_CAKE)起,`startForeground` 必须显式指定
     *   [ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE]。
     * - 低版本使用不带 type 的重载。
     */
    private fun startSavingForeground() {
        createNotificationChannel()
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_saving))
            .setSmallIcon(android.R.drawable.ic_menu_save)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    /**
     * 调用 [EngravingBridge.saveScore] 执行实际写盘。
     *
     * 任何异常都被 catch,避免 Service 崩溃影响进程;失败仅记录日志。
     */
    private fun performSave(handle: Long, path: String?) {
        if (handle == 0L || path.isNullOrEmpty()) {
            Log.w(TAG, "Invalid handle ($handle) or path ($path), skip saving")
            return
        }
        try {
            val success = EngravingBridge.saveScore(handle, path)
            if (success) {
                Log.i(TAG, "Score saved to $path")
            } else {
                Log.e(TAG, "Failed to save score to $path")
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Exception saving score", e)
        }
    }

    /**
     * 创建 LOW importance 通知通道(Android 8+ O 起必须)。
     * 通道只需创建一次,重复调用是 no-op。
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_save),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_save_desc)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}

/**
 * 启动 [MsczSaverService] 的兼容封装,处理 Android 12+ Foreground Service 启动限制。
 *
 * 双 try-catch 策略(参考 Krita `MainActivity.startService`):
 * 1. 外层 catch 兜底所有异常;
 * 2. 内层先尝试 `startForegroundService`(Android 8+),若系统抛
 *    `ForegroundServiceStartNotAllowedException`(Android 12+ 后台启动场景),
 *    再降级用 `startService` 重试;
 * 3. 降级失败仅记录日志,不阻断 Activity 生命周期。
 *
 * @param action [MsczSaverService.ACTION_START_SAVING] 或 [MsczSaverService.ACTION_KILL_PROCESS]
 * @param handle Score 句柄,仅在 `action = ACTION_START_SAVING` 时需要
 * @param path  目标保存路径,仅在 `action = ACTION_START_SAVING` 时需要
 */
fun Context.startMsczSaverServiceCompat(action: String, handle: Long = 0L, path: String? = null) {
    val intent = Intent(this, MsczSaverService::class.java).apply {
        putExtra(MsczSaverService.EXTRA_ACTION, action)
        if (handle != 0L) putExtra(MsczSaverService.EXTRA_SCORE_HANDLE, handle)
        if (path != null) putExtra(MsczSaverService.EXTRA_SAVE_PATH, path)
    }
    try {
        try {
            // Android 8+(O)起,启动 Service 后必须在 5 秒内调用 startForeground,
            // 否则会抛 ANR / crash。因此使用 startForegroundService 而非 startService。
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } catch (e: android.app.ForegroundServiceStartNotAllowedException) {
            // Android 12+ 限制:App 处于后台时不允许启动 foreground service。
            // 此时降级为普通 startService(可能同样被限制,但至少尝试一次)。
            Log.w("MsczSaverService", "ForegroundServiceStartNotAllowedException: ${e.message}")
            try {
                startService(intent)
            } catch (e2: Throwable) {
                Log.e("MsczSaverService", "startService fallback failed", e2)
            }
        }
    } catch (e: Throwable) {
        Log.e("MsczSaverService", "Failed to start service", e)
    }
}
