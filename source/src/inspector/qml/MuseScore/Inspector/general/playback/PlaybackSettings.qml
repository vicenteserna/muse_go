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
import "../../common"
import "internal"

Column {
    id: root

    required property InspectorQml.PlaybackProxyModel proxyModel

    property NavigationPanel navigationPanel: null
    property int navigationRowStart: 0

    width: parent.width
    spacing: 12

    Repeater {
        id: repeater

        readonly property var fullModel: [
            InspectorQml.AbstractInspectorModel.TYPE_NOTE,
            InspectorQml.AbstractInspectorModel.TYPE_ARPEGGIO,
            InspectorQml.AbstractInspectorModel.TYPE_FERMATA,
            InspectorQml.AbstractInspectorModel.TYPE_BREATH,
            InspectorQml.AbstractInspectorModel.TYPE_GLISSANDO,
            InspectorQml.AbstractInspectorModel.TYPE_GRADUAL_TEMPO_CHANGE,
        ]

        function getVisibleModel() {
            if (!root.proxyModel) {
                return []
            }
            var visibleModel = []
            for (let type of fullModel) {
                var currentItemModel = root.proxyModel.modelByType(type)
                if (Boolean(currentItemModel) && !currentItemModel.isEmpty) {
                    visibleModel.push({ itemModel: currentItemModel })
                }
            }
            return visibleModel
        }

        model: getVisibleModel()

        delegate: Column {
            id: itemColumn

            required property InspectorQml.AbstractInspectorModel itemModel
            required property int index

            readonly property int navigationRowStart: root.navigationRowStart + index * 1000

            width: parent.width
            spacing: root.spacing

            UiComponentsQml.SeparatorLine {
                anchors.margins: -12
                visible: itemColumn.index > 0
            }

            Loader {
                id: expandableLoader
                width: parent.width
                sourceComponent: {
                    switch (itemColumn.itemModel.modelType) {
                        case InspectorQml.AbstractInspectorModel.TYPE_NOTE: return noteSection
                        case InspectorQml.AbstractInspectorModel.TYPE_ARPEGGIO: return arpeggioSection
                        case InspectorQml.AbstractInspectorModel.TYPE_FERMATA: return fermataSection
                        case InspectorQml.AbstractInspectorModel.TYPE_BREATH: return breathSection
                        case InspectorQml.AbstractInspectorModel.TYPE_GLISSANDO: return glissandoSection
                        case InspectorQml.AbstractInspectorModel.TYPE_GRADUAL_TEMPO_CHANGE: return tempoChangeSection
                        default: return null
                    }
                }

                Component {
                    id: noteSection

                    NoteExpandableBlank {
                        model: itemColumn.itemModel as InspectorQml.NotePlaybackModel
                        navigation.panel: root.navigationPanel
                        navigation.row: itemColumn.navigationRowStart
                    }
                }

                Component {
                    id: arpeggioSection

                    ArpeggioExpandableBlank {
                        model: itemColumn.itemModel as InspectorQml.ArpeggioPlaybackModel
                        navigation.panel: root.navigationPanel
                        navigation.row: itemColumn.navigationRowStart
                    }
                }

                Component {
                    id: fermataSection

                    FermataExpandableBlank {
                        model: itemColumn.itemModel as InspectorQml.FermataPlaybackModel
                        navigation.panel: root.navigationPanel
                        navigation.row: itemColumn.navigationRowStart
                    }
                }

                Component {
                    id: breathSection

                    BreathExpandableBlank { 
                        model: itemColumn.itemModel as InspectorQml.BreathPlaybackModel
                        navigation.panel: root.navigationPanel
                        navigation.row: itemColumn.navigationRowStart
                    }
                }

                Component {
                    id: glissandoSection

                    GlissandoExpandableBlank {
                        model: itemColumn.itemModel as InspectorQml.GlissandoPlaybackModel
                        navigation.panel: root.navigationPanel
                        navigation.row: itemColumn.navigationRowStart
                    }
                }

                Component {
                    id: tempoChangeSection

                    GradualTempoChangeBlank {
                        model: itemColumn.itemModel as InspectorQml.GradualTempoChangePlaybackModel
                        navigation.panel: root.navigationPanel
                        navigation.row: itemColumn.navigationRowStart
                    }
                }
            }
        }
    }
}
