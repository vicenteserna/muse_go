// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - InspectorPanels
 *
 * 包含所有 Inspector 子面板 Composable 函数(40+ 个),对应桌面版
 * src/inspector/qml/MuseScore/Inspector/ 下的各 QML 面板。
 *
 * 由 InspectorForm.kt 根据当前选中元素类型(ElementType)路由调用,
 * 每个面板从 props map 读取属性值并通过 SectionHeader / PropertyRow 展示。
 * stub 模式下属性值为占位数据,后续接入 EngravingBridge 后可改为可编辑控件。
 */
package org.musescore.android.ui.components.inspector

import androidx.compose.runtime.Composable

/** 音符:音高/时值/声部/力度/符干/符头。 */
@Composable
fun NoteSettings(props: Map<String, String>) {
    SectionHeader("音符属性")
    PropertyRow("音高", props["pitch"] ?: "")
    PropertyRow("时值", props["duration"] ?: "")
    PropertyRow("声部", props["voice"] ?: "")
    PropertyRow("力度", props["velocity"] ?: "")
    PropertyRow("符干", props["stem"] ?: "")
    PropertyRow("符头", props["head"] ?: "")
}

/** 休止符:时值/声部。 */
@Composable
fun RestSettings(props: Map<String, String>) {
    SectionHeader("休止符")
    PropertyRow("时值", props["duration"] ?: "")
    PropertyRow("声部", props["voice"] ?: "")
    PropertyRow("可见性", props["visible"] ?: "可见")
}

/** 谱号:类型/乐器。 */
@Composable
fun ClefSettings(props: Map<String, String>) {
    SectionHeader("谱号")
    PropertyRow("类型", props["clef"] ?: "")
    PropertyRow("乐器", props["instrument"] ?: "")
    PropertyRow("位置", props["position"] ?: "")
}

/** 调号:调名/音乐会音高。 */
@Composable
fun KeySignatureSettings(props: Map<String, String>) {
    SectionHeader("调号")
    PropertyRow("调名", props["key"] ?: "")
    PropertyRow("音乐会音高", props["concert"] ?: "关闭")
    PropertyRow("升降号数", props["accidentals"] ?: "")
}

/** 拍号:分子/分母/类型。 */
@Composable
fun TimeSignatureSettings(props: Map<String, String>) {
    SectionHeader("拍号")
    PropertyRow("分子", props["numerator"] ?: "")
    PropertyRow("分母", props["denominator"] ?: "")
    PropertyRow("类型", props["type"] ?: "普通")
}

/** 小节线:样式/跨度/重复。 */
@Composable
fun BarlineSettings(props: Map<String, String>) {
    SectionHeader("小节线")
    PropertyRow("样式", props["style"] ?: "")
    PropertyRow("跨度", props["span"] ?: "")
    PropertyRow("重复", props["repeat"] ?: "无")
}

/** 小节:实际长度/是否不规则/拉伸。 */
@Composable
fun MeasureSettings(props: Map<String, String>) {
    SectionHeader("小节")
    PropertyRow("实际长度", props["actualLength"] ?: "")
    PropertyRow("不规则", props["irregular"] ?: "否")
    PropertyRow("拉伸", props["stretch"] ?: "1.0")
}

/** 员工:员工数/可见性/间距。 */
@Composable
fun StaffSettings(props: Map<String, String>) {
    SectionHeader("员工")
    PropertyRow("员工数", props["staffCount"] ?: "")
    PropertyRow("可见性", props["visible"] ?: "可见")
    PropertyRow("间距", props["spacing"] ?: "")
}

/** 连音线:方向/线型/粗细。 */
@Composable
fun SlurSettings(props: Map<String, String>) {
    SectionHeader("连音线")
    PropertyRow("方向", props["direction"] ?: "")
    PropertyRow("线型", props["lineType"] ?: "")
    PropertyRow("粗细", props["thickness"] ?: "")
}

/** 延音线:方向/线型。 */
@Composable
fun TieSettings(props: Map<String, String>) {
    SectionHeader("延音线")
    PropertyRow("方向", props["direction"] ?: "")
    PropertyRow("线型", props["lineType"] ?: "实线")
}

/** 滑音:类型/方向。 */
@Composable
fun GlissandoSettings(props: Map<String, String>) {
    SectionHeader("滑音")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("方向", props["direction"] ?: "")
    PropertyRow("线型", props["lineType"] ?: "")
}

/** 力度:类型/速度。 */
@Composable
fun DynamicSettings(props: Map<String, String>) {
    SectionHeader("力度")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("速度", props["velocity"] ?: "")
    PropertyRow("声部", props["voice"] ?: "")
}

/** 力度线:类型/动态范围。 */
@Composable
fun HairpinSettings(props: Map<String, String>) {
    SectionHeader("力度线")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("动态范围", props["range"] ?: "")
    PropertyRow("线型", props["lineType"] ?: "")
}

