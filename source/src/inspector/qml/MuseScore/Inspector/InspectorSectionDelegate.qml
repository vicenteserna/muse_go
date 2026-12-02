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
import "common"
import "general"
import "measures"
import "emptystaves"
import "notation"
import "text"
import "score"
import "parts"

UiComponentsQml.ExpandableBlank {
    id: root

    required property InspectorQml.AbstractInspectorModel sectionModel // Comes from inspectorListModel
    property var anchorItem: null

    signal ensureContentVisibleRequested(int invisibleContentHeight)

    property NavigationPanel navigationPanel: NavigationPanel {
        name: root.title
        direction: NavigationPanel.Vertical
        accessible.name: root.title
        enabled: root.enabled && root.visible
    }

    navigation.panel: root.navigationPanel
    navigation.row: 0

    title: root.sectionModel?.title ?? ""

    headerAccessory: contentItem?.headerAccessory

    contentItemComponent: {
        if (!root.sectionModel) {
            return undefined
        }

        switch (root.sectionModel.sectionType) {
        case InspectorQml.AbstractInspectorModel.SECTION_GENERAL: return generalSection
        case InspectorQml.AbstractInspectorModel.SECTION_MEASURES: return measuresSection
        case InspectorQml.AbstractInspectorModel.SECTION_EMPTY_STAVES: return emptyStavesSection
        case InspectorQml.AbstractInspectorModel.SECTION_TEXT: return textSection
        case InspectorQml.AbstractInspectorModel.SECTION_NOTATION:
            if ((sectionModel as InspectorQml.AbstractInspectorProxyModel).isMultiModel) {
                return notationMultiElementsSection
            } else {
                return notationSingleElementSection
            }
        case InspectorQml.AbstractInspectorModel.SECTION_SCORE_DISPLAY: return scoreSection
        case InspectorQml.AbstractInspectorModel.SECTION_SCORE_APPEARANCE: return scoreAppearanceSection
        case InspectorQml.AbstractInspectorModel.SECTION_PARTS: return partsSection
        }

        return undefined
    }

    Component {
        id: generalSection

        GeneralInspectorView {
            model: root.sectionModel as InspectorQml.GeneralSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigation.row + 1
            anchorItem: root.anchorItem

            onEnsureContentVisibleRequested: function(invisibleContentHeight) {
                root.ensureContentVisibleRequested(-invisibleContentHeight)
            }
        }
    }

    Component {
        id: measuresSection

        MeasuresInspectorView {
            model: root.sectionModel as InspectorQml.MeasuresSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigation.row + 1
            anchorItem: root.anchorItem

            onEnsureContentVisibleRequested: function(invisibleContentHeight) {
                root.ensureContentVisibleRequested(-invisibleContentHeight)
            }
        }
    }

    Component {
        id: emptyStavesSection

        EmptyStavesVisibilityInspectorView {
            model: root.sectionModel as InspectorQml.EmptyStavesVisibilitySettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigation.row + 1
            anchorItem: root.anchorItem

            onEnsureContentVisibleRequested: function(invisibleContentHeight) {
                root.ensureContentVisibleRequested(-invisibleContentHeight)
            }
        }
    }

    Component {
        id: textSection

        TextInspectorView {
            model: root.sectionModel as InspectorQml.TextSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigation.row + 1
            anchorItem: root.anchorItem

            onEnsureContentVisibleRequested: function(invisibleContentHeight) {
                root.ensureContentVisibleRequested(-invisibleContentHeight)
            }
        }
    }

    Component {
        id: notationMultiElementsSection

        NotationMultiElementView {
            model: root.sectionModel as InspectorQml.NotationSettingsProxyModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigation.row + 1
            anchorItem: root.anchorItem

            onEnsureContentVisibleRequested: function(invisibleContentHeight) {
                root.ensureContentVisibleRequested(-invisibleContentHeight)
            }
        }
    }

    Component {
        id: notationSingleElementSection

        NotationSingleElementView {
            model: root.sectionModel as InspectorQml.NotationSettingsProxyModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigation.row + 1
        }
    }

    Component {
        id: scoreSection

        ScoreDisplayInspectorView {
            model: root.sectionModel as InspectorQml.ScoreDisplaySettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigation.row + 1
        }
    }

    Component {
        id: scoreAppearanceSection

        ScoreAppearanceInspectorView {
            model: root.sectionModel as InspectorQml.ScoreAppearanceSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigation.row + 1
            anchorItem: root.anchorItem

            onEnsureContentVisibleRequested: function(invisibleContentHeight) {
                root.ensureContentVisibleRequested(-invisibleContentHeight)
            }
        }
    }

    Component {
        id: partsSection

        PartsSettings {
            model: root.sectionModel as InspectorQml.PartsSettingsModel
            navigationPanel: root.navigationPanel
            navigationRowStart: root.navigation.row + 1
            anchorItem: root.anchorItem

            onEnsureContentVisibleRequested: function(invisibleContentHeight) {
                root.ensureContentVisibleRequested(-invisibleContentHeight)
            }
        }
    }
}
