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
import QtQuick
import "qrc:/Muse/UiComponents" as UiComponentsQml
import Muse.UiComponents
import QtQuick.Layouts

import Muse.Ui
import MuseScore.Project

import "internal/Export"

UiComponentsQml.StyledDialogView {
    id: root

    title: qsTrc("project/export", "Export")

    readonly property bool compactLayout: Qt.platform.os === "android" && Screen.width < 900

    contentWidth: Qt.platform.os === "android" ? Math.max(320, Math.min(756, Screen.width - 48)) : 756
    contentHeight: compactLayout ? Math.min(760, Screen.height - 120) : 420
    margins: 24

    ExportDialogModel {
        id: exportModel
    }

    onNavigationActivateRequested: {
        exportScoresListView.focusOnFirst()
    }

    onClosed: {
        exportModel.updateExportInfo()
    }

    GridLayout {
        anchors.fill: parent
        columns: root.compactLayout ? 1 : 2
        columnSpacing: 2 * root.margins
        rowSpacing: root.compactLayout ? 18 : 0

        ColumnLayout {
            Layout.fillWidth: true
            Layout.fillHeight: !root.compactLayout
            Layout.preferredWidth: root.compactLayout ? parent.width : (parent.width - parent.columnSpacing) / 2
            Layout.preferredHeight: root.compactLayout ? 210 : -1
            spacing: 18

            UiComponentsQml.StyledTextLabel {
                text: qsTrc("project/export", "Select parts to export")
                font: ui.theme.bodyBoldFont
            }

            ExportScoresListView {
                id: exportScoresListView
                Layout.fillWidth: true
                Layout.fillHeight: true

                scoresModel: exportModel
                navigation.section: root.navigationSection
                navigation.order: 1
            }

            RowLayout {
                spacing: 12

                NavigationPanel {
                    id: leftButtonsNavPanel
                    name: "Export dialog left buttons"
                    section: root.navigationSection
                    order: 2
                    direction: NavigationPanel.Horizontal
                }

                UiComponentsQml.FlatButton {
                    Layout.fillWidth: true

                    text: qsTrc("project/export", "Select all")

                    navigation.name: "Select all"
                    navigation.panel: leftButtonsNavPanel
                    navigation.column: 1

                    onClicked: {
                        exportModel.setAllSelected(true)
                    }
                }

                UiComponentsQml.FlatButton {
                    Layout.fillWidth: true

                    text: qsTrc("project/export", "Clear selection")

                    navigation.name: "Clear selection"
                    navigation.panel: leftButtonsNavPanel
                    navigation.order: 2

                    onClicked: {
                        exportModel.setAllSelected(false)
                    }
                }
            }
        }

        ColumnLayout {
            Layout.fillWidth: true
            Layout.fillHeight: !root.compactLayout
            Layout.preferredWidth: root.compactLayout ? parent.width : parent.width / 2 - parent.columnSpacing / 2
            spacing: 18

            UiComponentsQml.StyledTextLabel {
                text: qsTrc("project/export", "Export settings")
                font: ui.theme.bodyBoldFont
            }

            ExportOptionsView {
                id: exportOptionsView

                Layout.fillHeight: !root.compactLayout
                Layout.fillWidth: true

                exportModel: exportModel
                navigation.section: root.navigationSection
                navigation.order: 3
            }

            RowLayout {
                Layout.alignment: Qt.AlignRight
                spacing: 12

                UiComponentsQml.ButtonBox {
                    Layout.fillWidth: true

                    buttons: [ ButtonBoxModel.Cancel ]

                    navigationPanel.section: root.navigationSection
                    navigationPanel.order: 4

                    UiComponentsQml.FlatButton {
                        text: qsTrc("project/export", "Export…")
                        buttonRole: ButtonBoxModel.AcceptRole
                        buttonId: ButtonBoxModel.Done
                        enabled: exportModel.selectionLength > 0 && exportOptionsView.isExportAvailable
                        accentButton: true

                        onClicked: {
                            if (exportModel.exportScores()) {
                                root.hide();
                            }
                        }
                    }

                    onStandardButtonClicked: function(buttonId) {
                        if (buttonId === ButtonBoxModel.Cancel) {
                            root.hide()
                        }
                    }
                }
            }
        }
    }
}
