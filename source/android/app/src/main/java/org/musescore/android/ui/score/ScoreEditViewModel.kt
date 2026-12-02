// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - ScoreEditViewModel
 *
 * 集中管理谱面编辑状态,桥接 EngravingBridge(native 调用)与 UI 层。
 * 桌面版的 EditState/ScoreViewState/NotationViewEditMode 在 Android 端
 * 由本类统一承载。stub 模式下使用 mock 数据。
 */
package org.musescore.android.ui.score

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.musescore.android.EngravingBridge

/**
 * 编辑模式 —— 对应桌面版 NotationViewEditMode。
 */
enum class EditMode {
    /** 浏览/选择模式(默认)。 */
    SELECT,

    /** 音符输入模式(N 键)。 */
    NOTE_INPUT,

    /** 实时 MIDI 输入模式。 */
    REALTIME_MIDI,

    /** 实时节拍输入模式。 */
    REALTIME_AUTO,

    /** 歌词输入模式。 */
    LYRICS,
}

/**
 * 视图模式 —— 对应桌面版 NotationViewMode。
 */
enum class ViewMode(val label: String) {
    PAGE("页面"),
    HORIZONTAL("连播(横向)"),
    SINGLE("单行"),
    CONTINUOUS("连续"),
}

/**
 * 时值(音符长度)—— 对应 engraving::TDuration。
 */
enum class NoteDuration(val label: String, val dots: Int = 0) {
    LONGA("长音符(2倍全音符)"),
    BREVE("倍全音符"),
    WHOLE("全音符"),
    HALF("二分音符"),
    QUARTER("四分音符"),
    EIGHTH("八分音符"),
    SIXTEENTH("十六分音符"),
    THIRTYSECOND("三十二分音符"),
    SIXTYFOURTH("六十四分音符"),
}

/**
 * 元素类型(用于 Inspector 路由)—— 对应 engraving::ElementType。
 */
enum class ElementType(val label: String) {
    NOTE("音符"),
    REST("休止符"),
    CHORD("和弦"),
    CLEF("谱号"),
    KEYSIG("调号"),
    TIMESIG("拍号"),
    BARLINE("小节线"),
    MEASURE("小节"),
    STAFF("员工"),
    SLUR("连音线"),
    TIE("延音线"),
    GLISSANDO("滑音"),
    DYNAMIC("力度"),
    HAIRPIN("力度线"),
    ARTICULATION("发音记号"),
    FERMATA("延音记号"),
    ORNAMENT("装饰音"),
    TREMOLO("颤音"),
    TEXT("文本"),
    LYRICS("歌词"),
    CHORD_SYMBOL("和弦符号"),
    TEMPO("速度"),
    MARKER("标记"),
    JUMP("跳跃"),
    REPEAT("重复记号"),
    MEASURE_REPEAT("小节重复"),
    MMREST("多小节休止"),
    ACCIDENTAL("临时音"),
    AMBITUS("音域"),
    BARLINE_SETTINGS("小节线设置"),
    BEAM("连音"),
    BEND("弯音"),
    BRACKET("括号"),
    EXPRESSION("表情"),
    FRAME("框架"),
    FRET_DIAGRAM("指板图"),
    IMAGE("图像"),
    INSTRUMENT_NAME("乐器名"),
    LINE("线条"),
    MARK("标记点"),
    SECTION_BREAK("段落分隔"),
    SPACER("间隔"),
    STAFF_TYPE("员工类型"),
    STRING_TUNINGS("弦调"),
    SYMBOL("符号"),
    TREMOLO_BAR("颤音杆"),
    TUPLET("连音"),
    VOICE("声部"),
    UNKNOWN("未知"),
}

/**
 * 谱面编辑状态 ViewModel。
 *
 * 集中管理:
 *  - [editMode] 编辑模式(选择/音符输入/实时/MIDI)
 *  - [viewMode] 视图模式(页面/连播/单行/连续)
 *  - [selectedElementType] 当前选中元素类型(决定 Inspector 路由)
 *  - [currentVoice] 当前声部(1-4)
 *  - [currentDuration] 当前输入时值
 *  - [currentAccidental] 当前临时音(升/降/还原)
 *  - [concertPitch] 音乐会音高开关
 *  - [canUndo]/[canRedo] 撤销重做可用性
 *  - [undoStack]/[redoStack] 撤销重做历史栈
 *  - [timelineMeasures] 时间轴小节列表
 *  - [selectionFilter] 选择过滤器(元素类型开关)
 *  - [mixerChannels] 混音器通道列表
 */
