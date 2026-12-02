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
import "qrc:/Muse/UiComponents" as UiComponentsQml
import Muse.UiComponents
import QtQuick.Controls

import Muse.Ui
import MuseScore.Project

Rectangle {
    id: root

    property alias scoresModel: listView.model
    property alias navigation: navPanel

    color: ui.theme.textFieldColor
    border.width: 1
    border.color: ui.theme.strokeColor

    function focusOnFirst() {
        listView.itemAtIndex(0).requestActiveFocus()
    }

    NavigationPanel {
        id: navPanel
        name: "ExportScoresListView"
        enabled: root.visible && root.enabled
        direction: NavigationPanel.Vertical
    }

    UiComponentsQml.StyledListView {
        id: listView

        anchors.fill: parent
        anchors.margins: root.border.width

        delegate: UiComponentsQml.ListItemBlank {
            id: delegateItem

            required property string title
            required property bool isMain
            required property bool isSelected
            required property int index

            height: Qt.platform.os === "android" ? 48 : implicitHeight

            mouseArea.hoverEnabled: false
            hoverHitColor: "transparent"

            function requestActiveFocus() {
                checkBox.navigation.requestActive()
            }

            onClicked: {
                root.scoresModel.setSelected(delegateItem.index, !delegateItem.isSelected)
            }

            UiComponentsQml.CheckBox {
                id: checkBox
                anchors.margins: 4
                anchors.verticalCenter: parent.verticalCenter
                anchors.left: parent.left
                anchors.right: parent.right

                text: delegateItem.isMain ? qsTrc("project/export", "Main score") : delegateItem.title
                font: delegateItem.isMain ? ui.theme.bodyBoldFont : ui.theme.bodyFont

                navigation.name: "ExportScoreCheckBox " + text
                navigation.panel: navPanel
                navigation.row: delegateItem.index

                checked: delegateItem.isSelected

                onClicked: {
                    root.scoresModel.setSelected(delegateItem.index, !checked)
                }
            }
        }
    }
}
