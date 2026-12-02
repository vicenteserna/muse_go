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
 * PlaybackViewModel.kt - 播放视图模型
 *
 * 集中管理谱面播放状态:
 *  - isPlaying: 当前是否在播放
 *  - progress: 播放进度(0.0 - 1.0)
 *  - bpm: 当前 BPM
 *  - currentMeasure: 当前播放到的小节(基于 progress 推算)
 *  - totalMeasures: 总小节数(由 ScoreViewModel 传入)
 *
 * Stub 模式:
 *  - 通过 LaunchedEffect + delay 模拟播放进度推进
 *  - BPM 影响推进速度(progress 每 (60/bpm/4) 秒前进 1/(totalMeasures*4),假设 4 拍/小节)
 *
 * 完整接入:
 *  - 由 AudioBridge(FluidSynth)驱动实际播放
 *  - 通过 AudioBridge.progress StateFlow 订阅真实播放位置
 *
 * @see org.musescore.android.AudioBridge
 * @see org.musescore.android.ui.playback.PlaybackBar
 */
package org.musescore.android.ui.score

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PlaybackViewModel : ViewModel() {

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _bpm = MutableStateFlow(120)
    val bpm: StateFlow<Int> = _bpm.asStateFlow()

    private val _currentMeasure = MutableStateFlow(1)
    val currentMeasure: StateFlow<Int> = _currentMeasure.asStateFlow()

    /** 总小节数(由外部 setTotalMeasures 设置)。 */
    var totalMeasures: Int = 0
        private set

    private var playbackJob: Job? = null

    /**
     * 设置总小节数(由 ScoreViewModel.openScore 后调用)。
     */
    fun setTotalMeasures(count: Int) {
        totalMeasures = count
        // 若当前位置超出范围,重置到 1
        val cur = _currentMeasure.value
        if (count > 0 && cur > count) {
            _currentMeasure.value = 1
            _progress.value = 0f
        }
    }

    /**
     * 播放 / 暂停 切换。
     */
    fun togglePlay() {
        if (_isPlaying.value) pause() else play()
    }

    /**
     * 开始播放。
     *
     * Stub 模式下启动 [playbackJob] 用 delay 模拟进度推进。
     */
    fun play() {
        if (_isPlaying.value) return
        _isPlaying.value = true
        startStubPlayback()
    }

    /**
     * 暂停播放。
     */
    fun pause() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
    }

    /**
     * 停止播放并重置进度到 0。
     */
    fun stop() {
        pause()
        _progress.value = 0f
        _currentMeasure.value = 1
    }

    /**
     * 跳转到上一小节。
     */
    fun previous() {
        if (_currentMeasure.value > 1) {
            _currentMeasure.value--
            updateProgressFromMeasure()
        }
    }

    /**
     * 跳转到下一小节。
     */
    fun next() {
        if (totalMeasures == 0 || _currentMeasure.value < totalMeasures) {
            _currentMeasure.value++
            updateProgressFromMeasure()
        }
    }

    /**
     * 跳转到指定进度。
     */
    fun seek(progress: Float) {
        _progress.value = progress.coerceIn(0f, 1f)
        updateMeasureFromProgress()
    }

    /**
     * 设置 BPM。
     */
    fun setBpm(value: Int) {
        _bpm.value = value.coerceIn(40, 240)
    }

    /**
     * Stub 模式下启动播放进度推进任务。
     *
     * 假设 4 拍/小节,每拍时长 = 60/bpm 秒,每小节 240/bpm 秒。
     * progress 增量 = delay_ms / (totalMeasures * 240/bpm * 1000)
     */
    private fun startStubPlayback() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (_isPlaying.value) {
                delay(STUB_TICK_MS)
                val total = if (totalMeasures > 0) totalMeasures else 32
                val bpm = _bpm.value
                // 每小节时长(毫秒)= 4 * 60_000 / bpm
                val measureMs = 240_000f / bpm
                val totalMs = total * measureMs
                val delta = STUB_TICK_MS / totalMs
                val newProgress = (_progress.value + delta).coerceAtMost(1f)
                _progress.value = newProgress
                updateMeasureFromProgress()
                if (newProgress >= 1f) {
                    // 播放结束:停止
                    _isPlaying.value = false
                    break
                }
            }
        }
    }

    private fun updateProgressFromMeasure() {
        if (totalMeasures > 0) {
            _progress.value = (_currentMeasure.value - 1).toFloat() / totalMeasures
        }
    }

    private fun updateMeasureFromProgress() {
        if (totalMeasures > 0) {
            _currentMeasure.value = ((_progress.value * totalMeasures).toInt() + 1).coerceAtMost(totalMeasures)
        }
    }

    companion object {
        /** Stub 模式下进度更新间隔(毫秒)。 */
        private const val STUB_TICK_MS = 100L
    }
}