class ScoreEditViewModel : ViewModel() {

    // ===== 编辑模式 =====
    private val _editMode = MutableStateFlow(EditMode.SELECT)
    val editMode: StateFlow<EditMode> = _editMode.asStateFlow()

    // ===== 视图模式 =====
    private val _viewMode = MutableStateFlow(ViewMode.PAGE)
    val viewMode: StateFlow<ViewMode> = _viewMode.asStateFlow()

    // ===== 选中元素 =====
    private val _selectedElementType = MutableStateFlow(ElementType.NOTE)
    val selectedElementType: StateFlow<ElementType> = _selectedElementType.asStateFlow()

    // ===== 声部(0-indexed: 0-3) =====
    private val _currentVoice = MutableStateFlow(0)
    val currentVoice: StateFlow<Int> = _currentVoice.asStateFlow()

    // ===== 当前时值 =====
    private val _currentDuration = MutableStateFlow(NoteDuration.QUARTER)
    val currentDuration: StateFlow<NoteDuration> = _currentDuration.asStateFlow()

    // ===== 当前临时音 =====
    private val _currentAccidental = MutableStateFlow(0) // -2=bb, -1=b, 0=无, 1=#, 2=##
    val currentAccidental: StateFlow<Int> = _currentAccidental.asStateFlow()

    // ===== 音乐会音高 =====
    private val _concertPitch = MutableStateFlow(false)
    val concertPitch: StateFlow<Boolean> = _concertPitch.asStateFlow()

    // ===== 撤销重做 =====
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _undoStack = MutableStateFlow<List<String>>(emptyList())
    val undoStack: StateFlow<List<String>> = _undoStack.asStateFlow()

    private val _redoStack = MutableStateFlow<List<String>>(emptyList())
    val redoStack: StateFlow<List<String>> = _redoStack.asStateFlow()

    // ===== 时间轴 =====
    private val _timelineMeasures = MutableStateFlow<List<TimelineMeasure>>(emptyList())
    val timelineMeasures: StateFlow<List<TimelineMeasure>> = _timelineMeasures.asStateFlow()

    // ===== 选择过滤器(元素类型 → 是否启用) =====
    private val _selectionFilter = MutableStateFlow<Map<ElementType, Boolean>>(emptyMap())
    val selectionFilter: StateFlow<Map<ElementType, Boolean>> = _selectionFilter.asStateFlow()

    // ===== 混音器通道 =====
    private val _mixerChannels = MutableStateFlow<List<MixerChannel>>(emptyList())
    val mixerChannels: StateFlow<List<MixerChannel>> = _mixerChannels.asStateFlow()

    // ===== 元素属性(stub 数据,实际由 EngravingBridge 加载) =====
    private val _elementProperties = MutableStateFlow<Map<String, String>>(emptyMap())
    val elementProperties: StateFlow<Map<String, String>> = _elementProperties.asStateFlow()

    // 初始化 stub 数据
    init {
        initStubData()
    }

    private fun initStubData() {
        // 时间轴 stub:32 个小节
        _timelineMeasures.value = (1..32).map { i ->
            TimelineMeasure(
                index = i,
                label = "小节 $i",
                tempo = 120,
                timeSignature = "4/4",
                keySignature = "C major",
            )
        }

        // 混音器 stub:与 stub parts 对应
        _mixerChannels.value = listOf(
            MixerChannel(0, "Piano", program = 0, volume = 80, pan = 0, mute = false, solo = false),
            MixerChannel(1, "Violin", program = 40, volume = 75, pan = -30, mute = false, solo = false),
            MixerChannel(2, "Violoncello", program = 42, volume = 75, pan = 30, mute = false, solo = false),
            MixerChannel(3, "Flute", program = 73, volume = 78, pan = 0, mute = false, solo = false),
        )

        // 选择过滤器默认全部启用
        _selectionFilter.value = ElementType.values().associateWith { true }

        // 选中元素的属性 stub
        _elementProperties.value = mapOf(
            "pitch" to "C5",
            "duration" to "四分音符",
            "voice" to "1",
            "velocity" to "80",
            "tuning" to "0",
            "stem" to "自动",
            "head" to "默认",
        )

        // 撤销栈 stub
        _undoStack.value = listOf("添加音符", "删除小节", "更改调号")
        _canUndo.value = true
        _redoStack.value = listOf("恢复调号")
        _canRedo.value = true
    }

    // ===== 编辑模式操作 =====
    fun setEditMode(mode: EditMode) { _editMode.value = mode }
    fun toggleNoteInput() {
        _editMode.value = if (_editMode.value == EditMode.NOTE_INPUT) EditMode.SELECT else EditMode.NOTE_INPUT
    }

