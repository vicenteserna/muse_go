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
 * it under the terms of the GNU General Public License version 3
 * as published by the Free Software Foundation.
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
import MuseScore.AppShell 1.0

Page {
    title: qsTrc("appshell/gettingstarted", "Welcome to muses_go")
    explanation: qsTrc("appshell/gettingstarted",
                      "muses_go is an experimental port based on MuseScore Studio. " +
                      "It may be unstable or have incomplete adaptations. " +
                      "You can join the muses_go community for help.")
    titleContentSpacing: 18

    //! NOTE: 使用 StyledFlickable 包裹内容，当内容超出可用区域时可滚动，
    //! 避免与底部按钮栏（Back/Finish）重叠。StyledFlickable 已内置 ScrollBar。
    StyledFlickable {
        anchors.fill: parent
        contentWidth: width
        contentHeight: contentColumn.height

        ColumnLayout {
            id: contentColumn

            width: parent.width
            spacing: 16

            //! NOTE: 将"加入社区"和"打开界面缩放设置"两个按钮放在同一行，
            //!       并去除"社区"和"界面缩放"小标题（说明文本已在 Page 的
            //!       explanation 中显示），以减少内容高度，避免出现滚动条。
            RowLayout {
                Layout.fillWidth: true
                spacing: 12

                FlatButton {
                    text: qsTrc("appshell/gettingstarted", "Join muses_go community")
                    accentButton: true
                    onClicked: {
                        Qt.openUrlExternally("https://qm.qq.com/q/ERCdxsmbuw")
                    }
                }

                Item {
                    Layout.fillWidth: true
                }

                //! NOTE: 使用 api.launcher.open 打开偏好设置对话框（muse://preferences URI）。
                //! api.dispatcher 在 QML 上下文中不可用（仅在 JS 中可用），
                //! api.launcher.open 是 QML 中打开 URI 的正确方式。
                FlatButton {
                    text: qsTrc("appshell/gettingstarted", "Open interface scaling settings")
                    onClicked: {
                        api.launcher.open("muse://preferences?currentPageId=appearance")
                    }
                }
            }

            StyledTextLabel {
                Layout.fillWidth: true
                text: qsTrc("appshell/gettingstarted",
                            "Tip: muses_go has a special interface scaling feature for mobile devices. " +
                            "You can find the interface scaling setting in Edit > Preferences > Appearance > UI scale " +
                            "to adjust the scaling size of interface elements to suit your device and operating habits. " +
                            "Note: We strongly recommend that you click the \"Restart Now\" button after completing " +
                            "the adjustment to restart the app and prevent interface element layout issues. " +
                            "Therefore, please save your unfinished work before adjusting the interface scaling.")
                wrapMode: Text.WordWrap
            }

            //! NOTE: Touch gesture guide — explains the two ways to trigger
            //! right-click (context menu) on Android, and recommends stylus.
            //! 长按时间以 ApplicationActionController 中 m_longPressTimer 的
            //! 实际实现为准 (~800ms)。
            StyledTextLabel {
                Layout.fillWidth: true
                text: qsTrc("appshell/gettingstarted",
                            "Touch Gestures:\n" +
                            "• Long press: hold one finger on an element for ~800ms to open its context menu.\n" +
                            "• Hold + Tap: keep one finger pressed on an element, then tap anywhere on screen " +
                            "with a second finger to instantly open the context menu at the held position. " +
                            "This is faster and more reliable than long-press on small screens.\n\n" +
                            "Stylus recommended: for the best editing experience, we strongly recommend using " +
                            "a Bluetooth or USB active stylus. A stylus provides precise hovering (like a mouse), " +
                            "natural writing, and avoids accidental touches during note input.")
                wrapMode: Text.WordWrap
            }

            //! NOTE: Filler to push content to the top (like TutorialsPage's
            //! Layout.fillHeight item) so the layout doesn't collapse.
            Item {
                Layout.fillWidth: true
                Layout.fillHeight: true
            }
        }
    }
}
