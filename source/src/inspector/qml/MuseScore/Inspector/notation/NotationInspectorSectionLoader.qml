/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * MuseScore Studio
 * Music Composition & Notation
 *
 * Copyright (C) 2021 MuseScore Limited and others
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
pragma ComponentBehavior: Bound   

import QtQuick

import Muse.Ui
import "qrc:/Muse/UiComponents" as UiComponentsQml
import Muse.UiComponents
import "qrc:/MuseScore/Inspector" as InspectorQml
import "../common"
import "notes"
import "fermatas"
import "tempos"
import "barlines"
import "sectionbreaks"
import "markers"
import "jumps"
import "keysignatures"
import "accidentals"
import "fretdiagrams"
import "spacers"
import "clefs"
import "lines"
import "stafftype"
import "frames"
import "articulations"
import "ornaments"
import "ambituses"
import "images"
import "chordsymbols"
import "brackets"
import "timesignatures"
import "bends"
import "tremolobars"
import "mmrests"
import "tremolos"
import "measurerepeats"
import "tuplets"
import "instrumentname"
import "lyrics"
import "rests"
import "dynamics"
import "expressions"
import "stringtunings"
import "symbols"
import "playcounttext"

Loader {
    id: root

    property InspectorQml.AbstractInspectorModel model: null

    property NavigationPanel navigationPanel: null
    property int navigationRowStart: 0

    readonly property string viewObjectName: root.item ? root.item.objectName : ""

    function forceFocusIn() {
        root.item.focusOnFirst()
    }

    QtObject {
        id: prv

        function componentByType(type) {
            switch (type) {
            case InspectorQml.AbstractInspectorModel.TYPE_NOTE: return noteComp
            case InspectorQml.AbstractInspectorModel.TYPE_BEAM: return noteComp
            case InspectorQml.AbstractInspectorModel.TYPE_NOTEHEAD: return noteComp
            case InspectorQml.AbstractInspectorModel.TYPE_STEM: return noteComp
            case InspectorQml.AbstractInspectorModel.TYPE_HOOK: return noteComp
            case InspectorQml.AbstractInspectorModel.TYPE_FERMATA: return fermataComp
            case InspectorQml.AbstractInspectorModel.TYPE_GLISSANDO: return glissandoComp
            case InspectorQml.AbstractInspectorModel.TYPE_VIBRATO: return vibratoComp
            case InspectorQml.AbstractInspectorModel.TYPE_SLUR:
            case InspectorQml.AbstractInspectorModel.TYPE_TIE:
            case InspectorQml.AbstractInspectorModel.TYPE_LAISSEZ_VIB:
            case InspectorQml.AbstractInspectorModel.TYPE_PARTIAL_TIE:
            case InspectorQml.AbstractInspectorModel.TYPE_HAMMER_ON_PULL_OFF: return slurAndTieComp
            case InspectorQml.AbstractInspectorModel.TYPE_TEMPO: return tempoComp
            case InspectorQml.AbstractInspectorModel.TYPE_A_TEMPO: return aTempoComp
            case InspectorQml.AbstractInspectorModel.TYPE_TEMPO_PRIMO: return tempoPrimoComp
            case InspectorQml.AbstractInspectorModel.TYPE_BARLINE: return barlineComp
            case InspectorQml.AbstractInspectorModel.TYPE_SECTIONBREAK: return sectionBreakComp
            case InspectorQml.AbstractInspectorModel.TYPE_MARKER: return markerComp
            case InspectorQml.AbstractInspectorModel.TYPE_JUMP: return jumpComp
            case InspectorQml.AbstractInspectorModel.TYPE_KEYSIGNATURE: return keySignatureComp
            case InspectorQml.AbstractInspectorModel.TYPE_ACCIDENTAL: return accidentalComp
            case InspectorQml.AbstractInspectorModel.TYPE_FRET_DIAGRAM: return fretDiagramComp
            case InspectorQml.AbstractInspectorModel.TYPE_SPACER: return spacerComp
            case InspectorQml.AbstractInspectorModel.TYPE_CLEF: return clefComp
            case InspectorQml.AbstractInspectorModel.TYPE_HAIRPIN:
            case InspectorQml.AbstractInspectorModel.TYPE_CRESCENDO:
            case InspectorQml.AbstractInspectorModel.TYPE_DIMINUENDO: return hairpinLineComp
            case InspectorQml.AbstractInspectorModel.TYPE_PEDAL:
            case InspectorQml.AbstractInspectorModel.TYPE_OTTAVA:
            case InspectorQml.AbstractInspectorModel.TYPE_PALM_MUTE:
            case InspectorQml.AbstractInspectorModel.TYPE_LET_RING:
            case InspectorQml.AbstractInspectorModel.TYPE_VOLTA:
            case InspectorQml.AbstractInspectorModel.TYPE_NOTELINE:
            case InspectorQml.AbstractInspectorModel.TYPE_TEXT_LINE: return lineComp
            case InspectorQml.AbstractInspectorModel.TYPE_GRADUAL_TEMPO_CHANGE: return gradualTempoChangeComp
            case InspectorQml.AbstractInspectorModel.TYPE_STAFF_TYPE_CHANGES: return staffTypeComp
            case InspectorQml.AbstractInspectorModel.TYPE_TEXT_FRAME: return textFrameComp
            case InspectorQml.AbstractInspectorModel.TYPE_VERTICAL_FRAME: return verticalFrameComp
            case InspectorQml.AbstractInspectorModel.TYPE_HORIZONTAL_FRAME: return horizontalFrameComp
            case InspectorQml.AbstractInspectorModel.TYPE_FRET_FRAME: return fretFrameComp
            case InspectorQml.AbstractInspectorModel.TYPE_ARTICULATION: return articulationComp
            case InspectorQml.AbstractInspectorModel.TYPE_TAPPING: return articulationComp
            case InspectorQml.AbstractInspectorModel.TYPE_ORNAMENT: return ornamentComp
            case InspectorQml.AbstractInspectorModel.TYPE_AMBITUS: return ambitusComp
            case InspectorQml.AbstractInspectorModel.TYPE_IMAGE: return imageComp
            case InspectorQml.AbstractInspectorModel.TYPE_CHORD_SYMBOL: return chordSymbolComp
            case InspectorQml.AbstractInspectorModel.TYPE_BRACKET: return bracketComp
            case InspectorQml.AbstractInspectorModel.TYPE_TIME_SIGNATURE: return timeSignatureComp
            case InspectorQml.AbstractInspectorModel.TYPE_MMREST: return mmRestComp
            case InspectorQml.AbstractInspectorModel.TYPE_BEND: return bendComp
            case InspectorQml.AbstractInspectorModel.TYPE_TREMOLOBAR: return tremoloBarComp
            case InspectorQml.AbstractInspectorModel.TYPE_TREMOLO: return tremoloComp
            case InspectorQml.AbstractInspectorModel.TYPE_MEASURE_REPEAT: return measureRepeatComp
            case InspectorQml.AbstractInspectorModel.TYPE_TUPLET: return tupletComp
            case InspectorQml.AbstractInspectorModel.TYPE_INSTRUMENT_NAME: return instrumentNameComp
            case InspectorQml.AbstractInspectorModel.TYPE_LYRICS: return lyricsComp
            case InspectorQml.AbstractInspectorModel.TYPE_LYRICS_LINE: return lyricsLineComp
            case InspectorQml.AbstractInspectorModel.TYPE_PARTIAL_LYRICS_LINE: return lyricsLineComp
            case InspectorQml.AbstractInspectorModel.TYPE_REST: return restComp
            case InspectorQml.AbstractInspectorModel.TYPE_REST_BEAM: return restComp
            case InspectorQml.AbstractInspectorModel.TYPE_DYNAMIC: return dynamicComp
            case InspectorQml.AbstractInspectorModel.TYPE_EXPRESSION: return expressionComp
            case InspectorQml.AbstractInspectorModel.TYPE_STRING_TUNINGS: return stringTuningsComp
            case InspectorQml.AbstractInspectorModel.TYPE_SYMBOL: return symbolComp
            case InspectorQml.AbstractInspectorModel.TYPE_PLAY_COUNT_TEXT: return playCountTextComp
            case InspectorQml.AbstractInspectorModel.TYPE_CHORD_BRACKET: return arpeggioComp
            }

            return null
        }
    }

    sourceComponent: root.model ? prv.componentByType(root.model.modelType) : null

    Component {
        id: noteComp
        NoteSettings { 
            model: root.model as InspectorQml.NoteSettingsProxyModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: fermataComp
        FermataSettings { 
            model: root.model as InspectorQml.FermataSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: glissandoComp
        GlissandoSettings { 
            model: root.model as InspectorQml.GlissandoSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: vibratoComp
        VibratoSettings { 
            model: root.model as InspectorQml.VibratoSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: slurAndTieComp
        SlurAndTieSettings { 
            model: root.model as InspectorQml.SlurAndTieSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: tempoComp
        TempoSettings { 
            model: root.model as InspectorQml.TempoSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: aTempoComp
        TempoRestorePreviousSettings {  
            model: root.model as InspectorQml.TempoSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: tempoPrimoComp
        TempoRestorePreviousSettings {  
            model: root.model as InspectorQml.TempoSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: barlineComp
        BarlineSettings { 
            model: root.model as InspectorQml.BarlineSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: sectionBreakComp
        SectionBreakSettings { 
            model: root.model as InspectorQml.SectionBreakSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: markerComp
        MarkerSettings { 
            model: root.model as InspectorQml.MarkerSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: jumpComp
        JumpSettings { 
            model: root.model as InspectorQml.JumpSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: keySignatureComp
        KeySignatureSettings { 
            model: root.model as InspectorQml.KeySignatureSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: accidentalComp
        AccidentalSettings { 
            model: root.model as InspectorQml.AccidentalSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: fretDiagramComp
        FretDiagramSettings { 
            model: root.model as InspectorQml.FretDiagramSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: spacerComp
        SpacerSettings { 
            model: root.model as InspectorQml.SpacerSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: clefComp
        ClefSettings { 
            model: root.model as InspectorQml.ClefSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: lineComp
        LineSettings { 
            model: root.model as InspectorQml.TextLineSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: hairpinLineComp
        HairpinLineSettings { 
            model: root.model as InspectorQml.HairpinLineSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: gradualTempoChangeComp
        GradualTempoChangeSettings {    
            model: root.model as InspectorQml.GradualTempoChangeSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: staffTypeComp
        StaffTypeSettings { 
            model: root.model as InspectorQml.StaffTypeSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: textFrameComp
        TextFrameSettings { 
            model: root.model as InspectorQml.TextFrameSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: verticalFrameComp
        VerticalFrameSettings { 
            model: root.model as InspectorQml.VerticalFrameSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: horizontalFrameComp
        HorizontalFrameSettings { 
            model: root.model as InspectorQml.HorizontalFrameSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: fretFrameComp
        FretFrameSettings { 
            model: root.model as InspectorQml.FretFrameSettingsProxyModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: articulationComp
        ArticulationSettings {  
            model: root.model as InspectorQml.ArticulationSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: ornamentComp
        OrnamentSettings {  
            model: root.model as InspectorQml.OrnamentSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: ambitusComp
        AmbitusSettings { 
            model: root.model as InspectorQml.AmbitusSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: imageComp
        ImageSettings { 
            model: root.model as InspectorQml.ImageSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: chordSymbolComp
        ChordSymbolSettings { 
            model: root.model as InspectorQml.ChordSymbolSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: bracketComp
        BracketSettings {   
            model: root.model as InspectorQml.BracketSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: timeSignatureComp
        TimeSignatureSettings { 
            model: root.model as InspectorQml.TimeSignatureSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: mmRestComp
        MMRestSettings { 
            model: root.model as InspectorQml.MMRestSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: bendComp
        BendSettings { 
            model: root.model as InspectorQml.BendSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: tremoloBarComp
        TremoloBarSettings { 
            model: root.model as InspectorQml.TremoloBarSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: tremoloComp
        TremoloSettings { 
            model: root.model as InspectorQml.TremoloSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: measureRepeatComp
        MeasureRepeatSettings { 
            model: root.model as InspectorQml.MeasureRepeatSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: tupletComp
        TupletSettings { 
            model: root.model as InspectorQml.TupletSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: instrumentNameComp
        InstrumentNameSettings { 
            model: root.model as InspectorQml.InstrumentNameSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: lyricsComp
        LyricsSettings { 
            model: root.model as InspectorQml.LyricsSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: lyricsLineComp
        LyricsLineSettings {
            model: root.model as InspectorQml.LyricsLineSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: restComp
        RestSettings { 
            model: root.model as InspectorQml.RestSettingsProxyModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: dynamicComp
        DynamicsSettings { 
            model: root.model as InspectorQml.DynamicsSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: expressionComp
        ExpressionSettings { 
            model: root.model as InspectorQml.ExpressionSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: stringTuningsComp
        StringTuningsSettings { 
            model: root.model as InspectorQml.StringTuningsSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: symbolComp
        SymbolSettings {    
            model: root.model as InspectorQml.SymbolSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: playCountTextComp
        PlayCountSettings { 
            model: root.model as InspectorQml.PlayCountTextSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }

    Component {
        id: arpeggioComp
        ChordBracketSettings {
            model: root.model as InspectorQml.ChordBracketSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigationRowStart
        }
    }
}
