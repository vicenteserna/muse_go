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

import Muse.Ui
import "qrc:/Muse/UiComponents" as UiComponentsQml
import Muse.UiComponents
Rectangle {

    color: "#71C2EF"

    NavigationSection {
        id: navSec
        name: "InteractiveTests"
        order: 10
    }

    NavigationPanel {
        id: navPanel
        name: "InteractiveTests"
        section: navSec
        order: 1
        direction: NavigationPanel.Vertical

        accessible.name: "InteractiveTests"
    }

    InteractiveTestsModel {
        id: testModel
    }

    Component.onCompleted: {
        testModel.init()
    }

    UiComponentsQml.StyledTextLabel {
        id: header
        width: parent.width
        height: 40
        text: testModel.currentUri
    }

    Grid {
        anchors.top: header.bottom
        anchors.bottom: parent.bottom
        anchors.left: parent.left
        anchors.right: parent.right
        anchors.margins: 16
        spacing: 16
        columns: 2

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 0
            text: "[cpp] selectOpeningFile"
            onClicked: testModel.selectOpeningFile()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 0
            text: "[cpp] selectSavingFile"
            onClicked: testModel.selectSavingFile()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 0
            text: "[cpp] selectDirectory"
            onClicked: testModel.selectDirectory()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 0
            text: "[cpp] showProgress"
            onClicked: testModel.showProgress()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 0
            text: "[cpp] Sample dialog sync"
            onClicked: testModel.openSampleDialogSync()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 1
            text: "[qml] Sample dialog"
            onClicked: {
                console.log("qml: before open")
                api.launcher.open("muse://devtools/interactive/sample?color=#0F9D58&isApplyColor=true")
                console.log("qml: after open")
            }
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 2
            text: "[cpp] Sample dialog async"
            onClicked: testModel.openSampleDialogAsync()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 2
            text: "[cpp] Sample dialog async with promise"
            onClicked: testModel.openSampleDialogAsyncWithPromise()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 3
            text: "[qml] Sample dialog sync"
            onClicked: {
                console.log("qml: before open")
                api.launcher.openSync("muse://devtools/interactive/sample?color=#EF8605")
                console.log("qml: after open")
            }
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 4
            text: "[qml] Sample dialog modal"
            onClicked: {
                console.log("qml: before open")
                api.launcher.open("muse://devtools/interactive/sample?modal=true&color=#D13F31")
                console.log("qml: after open")
            }
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 5
            text: "[cpp] Sample dialog close"
            onClicked: testModel.closeSampleDialog()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 6
            text: "Open musescore.com"
            onClicked: {
                api.launcher.openUrl("https://musescore.com/")
            }
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 6
            text: "Open MuseHub"
            onClicked: {
                api.launcher.openApp("musehub://?from=musescore")
            }
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 7
            text: "Question"
            onClicked: testModel.question()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 7
            text: "Question (by uri)"
            onClicked: testModel.questionByUri()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 8
            text: "Custom question"
            onClicked: testModel.customQuestion()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 9
            text: "Information"
            onClicked: testModel.information()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 10
            text: "Warning"
            onClicked: testModel.warning()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 11
            text: "Critical"
            onClicked: testModel.critical()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 10
            text: "Critical with detailed text"
            onClicked: testModel.criticalWithDetailedText()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 12
            text: "Require"
            onClicked: testModel.require()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 13
            text: "Widget dialog"
            onClicked: testModel.openWidgetDialog()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 14
            text: "Widget dialog async"
            onClicked: testModel.openWidgetDialogAsync()
        }

        UiComponentsQml.FlatButton {
            width: 200
            navigation.panel: navPanel
            navigation.row: 15
            text: "Widget dialog close"
            onClicked: testModel.closeWidgetDialog()
        }
    }
}
