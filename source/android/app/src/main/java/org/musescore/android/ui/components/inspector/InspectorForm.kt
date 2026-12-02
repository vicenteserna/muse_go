// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - InspectorForm
 *
 * 对应桌面版 src/inspector/qml/MuseScore/Inspector/InspectorForm.qml。
 *
 * 根据 [ScoreEditViewModel.selectedElementType] 路由到对应的 Inspector 子面板。
 * 每个子面板独立 Composable,共享统一的 SectionHeader / PropertyRow 外观。
 */
package org.musescore.android.ui.components.inspector

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.musescore.android.ui.score.ElementType
import org.musescore.android.ui.score.ScoreEditViewModel

/** Inspector 区段标题(如"音符属性"、"外观"、"播放")。 */
@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

/** 单行属性(左侧标签 + 右侧值/控件)。 */
@Composable
fun PropertyRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit = {},
    editable: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 单行开关属性。 */
@Composable
fun PropertySwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Inspector 主容器。根据当前选中元素类型显示对应子面板。
 */
@Composable
fun InspectorForm(viewModel: ScoreEditViewModel) {
    val type = viewModel.selectedElementType.value
    val props = viewModel.elementProperties.value

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(
            text = type.label + " 属性",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(8.dp))

        when (type) {
            ElementType.NOTE -> NoteSettings(props)
            ElementType.REST -> RestSettings(props)
            ElementType.CHORD -> NoteSettings(props)
            ElementType.CLEF -> ClefSettings(props)
            ElementType.KEYSIG -> KeySignatureSettings(props)
            ElementType.TIMESIG -> TimeSignatureSettings(props)
            ElementType.BARLINE -> BarlineSettings(props)
            ElementType.MEASURE -> MeasureSettings(props)
            ElementType.STAFF -> StaffSettings(props)
            ElementType.SLUR -> SlurSettings(props)
            ElementType.TIE -> TieSettings(props)
            ElementType.GLISSANDO -> GlissandoSettings(props)
            ElementType.DYNAMIC -> DynamicSettings(props)
            ElementType.HAIRPIN -> HairpinSettings(props)
            ElementType.ARTICULATION -> ArticulationSettings(props)
            ElementType.FERMATA -> FermataSettings(props)
            ElementType.ORNAMENT -> OrnamentSettings(props)
            ElementType.TREMOLO -> TremoloSettings(props)
            ElementType.TEXT -> TextSettings(props)
            ElementType.LYRICS -> LyricsSettings(props)
            ElementType.CHORD_SYMBOL -> ChordSymbolSettings(props)
            ElementType.TEMPO -> TempoSettings(props)
            ElementType.MARKER -> MarkerSettings(props)
            ElementType.JUMP -> JumpSettings(props)
            ElementType.REPEAT -> RepeatSettings(props)
            ElementType.MEASURE_REPEAT -> MeasureRepeatSettings(props)
            ElementType.MMREST -> MMRestSettings(props)
            ElementType.ACCIDENTAL -> AccidentalSettings(props)
            ElementType.AMBITUS -> AmbitusSettings(props)
            ElementType.BEAM -> BeamSettings(props)
            ElementType.BEND -> BendSettings(props)
            ElementType.BRACKET -> BracketSettings(props)
            ElementType.EXPRESSION -> ExpressionSettings(props)
            ElementType.FRAME -> FrameSettings(props)
            ElementType.FRET_DIAGRAM -> FretDiagramSettings(props)
            ElementType.IMAGE -> ImageSettings(props)
            ElementType.INSTRUMENT_NAME -> InstrumentNameSettings(props)
            ElementType.LINE -> LineSettings(props)
            ElementType.MARK -> MarkSettings(props)
            ElementType.SECTION_BREAK -> SectionBreakSettings(props)
            ElementType.SPACER -> SpacerSettings(props)
            ElementType.STAFF_TYPE -> StaffTypeSettings(props)
            ElementType.STRING_TUNINGS -> StringTuningsSettings(props)
            ElementType.SYMBOL -> SymbolSettings(props)
            ElementType.TREMOLO_BAR -> TremoloBarSettings(props)
            ElementType.TUPLET -> TupletSettings(props)
            ElementType.VOICE -> VoiceSettings(props)
            else -> GeneralSettings(props)
        }
    }
}