/** 发音记号:类型/方向/锚点。 */
@Composable
fun ArticulationSettings(props: Map<String, String>) {
    SectionHeader("发音记号")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("方向", props["direction"] ?: "")
    PropertyRow("锚点", props["anchor"] ?: "")
}

/** 延音记号:类型/时长。 */
@Composable
fun FermataSettings(props: Map<String, String>) {
    SectionHeader("延音记号")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("时长", props["duration"] ?: "")
    PropertyRow("方向", props["direction"] ?: "")
}

/** 装饰音:类型/方向。 */
@Composable
fun OrnamentSettings(props: Map<String, String>) {
    SectionHeader("装饰音")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("方向", props["direction"] ?: "")
    PropertyRow("锚点", props["anchor"] ?: "")
}

/** 颤音:类型/速度。 */
@Composable
fun TremoloSettings(props: Map<String, String>) {
    SectionHeader("颤音")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("速度", props["speed"] ?: "")
    PropertyRow("风格", props["style"] ?: "")
}

/** 文本:字体/字号/对齐/样式。 */
@Composable
fun TextSettings(props: Map<String, String>) {
    SectionHeader("文本")
    PropertyRow("字体", props["font"] ?: "")
    PropertyRow("字号", props["size"] ?: "")
    PropertyRow("对齐", props["align"] ?: "")
    PropertyRow("样式", props["style"] ?: "")
}

/** 歌词:音节/声部/诗句。 */
@Composable
fun LyricsSettings(props: Map<String, String>) {
    SectionHeader("歌词")
    PropertyRow("音节", props["syllable"] ?: "")
    PropertyRow("声部", props["voice"] ?: "")
    PropertyRow("诗句", props["verse"] ?: "")
}

/** 和弦符号:文本/乐器/解析。 */
@Composable
fun ChordSymbolSettings(props: Map<String, String>) {
    SectionHeader("和弦符号")
    PropertyRow("文本", props["text"] ?: "")
    PropertyRow("乐器", props["instrument"] ?: "")
    PropertyRow("解析", props["parse"] ?: "已解析")
}

/** 速度:BPM/文字/位置。 */
@Composable
fun TempoSettings(props: Map<String, String>) {
    SectionHeader("速度")
    PropertyRow("BPM", props["bpm"] ?: "")
    PropertyRow("文字", props["text"] ?: "")
    PropertyRow("位置", props["position"] ?: "")
}

/** 标记:类型/标签/位置。 */
@Composable
fun MarkerSettings(props: Map<String, String>) {
    SectionHeader("标记")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("标签", props["label"] ?: "")
    PropertyRow("位置", props["position"] ?: "")
}

/** 跳跃:类型/目标。 */
@Composable
fun JumpSettings(props: Map<String, String>) {
    SectionHeader("跳跃")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("目标", props["target"] ?: "")
    PropertyRow("播放直到", props["playUntil"] ?: "")
}

/** 重复:次数/范围。 */
@Composable
fun RepeatSettings(props: Map<String, String>) {
    SectionHeader("重复")
    PropertyRow("次数", props["count"] ?: "")
    PropertyRow("范围", props["range"] ?: "")
    PropertyRow("播放次数", props["playCount"] ?: "")
}

/** 小节重复:次数。 */
@Composable
fun MeasureRepeatSettings(props: Map<String, String>) {
    SectionHeader("小节重复")
    PropertyRow("次数", props["count"] ?: "")
    PropertyRow("起始小节", props["startMeasure"] ?: "")
    PropertyRow("结束小节", props["endMeasure"] ?: "")
}

/** 多小节休止:数量/样式。 */
@Composable
fun MMRestSettings(props: Map<String, String>) {
    SectionHeader("多小节休止")
    PropertyRow("数量", props["count"] ?: "")
    PropertyRow("样式", props["style"] ?: "")
    PropertyRow("可见性", props["visible"] ?: "可见")
}

/** 临时音:类型/括号。 */
@Composable
fun AccidentalSettings(props: Map<String, String>) {
    SectionHeader("临时音")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("括号", props["bracket"] ?: "无")
    PropertyRow("作用范围", props["scope"] ?: "")
}

/** 音域:类型/方向。 */
@Composable
fun AmbitusSettings(props: Map<String, String>) {
    SectionHeader("音域")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("方向", props["direction"] ?: "")
    PropertyRow("最低音", props["lowest"] ?: "")
}

/** 连音:模式/方向。 */
@Composable
fun BeamSettings(props: Map<String, String>) {
    SectionHeader("连音")
    PropertyRow("模式", props["mode"] ?: "")
    PropertyRow("方向", props["direction"] ?: "")
    PropertyRow("断点", props["break"] ?: "")
}

/** 弯音:类型/值。 */
@Composable
fun BendSettings(props: Map<String, String>) {
    SectionHeader("弯音")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("值", props["value"] ?: "")
    PropertyRow("弦号", props["string"] ?: "")
}