    // ===== 视图模式 =====
    fun setViewMode(mode: ViewMode) { _viewMode.value = mode }

    // ===== 声部 =====
    fun setVoice(voice: Int) { _currentVoice.value = voice.coerceIn(0, 3) }

    // ===== 时值 =====
    fun setDuration(d: NoteDuration) { _currentDuration.value = d }

    // ===== 临时音 =====
    fun setAccidental(a: Int) { _currentAccidental.value = a.coerceIn(-2, 2) }

    // ===== 音乐会音高 =====
    fun toggleConcertPitch() { _concertPitch.value = !_concertPitch.value }

    // ===== 选中元素 =====
    fun selectElement(type: ElementType) {
        _selectedElementType.value = type
        // 更新 stub 属性
        _elementProperties.value = when (type) {
            ElementType.NOTE -> mapOf("pitch" to "C5", "duration" to "四分音符", "voice" to "1", "velocity" to "80")
            ElementType.REST -> mapOf("duration" to "四分音符", "voice" to "1")
            ElementType.CLEF -> mapOf("clef" to "高音谱号", "instrument" to "Piano")
            ElementType.KEYSIG -> mapOf("key" to "C major", "concert" to "false")
            ElementType.TIMESIG -> mapOf("numerator" to "4", "denominator" to "4")
            ElementType.BARLINE -> mapOf("style" to "普通", "span" to "1")
            ElementType.DYNAMIC -> mapOf("type" to "mf", "velocity" to "70")
            ElementType.SLUR -> mapOf("direction" to "向下", "lineType" to "实线")
            ElementType.TEMPO -> mapOf("bpm" to "120", "text" to "Allegro")
            ElementType.LYRICS -> mapOf("syllable" to "A-", "verse" to "1")
            ElementType.CHORD_SYMBOL -> mapOf("text" to "Cmaj7", "instrument" to "Piano")
            else -> mapOf("type" to type.label)
        }
    }

    // ===== 撤销重做 =====
    fun undo() {
        val stack = _undoStack.value.toMutableList()
        if (stack.isEmpty()) return
        val action = stack.removeLast()
        _undoStack.value = stack
        _redoStack.value = _redoStack.value + action
        _canUndo.value = stack.isNotEmpty()
        _canRedo.value = true
        // TODO: 调用 EngravingBridge.undo()
    }

    fun redo() {
        val stack = _redoStack.value.toMutableList()
        if (stack.isEmpty()) return
        val action = stack.removeLast()
        _redoStack.value = stack
        _undoStack.value = _undoStack.value + action
        _canRedo.value = stack.isNotEmpty()
        _canUndo.value = true
        // TODO: 调用 EngravingBridge.redo()
    }

    fun pushUndoAction(action: String) {
        _undoStack.value = _undoStack.value + action
        _redoStack.value = emptyList()
        _canUndo.value = true
        _canRedo.value = false
    }

    // ===== 选择过滤器 =====
    fun toggleSelectionFilter(type: ElementType) {
        val current = _selectionFilter.value.toMutableMap()
        current[type] = !(current[type] ?: true)
        _selectionFilter.value = current
    }

    // ===== 混音器 =====
    fun setMixerVolume(channelId: Int, volume: Int) {
        _mixerChannels.value = _mixerChannels.value.map {
            if (it.id == channelId) it.copy(volume = volume) else it
        }
    }
    fun setMixerPan(channelId: Int, pan: Int) {
        _mixerChannels.value = _mixerChannels.value.map {
            if (it.id == channelId) it.copy(pan = pan) else it
        }
    }
    fun toggleMixerMute(channelId: Int) {
        _mixerChannels.value = _mixerChannels.value.map {
            if (it.id == channelId) it.copy(mute = !it.mute) else it
        }
    }
    fun toggleMixerSolo(channelId: Int) {
        _mixerChannels.value = _mixerChannels.value.map {
            if (it.id == channelId) it.copy(solo = !it.solo) else it.copy(solo = false)
        }
    }
}

/** 时间轴单个小节。 */
data class TimelineMeasure(
    val index: Int,
    val label: String,
    val tempo: Int,
    val timeSignature: String,
    val keySignature: String,
)

/** 混音器单通道。 */
data class MixerChannel(
    val id: Int,
    val name: String,
    val program: Int,
    val volume: Int,
    val pan: Int,
    val mute: Boolean,
    val solo: Boolean,
)
