/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * MuseScore Studio
 * Music Composition & Notation
 *
 * Copyright (C) 2021 MuseScore Limited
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
import QtQuick 2.15

import Muse.UiComponents 1.0

BaseSection {
    id: root

    title: qsTrc("appshell/preferences", "Appearance")

    property alias allFonts: selectFontControl.model

    property alias currentFontIndex: selectFontControl.currentIndex
    property alias bodyTextSize: bodyTextSizeControl.currentValue
    property alias uiScaleFactor: uiScaleControl.currentValue

    //! NOTE: UI scale factor changes are applied immediately at runtime via
    //! QHighDpiScaling::setGlobalFactor() (see AppearancePreferencesModel::setUiScaleFactor).
    //! However, some cached resources (font metrics, textures) may not update
    //! perfectly, so we still suggest a restart for a clean re-init.
    //! The setting is also persisted to settings, so the new value will be
    //! picked up on the next launch via QT_SCALE_FACTOR env var in main.cpp.
    property bool isNeedRestart: false

    signal fontChangeRequested(var newFontIndex)
    signal bodyTextSizeChangeRequested(var newBodyTextSize)
    signal uiScaleFactorChangeRequested(var newUiScaleFactor)

    //! NOTE: Emitted when the user clicks "Restart Now". The parent page
    //!       connects this to AppearancePreferencesModel::restartApplication().
    signal restartRequested()

    ComboBoxWithTitle {
        id: selectFontControl

        title: qsTrc("appshell/preferences", "Font face:")
        columnWidth: root.columnWidth

        navigation.name: "FontFaceBox"
        navigation.panel: root.navigation
        navigation.row: 1

        onValueEdited: function(newIndex, newValue) {
            root.fontChangeRequested(newIndex)
        }
    }

    IncrementalPropertyControlWithTitle {
        id: bodyTextSizeControl

        title: qsTrc("appshell/preferences", "Body text size:")
        columnWidth: root.columnWidth
        control.width: 112

        minValue: 10
        maxValue: 18

        //: Abbreviation of "points", used to specify a font size
        measureUnitsSymbol: qsTrc("global", "pt")

        navigation.name: "BodyTextControl"
        navigation.panel: root.navigation
        navigation.row: 2

        onValueEdited: function(newValue) {
            root.bodyTextSizeChangeRequested(newValue)
        }
    }

    IncrementalPropertyControlWithTitle {
        id: uiScaleControl

        title: qsTrc("appshell/preferences", "UI scale:")
        columnWidth: root.columnWidth
        control.width: 112
        control.decimals: 1
        control.step: 0.1

        minValue: 0.2
        maxValue: 3.0

        //: Abbreviation of "times", used to specify a UI scale multiplier
        measureUnitsSymbol: qsTrc("global", "x")

        navigation.name: "UiScaleControl"
        navigation.panel: root.navigation
        navigation.row: 3

        onValueEdited: function(newValue) {
            root.isNeedRestart = true
            root.uiScaleFactorChangeRequested(newValue)
        }
    }

    //! NOTE: "Restart required" 提示文本与 "Restart Now" 按钮放在同一行,
    //!       与 LanguagesSection.qml 的布局保持一致。按钮使用 accentButton
    //!       样式以醒目提示用户。
    Row {
        spacing: 12
        visible: root.isNeedRestart

        StyledTextLabel {
            text: qsTrc("appshell/preferences", "Restart required")
            anchors.verticalCenter: parent.verticalCenter
        }

        FlatButton {
            text: qsTrc("appshell/preferences", "Restart Now")
            accentButton: true
            anchors.verticalCenter: parent.verticalCenter

            onClicked: {
                root.restartRequested()
            }
        }
    }
}