/** 括号:类型/跨度。 */
@Composable
fun BracketSettings(props: Map<String, String>) {
    SectionHeader("括号")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("跨度", props["span"] ?: "")
    PropertyRow("列范围", props["columnRange"] ?: "")
}

/** 表情:文本/字体。 */
@Composable
fun ExpressionSettings(props: Map<String, String>) {
    SectionHeader("表情")
    PropertyRow("文本", props["text"] ?: "")
    PropertyRow("字体", props["font"] ?: "")
    PropertyRow("对齐", props["align"] ?: "")
}

/** 框架:类型/尺寸。 */
@Composable
fun FrameSettings(props: Map<String, String>) {
    SectionHeader("框架")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("尺寸", props["size"] ?: "")
    PropertyRow("边框", props["border"] ?: "")
}

/** 指板图:弦数/品数。 */
@Composable
fun FretDiagramSettings(props: Map<String, String>) {
    SectionHeader("指板图")
    PropertyRow("弦数", props["strings"] ?: "")
    PropertyRow("品数", props["frets"] ?: "")
    PropertyRow("指法", props["fingering"] ?: "")
}

/** 图像:尺寸/对齐。 */
@Composable
fun ImageSettings(props: Map<String, String>) {
    SectionHeader("图像")
    PropertyRow("尺寸", props["size"] ?: "")
    PropertyRow("对齐", props["align"] ?: "")
    PropertyRow("锁定比例", props["aspectRatio"] ?: "是")
}

/** 乐器名:长名/短名。 */
@Composable
fun InstrumentNameSettings(props: Map<String, String>) {
    SectionHeader("乐器名")
    PropertyRow("长名", props["longName"] ?: "")
    PropertyRow("短名", props["shortName"] ?: "")
    PropertyRow("位置", props["position"] ?: "")
}

/** 线条:类型/粗细。 */
@Composable
fun LineSettings(props: Map<String, String>) {
    SectionHeader("线条")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("粗细", props["thickness"] ?: "")
    PropertyRow("颜色", props["color"] ?: "")
}

/** 标记点:类型/位置。 */
@Composable
fun MarkSettings(props: Map<String, String>) {
    SectionHeader("标记点")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("位置", props["position"] ?: "")
    PropertyRow("颜色", props["color"] ?: "")
}

/** 段落分隔:暂停/长度。 */
@Composable
fun SectionBreakSettings(props: Map<String, String>) {
    SectionHeader("段落分隔")
    PropertyRow("暂停", props["pause"] ?: "")
    PropertyRow("长度", props["length"] ?: "")
    PropertyRow("是否分页", props["pageBreak"] ?: "否")
}

/** 间隔:类型/高度。 */
@Composable
fun SpacerSettings(props: Map<String, String>) {
    SectionHeader("间隔")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("高度", props["height"] ?: "")
    PropertyRow("位置", props["position"] ?: "")
}

/** 员工类型:类型/线数。 */
@Composable
fun StaffTypeSettings(props: Map<String, String>) {
    SectionHeader("员工类型")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("线数", props["lines"] ?: "")
    PropertyRow("可见性", props["visible"] ?: "可见")
}

/** 弦调:弦数/调弦。 */
@Composable
fun StringTuningsSettings(props: Map<String, String>) {
    SectionHeader("弦调")
    PropertyRow("弦数", props["stringCount"] ?: "")
    PropertyRow("调弦", props["tuning"] ?: "")
    PropertyRow("乐器", props["instrument"] ?: "")
}

/** 符号:类型/位置。 */
@Composable
fun SymbolSettings(props: Map<String, String>) {
    SectionHeader("符号")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("位置", props["position"] ?: "")
    PropertyRow("缩放", props["scale"] ?: "")
}

/** 颤音杆:类型/范围。 */
@Composable
fun TremoloBarSettings(props: Map<String, String>) {
    SectionHeader("颤音杆")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("范围", props["range"] ?: "")
    PropertyRow("速度", props["speed"] ?: "")
}

/** 连音:比例/数字。 */
@Composable
fun TupletSettings(props: Map<String, String>) {
    SectionHeader("连音")
    PropertyRow("比例", props["ratio"] ?: "")
    PropertyRow("数字", props["number"] ?: "")
    PropertyRow("括号", props["bracket"] ?: "自动")
}

/** 声部:数量/方向。 */
@Composable
fun VoiceSettings(props: Map<String, String>) {
    SectionHeader("声部")
    PropertyRow("数量", props["count"] ?: "")
    PropertyRow("方向", props["direction"] ?: "")
    PropertyRow("颜色", props["color"] ?: "")
}

/** 通用(默认):类型。 */
@Composable
fun GeneralSettings(props: Map<String, String>) {
    SectionHeader("通用属性")
    PropertyRow("类型", props["type"] ?: "")
    PropertyRow("元素 ID", props["id"] ?: "")
    PropertyRow("可见性", props["visible"] ?: "可见")
    PropertyRow("状态", props["state"] ?: "已选中")
}
