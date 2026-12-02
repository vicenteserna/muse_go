/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-CLA-applies
 *
 * MuseScore
 * Music Composition & Notation
 *
 * Copyright (C) 2021 MuseScore BVBA and others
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

import Muse.Ui 1.0
import Muse.UiComponents 1.0

StyledDialogView {
    id: root

    property alias type: mainPanel.type

    property alias dialogTitle: root.title
    property alias contentTitle: mainPanel.title
    property alias text: mainPanel.text
    property alias textFormat: mainPanel.textFormat
    property string detailedText: ""

    property alias withIcon: mainPanel.withIcon
    property alias iconCode: mainPanel.iconCode

    property alias withDontShowAgainCheckBox: mainPanel.withDontShowAgainCheckBox

    property var buttons
    property var customButtons
    property alias defaultButtonId: mainPanel.defaultButtonId

    QtObject {
        id: toggleDetailsButton

        property int buttonId: 999
        property string text: detailsLoader.active ? qsTrc("global", "Hide details") : qsTrc("global", "Show details")
        property int role: ButtonBoxModel.CustomRole
        property bool isAccent: false
        property bool isLeftSide: true
    }

    contentWidth: mainPanel.implicitWidth
    contentHeight: content.implicitHeight

    margins: 16

    onDetailedTextChanged: {
        if (root.detailedText.length <= 0) {
            return
        }

        //! NOTE: Check if toggleDetailsButton is already in customButtons
        //! to avoid duplicates when onCustomButtonsChanged fires multiple times.
        for (var i = 0; i < root.customButtons.length; ++i) {
            if (root.customButtons[i].buttonId === toggleDetailsButton.buttonId) {
                return
            }
        }

        //! NOTE: 仅添加"显示详情"切换按钮,不添加内置复制按钮。
        //! 调用方如需复制功能,应通过 customButtons 自行提供。
        var tmp = [toggleDetailsButton]

        for (var j = 0; j < root.customButtons.length; ++j) {
            tmp.push(root.customButtons[j])
        }

        root.customButtons = tmp
    }

    onNavigationActivateRequested: {
        mainPanel.focusOnFirst()
    }

    onAccessibilityActivateRequested: {
        mainPanel.readInfo()
    }

    Column {
        id: content

        spacing: 16

        StandardDialogPanel {
            id: mainPanel

            navigation.section: root.navigationSection
            navigation.order: 1

            buttons: root.buttons
            customButtons: root.customButtons

            onClicked: function(buttonId, showAgain) {
                if (buttonId === toggleDetailsButton.buttonId) {
                    detailsLoader.active = !detailsLoader.active
                    return
                }

                //! NOTE: 崩溃报告的"前往社区"按钮 (buttonId: 1002)
                //! 在此拦截处理,跳转社区链接,不复制崩溃信息,不关闭对话框
                if (buttonId === 1002) {
                    Qt.openUrlExternally("https://qm.qq.com/q/ERCdxsmbuw")
                    return
                }

                //! NOTE: 崩溃报告的"分享详情"按钮 (buttonId: 1003)
                //! 在此拦截处理,通过 Intent.ACTION_SEND 分享 .log 崩溃日志文件,不关闭对话框
                if (buttonId === 1003) {
                    if (!detailsLoader.active) {
                        detailsLoader.active = true
                    }
                    if (detailsLoader.item) {
                        detailsLoader.item.shareDetails()
                    }
                    return
                }

                root.ret = { "errcode": 0, "value": { "buttonId": buttonId, "showAgain": showAgain }}
                root.hide()
            }
        }

        Loader {
            id: detailsLoader

            width: parent.width
            height: visible ? implicitHeight : 0

            active: false
            visible: active

            sourceComponent: ErrorDetailsView {
                detailedText: root.detailedText

                navigationSection: root.navigationSection
                navigationOrder: 2
            }
        }
    }
}
