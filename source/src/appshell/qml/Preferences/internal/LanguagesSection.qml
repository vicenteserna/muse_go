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
import QtQuick.Controls 2.15

import Muse.Ui 1.0
import Muse.UiComponents 1.0
import MuseScore.AppShell 1.0

BaseSection {
    id: root

    title: qsTrc("appshell/preferences", "Languages")

    navigation.direction: NavigationPanel.Horizontal

    property alias languages: dropdown.model
    property string currentLanguageCode: ""
    property bool isNeedRestart: false

    signal languageSelected(string languageCode)
    signal checkForUpdateRequested()
    signal restartRequested()

    function setUpdateProgress(current, total, status) {
        progressBtn.to = total
        progressBtn.value = current
        progressBtn.progressStatus = status
    }

    Row {
        spacing: 12

        StyledDropdown {
            id: dropdown

            width: root.columnWidth
            anchors.verticalCenter: parent.verticalCenter

            textRole: "name"
            valueRole: "code"

            //! NOTE: Android 上 popup 列表需要容纳足够多语言项(共 70+ 种),
            //!       否则英语(en_GB/en_US)等排在 17-18 位的语言无法滚动可见。
            popupItemsCount: 25
            currentIndex: dropdown.indexOfValue(root.currentLanguageCode)

            navigation.name: "LanguagesBox"
            navigation.panel: root.navigation
            navigation.column: 1

            indeterminateText: ""

            onActivated: function(index, value) {
                root.languageSelected(value)
            }
        }

        ProgressButton {
            id: progressBtn

            anchors.verticalCenter: parent.verticalCenter

            text: qsTrc("appshell/preferences", "Check for language updates")

            navigationName: "CheckForUpdate"
            navigationPanel: root.navigation
            navigationColumn: 2

            onClicked: {
                root.checkForUpdateRequested()
            }
        }
    }

    //! NOTE: 语言更改后需要重启才能生效。显示"立即重启"按钮，与"Restart required"
    //! 提示文本放在同一行，方便用户直接点击重启。
    Row {
        spacing: 12
        visible: root.isNeedRestart

        StyledTextLabel {
            id: restartLabel
            text: qsTrc("appshell/preferences", "Restart required")
            anchors.verticalCenter: parent.verticalCenter
        }

        FlatButton {
            //! NOTE: 使用与 UiFontSection.qml 相同的字符串 "Restart Now"(已有翻译),
            //!       并保持 accentButton 样式一致,确保两处"立即重启"按钮视觉统一。
            text: qsTrc("appshell/preferences", "Restart Now")
            accentButton: true
            anchors.verticalCenter: parent.verticalCenter
            onClicked: {
                //! NOTE: 触发信号,由父页面 GeneralPreferencesPage 连接到
                //! GeneralPreferencesModel::restartApplication()。该方法会先
                //! 调用 configuration()->applySettings() 提交设置事务,确保
                //! 新的语言设置被写入磁盘后再派发 "restart" action。
                root.restartRequested()
            }
        }
    }
}
