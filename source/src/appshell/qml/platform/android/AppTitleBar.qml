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
import QtQuick.Layouts 1.15
import QtQuick.Window 2.15

import Muse.Ui 1.0
import Muse.UiComponents 1.0
import MuseScore.AppShell 1.0

import "../"

/**
 * Android 平台标题栏
 *
 * 复用桌面端 AppTitleBar 结构,仅做以下触屏适配:
 *  - 高度从桌面端的 32 提升到 48(满足 48dp 最小触控目标)
 *  - 隐藏系统按钮(Android 由系统手势管理 min/max/close)
 *  - 菜单按钮命中区放大
 */
Rectangle {
    id: root

    color: ui.theme.backgroundPrimaryColor

    property alias title: titleTextmetrics.text
    property rect titleMoveAreaRect: Qt.rect(titleMoveArea.x, titleMoveArea.y, titleMoveArea.width, titleMoveArea.height)

    property int windowVisibility: Window.Windowed

    property alias appWindow: menu.appWindow

    signal showWindowMinimizedRequested()
    signal toggleWindowMaximizedRequested()
    signal closeWindowRequested()

    height: content.childrenRect.height

    //! NOTE: Use Row (not RowLayout) so the Layout system does NOT manage
    //! children's `width`/`height`. RowLayout sets `width` on managed items,
    //! which breaks the `width: childrenRect.width` binding in the AppMenuBar
    //! (which now uses Repeater + Row instead of ListView).
    Row {
        id: content

        anchors.left: parent.left
        anchors.right: parent.right

        spacing: 8

        AppMenuBar {
            id: menu
            //! width: menuRow.childrenRect.width (set in AppMenuBar.qml) stays intact
            //! because Row does not override children's width.
            //! z:1 ensures menu buttons receive touch events even if the
            //! title label's width binding hasn't caught up yet.
            z: 1
        }

        StyledTextLabel {
            id: titleLabel

            width: content.width - menu.width - content.spacing
            height: content.height

            horizontalAlignment: Text.AlignLeft
            verticalAlignment: Text.AlignVCenter
            leftPadding: {
                var parentCenterX = content.width / 2
                var expectedTextCenterX = parentCenterX - titleTextmetrics.width / 2
                if (expectedTextCenterX > x) {
                    return expectedTextCenterX - x
                }

                return 0
            }

            text: titleTextmetrics.elidedText
            textFormat: Text.RichText
            font: ui.theme.defaultFont

            //! NOTE: On Android the custom title bar is always visible (there is no
            //! native window decoration to hide), so the title text must remain visible
            //! even in FullScreen mode. Previously opacity was set to 0 in fullscreen,
            //! which made the title text disappear. Keep opacity at 1 always.
            visible: true
            opacity: 1

            TextMetrics {
                id: titleTextmetrics

                text: qsTrc("appshell", "MuseScore Studio")
                font: titleLabel.font
                elide: Qt.ElideRight
                elideWidth: titleLabel.width
            }
        }

        // Android 端不显示系统按钮(由系统手势管理)
        // 但保留退出按钮(可选,部分 Android 设备无返回键)
        AppSystemButtons {
            id: systemButtons

            windowIsMiximized: root.windowVisibility === Window.Maximized

            visible: false

            onShowWindowMinimizedRequested: {
                root.showWindowMinimizedRequested()
            }

            onToggleWindowMaximizedRequested: {
                root.toggleWindowMaximizedRequested()
            }

            onCloseWindowRequested: {
                root.closeWindowRequested()
            }
        }
    }

    Item {
        id: titleMoveArea

        x: titleLabel.x
        y: titleLabel.y
        width: titleLabel.visible ? titleLabel.width : 0
        height: titleLabel.visible ? titleLabel.height : 0
    }
}
