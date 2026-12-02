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
import QtQuick 2.15

import Muse.Ui 1.0
import Muse.UiComponents

Rectangle {
    id: root

    property bool highlight: false

    required property MouseArea mouseArea

    color: "transparent"

    border.width: ui.theme.borderWidth
    border.color: ui.theme.strokeColor

    Rectangle {
        id: focusBorder

        anchors.fill: parent

        visible: root.highlight

        color: "transparent"

        border.color: ui.theme.fontPrimaryColor
        border.width: ui.theme.navCtrlBorderWidth
        radius: Number(parent.radius) > 0 ? parent.radius : 0
    }

    states: [
        State {
            name: "PRESSED"
            //! NOTE: Android 上 mouseArea.pressed 可能因 Qt::Popup 窗口窃取
            //! MouseButtonRelease 事件而卡在 true,导致按钮永远显示灰色按下状态。
            //! Android 上禁用 PRESSED 状态,依赖 accentButton(isMenuOpened)
            //! 提供视觉反馈;桌面端保留原有行为。
            when: Qt.platform.os !== "android" && root.mouseArea.pressed

            PropertyChanges {
                target: root
                color: ui.theme.buttonColor
                opacity: 1
            }
        },

        State {
            name: "HOVERED"
            when: Qt.platform.os !== "android" && root.mouseArea.containsMouse && !root.mouseArea.pressed

            PropertyChanges {
                target: root
                color: ui.theme.buttonColor
                opacity: 0.5
            }
        }
    ]
}
