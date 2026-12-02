/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * MuseScore Studio
 * Music Composition & Notation
 *
 * Copyright (C) 2021-2024 MuseScore Limited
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
import QtQuick.Controls 2.15

import Muse.Ui 1.0
import Muse.UiComponents 1.0

import MuseScore.AppShell 1.0

StyledDialogView {
    id: root

    title: qsTrc("appshell/about", "About muses_go")

    //! NOTE: Use fixed dimensions that work on Android phones.
    //! The content is inside a StyledFlickable, so it can scroll if needed.
    //! Previously used Screen.desktopAvailableHeight/Width which can return 0
    //! in popup window context on Android, causing the dialog to not display.
    contentWidth: 480
    contentHeight: 520

    AboutModel {
        id: aboutModel
    }

    //! NOTE: Reserve bottom margin so flickable content does not scroll
    //! underneath the bottom button row (which floats above via anchors).
    StyledFlickable {
        id: flickable
        anchors.top: parent.top
        anchors.left: parent.left
        anchors.right: parent.right
        anchors.bottom: buttonRow.top
        anchors.margins: 12

        //! NOTE: contentWidth must equal width so content fills the Flickable
        //! horizontally. Previously width-24 caused content to be narrower than
        //! the viewport, making left/right margins unequal and clipping left
        //! content on Android.
        contentWidth: width
        contentHeight: contentColumn.height

        ScrollBar.vertical: StyledScrollBar { policy: ScrollBar.AsNeeded }

        Column {
            id: contentColumn
            width: parent.width
            spacing: 20

            //! --- Logo + Version ---
            Column {
                width: parent.width
                spacing: 8

                Image {
                    id: logo
                    anchors.horizontalCenter: parent.horizontalCenter

                    source: "qrc:/qml/resources/muses_go_logo.jpg"
                    sourceSize: Qt.size(80, 80)

                    MouseArea {
                        anchors.fill: parent
                        hoverEnabled: Qt.platform.os !== "android"

                        property int clickCount: 0

                        onClicked: {
                            clickCount++

                            if (clickCount % 3 == 0) {
                                aboutModel.toggleDevMode()
                            }
                        }
                    }
                }

                StyledTextLabel {
                    anchors.horizontalCenter: parent.horizontalCenter
                    text: "MuseScore Studio"
                    font: ui.theme.bodyBoldFont
                }

                StyledTextLabel {
                    anchors.horizontalCenter: parent.horizontalCenter
                    text: qsTrc("appshell/about", "Version:") + " " + aboutModel.museScoreVersion()
                    font: ui.theme.bodyBoldFont
                }

                //! 非官方构建警告(签名校验未通过时显示)
                Rectangle {
                    visible: !aboutModel.isOfficialBuild()
                    width: parent.width
                    height: warningText.implicitHeight + 20
                    radius: 4
                    color: "#FFEBEE"
                    border.color: "#F44336"
                    border.width: 1

                    StyledTextLabel {
                        id: warningText
                        anchors.fill: parent
                        anchors.margins: 10
                        color: "#C62828"
                        font: ui.theme.bodyBoldFont
                        wrapMode: Text.WordWrap
                        horizontalAlignment: Text.AlignHCenter
                        text: qsTrc("appshell/about", "UNOFFICIAL BUILD")
                              + "\n"
                              + qsTrc("appshell/about", "This APK signature does not match the official HoCloudTechnologyStudio key.")
                              + "\n"
                              + qsTrc("appshell/about", "Bugs in this build should NOT be reported to official channels.")
                    }
                }

                Row {
                    spacing: 4
                    anchors.horizontalCenter: parent.horizontalCenter

                    StyledTextLabel {
                        anchors.verticalCenter: parent.verticalCenter
                        text: qsTrc("appshell/about", "Revision:") + " " + aboutModel.museScoreRevision()
                    }

                    FlatButton {
                        anchors.verticalCenter: parent.verticalCenter
                        icon: IconCode.COPY

                        onClicked: {
                            aboutModel.copyRevisionToClipboard()
                        }
                    }
                }
            }

            SeparatorLine {}

            //! --- muses_go Project Info ---
            Column {
                width: parent.width
                spacing: 6

                StyledTextLabel {
                    text: qsTrc("appshell/about", "Project Info")
                    font: ui.theme.bodyBoldFont
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    text: qsTrc("appshell/about", "Project: %1 (MuseScore Android Port)").arg(aboutModel.muses_goProjectName())
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    text: qsTrc("appshell/about", "Ported by: %1").arg(aboutModel.muses_goPorter())
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    text: qsTrc("appshell/about", "Tech Support: QQ Group %1").arg(aboutModel.muses_goSupportGroup())
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    text: qsTrc("appshell/about", "Android Version: %1").arg(aboutModel.muses_goAndroidVersion())
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    text: qsTrc("appshell/about", "ABI: %1").arg(aboutModel.muses_goAbi())
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    text: qsTrc("appshell/about", "muses_go Porting Solution Version: %1").arg(aboutModel.muses_goPortVersion())
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    color: aboutModel.isOfficialBuild() ? ui.theme.fontPrimaryColor : "#C62828"
                    font.bold: !aboutModel.isOfficialBuild()
                    text: qsTrc("appshell/about", "Build Signature: %1").arg(aboutModel.buildSignatureStatus())
                }
            }

            SeparatorLine {}

            //! --- System & Device Info ---
            Column {
                width: parent.width
                spacing: 6

                StyledTextLabel {
                    text: qsTrc("appshell/about", "System Information")
                    font: ui.theme.bodyBoldFont
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    font.family: "Monospace"
                    text: aboutModel.systemInfoString()
                }

                StyledTextLabel {
                    text: qsTrc("appshell/about", "Device Information")
                    font: ui.theme.bodyBoldFont
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    font.family: "Monospace"
                    text: aboutModel.deviceInfoString()
                }
            }

            SeparatorLine {}

            //! --- Community ---
            Column {
                width: parent.width
                spacing: 8

                StyledTextLabel {
                    text: qsTrc("appshell/about", "Community")
                    font: ui.theme.bodyBoldFont
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    text: qsTrc("appshell/about",
                               "muses_go is an experimental port project based on MuseScore Studio. " +
                               "It may be unstable or have some features not working properly or incomplete adaptation. " +
                               "You can join the muses_go community to get help with related issues. " +
                               "In the muses_go community, you can also get the latest muses_go solution updates.")
                }

                FlatButton {
                    text: qsTrc("appshell", "Go to community")
                    accentButton: true
                    onClicked: {
                        Qt.openUrlExternally("https://qm.qq.com/q/ERCdxsmbuw")
                    }
                }
            }

            SeparatorLine {}

            //! --- Copyright & License ---
            Column {
                width: parent.width
                spacing: 8

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    text: qsTrc("appshell/about", "Copyright © 1999-2025 MuseScore Limited. All rights reserved.")
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    text: qsTrc("appshell/about",
                               "muses_go is an independent Android port of MuseScore. " +
                               "We respect the copyright of MuseScore BVBA/ Limited. " +
                               "This project is only a porting and adaptation effort, " +
                               "not affiliated with or endorsed by MuseScore.")
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    textFormat: Text.RichText
                    text: qsTrc("appshell/about",
                               "This program is free software: you can redistribute it and/or modify " +
                               "it under the terms of the <a href=\"%1\">GNU General Public License version 3</a>.")
                      .arg("https://www.gnu.org/licenses/gpl-3.0.html")
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    textFormat: Text.RichText
                    text: {
                        var url = aboutModel.museScoreUrl()
                        var link = "<a href=\"" + url.url + "\">" + url.displayName + "</a>"
                        return qsTrc("appshell/about", "Visit %1 for new versions and more information.").arg(link)
                    }
                }

                StyledTextLabel {
                    width: parent.width
                    wrapMode: Text.WordWrap
                    textFormat: Text.RichText
                    text: qsTrc("appshell/about", "For privacy information, see our <a href=\"%1\">privacy policy</a>.")
                      .arg(aboutModel.museScorePrivacyPolicyUrl().url)
                }
            }
        }
    }

    RowLayout {
        id: buttonRow

        anchors.bottom: parent.bottom
        anchors.left: parent.left
        anchors.right: parent.right
        anchors.margins: 16

        spacing: 12

        //! NOTE: Push buttons to the right (left filler expands).
        Item { Layout.fillWidth: true }

        FlatButton {
            text: qsTrc("appshell/about", "Copy Info")

            onClicked: {
                aboutModel.copyInfoToClipboard()
            }
        }

        FlatButton {
            text: qsTrc("global", "Close")

            onClicked: {
                root.hide()
            }
        }
    }
}
