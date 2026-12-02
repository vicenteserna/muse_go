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
 * AudioBridge —— Kotlin 单例,封装音频播放后端(FluidSynth / Oboe / AAudio)。
 *
 * 设计意图:
 *  - 当前为 stub 占位:不实际加载 FluidSynth,所有方法返回 mock 数据
 *    或 no-op,让 UI 可以独立测试播放流程;
 *  - 未来接入 FluidSynth 后,在本类内部 `init` 块加载 `libfluidsynth.so`,
 *    通过 JNI 调用 fluid_synth_* 系列 C API 完成真实音频渲染。
 *
 * 调用链(stub 模式):
 * ```
 * Kotlin (本文件)
 *   -> (无 JNI 调用,直接返回 mock 状态)
 * ```
 *
 * 调用链(完整接入后):
 * ```
 * Kotlin (本文件)
 *   -> JNI 边界 (audio_jni.cpp)
 *     -> FluidSynth C API (fluid_synth_new / fluid_synth_noteon / fluid_synth_noteoff)
 *     -> Oboe / AAudio(底层音频输出流)
 * ```
 *
 * 主要 API:
 *  - [init]:加载 native 库,失败时 stubMode = true
 *  - [loadSoundFont]:加载 .sf2 / .sf3 音色库
 *  - [playNote]:触发一个音符的播放
 *  - [stopNote]:停止一个音符
 *  - [setBpm]:设置播放速度
 *
 * @see org.musescore.android.ui.playback.PlaybackBar
 */
package org.musescore.android

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AudioBridge {

    private const val TAG = "AudioBridge"

    /**
     * native 库 `libfluidsynth.so` 是否成功加载。
     *
     * 加载失败时所有 native 调用均会短路,但 stubMode = true 仍可让 UI 演示播放流程。
     */
    @Volatile
    var isLoaded: Boolean = false
        private set

    /**
     * Stub 模式开关:即便 native 库加载成功,只要 stub 模式开启就会短路到 mock 状态。
     *
     * 默认 true,与 EngravingBridge.stubMode 一致。
     * 后续接入 FluidSynth 后将默认改为 false。
     */
    @Volatile
    var stubMode: Boolean = true

    /**
     * 当前是否在播放中。
     */
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    /**
     * 当前播放位置(0.0 - 1.0,相对总小节数)。
     */
    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    /**
     * 当前播放到的 BPM。
     */
    private val _bpm = MutableStateFlow(120)
    val bpm: StateFlow<Int> = _bpm.asStateFlow()

    /**
     * 当前已加载的 SoundFont 文件名(空表示未加载)。
     */
    private val _soundFontName = MutableStateFlow("")
    val soundFontName: StateFlow<String> = _soundFontName.asStateFlow()

    init {
        // 尝试加载 FluidSynth native 库(占位:当前未打包 .so)
        try {
            System.loadLibrary("fluidsynth")
            isLoaded = true
            Log.i(TAG, "libfluidsynth.so loaded")
        } catch (e: UnsatisfiedLinkError) {
            isLoaded = false
            Log.i(TAG, "libfluidsynth.so not loaded (stub mode): ${e.message}")
        }
    }

    /**
     * 加载 SoundFont 文件。
     *
     * Stub 模式下不真正加载,仅记录文件名,让 UI 显示已加载状态。
     *
     * @param path .sf2 / .sf3 文件路径
     * @return 是否成功(stub 模式下永远返回 true)
     */
    fun loadSoundFont(path: String): Boolean {
        if (stubMode) {
            val name = path.substringAfterLast('/').substringBeforeLast('.')
            _soundFontName.value = if (name.isNotEmpty()) "$name.sf2" else ""
            Log.i(TAG, "loadSoundFont (stub): '$name'")
            return true
        }
        if (!isLoaded) return false
        // TODO: native loadSoundFont(path: String): Boolean
        return false
    }

    /**
     * 开始播放。
     *
     * Stub 模式下仅切换 [_isPlaying] 状态,实际进度推进由
     * [org.musescore.android.ui.score.ScoreViewModel] 的 LaunchedEffect 模拟。
     */
    fun play() {
        _isPlaying.value = true
        if (stubMode) return
        if (!isLoaded) return
        // TODO: native play()
    }

    /**
     * 暂停播放。
     */
    fun pause() {
        _isPlaying.value = false
        if (stubMode) return
        if (!isLoaded) return
        // TODO: native pause()
    }

    /**
     * 停止播放并重置进度为 0。
     */
    fun stop() {
        _isPlaying.value = false
        _progress.value = 0f
        if (stubMode) return
        if (!isLoaded) return
        // TODO: native stop()
    }

    /**
     * 跳转到指定位置。
     *
     * @param position 0.0 - 1.0
     */
    fun seek(position: Float) {
        _progress.value = position.coerceIn(0f, 1f)
        if (stubMode) return
        if (!isLoaded) return
        // TODO: native seek(position: Float)
    }

    /**
     * 设置 BPM。
     */
    fun setBpm(value: Int) {
        _bpm.value = value.coerceIn(40, 240)
        if (stubMode) return
        if (!isLoaded) return
        // TODO: native setBpm(value: Int)
    }

    /**
     * 触发一个音符的播放(MIDI noteon)。
     *
     * @param channel MIDI 通道(0-15)
     * @param key      MIDI 音高(0-127,60 = 中央 C / C4)
     * @param velocity 力度(0-127,0 等同于 noteoff)
     */
    fun playNote(channel: Int, key: Int, velocity: Int) {
        if (stubMode) {
            Log.d(TAG, "playNote (stub): ch=$channel key=$key vel=$velocity")
            return
        }
        if (!isLoaded) return
        // TODO: native playNote(channel: Int, key: Int, velocity: Int)
    }

    /**
     * 停止一个音符的播放(MIDI noteoff)。
     */
    fun stopNote(channel: Int, key: Int) {
        if (stubMode) {
            Log.d(TAG, "stopNote (stub): ch=$channel key=$key")
            return
        }
        if (!isLoaded) return
        // TODO: native stopNote(channel: Int, key: Int)
    }

    /**
     * 内部状态更新(由 ScoreViewModel 的 LaunchedEffect 在 stub 模式下调用,
     * 模拟播放进度推进)。
     */
    internal fun updateProgress(progress: Float) {
        _progress.value = progress
    }
}
