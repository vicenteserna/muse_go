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
import QtQuick.Layouts
import QtQuick.Controls

import Muse.Ui
import Muse.UiComponents
import "qrc:/Muse/UiComponents" as UiComponentsQml
import MuseScore.NotationScene
import MuseScore.Braille
import "qrc:/MuseScore/Braille" as BrailleQml
import MuseScore.Playback
import "qrc:/MuseScore/Playback" as PlaybackQml

import "internal"

FocusScope {
    id: root

    signal togglePalettesRequested()

    property alias name: notationView.objectName
    property alias publishMode: notationView.publishMode
    property alias readOnly: notationView.readOnly

    property alias paintView: notationView

    property alias isNavigatorVisible: notationNavigator.visible
    property alias isBraillePanelVisible: brailleViewLoader.active
    property alias isMainView: notationView.isMainView

    property alias defaultNavigationControl: fakeNavCtrl

    readonly property alias navigationSection: navSec
    readonly property alias navigationOrderEnd: searchPopup.navigationOrderEnd

    NavigationSection {
        id: navSec
        name: "NotationView"
        order: 5
        enabled: root.visible
    }

    QtObject {
        id: prv
        readonly property int scrollbarMargin: 4
    }

    NotationContextMenuModel {
        id: contextMenuModel
    }

    Component.onCompleted: {
        notationView.load()
    }

    ColumnLayout {
        anchors.fill: parent
        spacing: 0

        NotationSwitchPanel {
            id: tabPanel
            Layout.fillWidth: true

            navigationPanel.section: navSec
            navigationPanel.order: 1
        }

        UiComponentsQml.SeparatorLine { visible: tabPanel.visible }

        SplitView {
            id: splitView

            Layout.fillWidth: true
            Layout.fillHeight: true

            orientation: notationNavigator.orientation === Qt.Horizontal ? Qt.Vertical : Qt.Horizontal

            UiComponentsQml.StyledViewScrollAndZoomArea {
                id: scoreCanvasArea
                SplitView.fillWidth: true
                SplitView.fillHeight: true

                horizontalScrollbarSize: notationView.horizontalScrollbarSize
                startHorizontalScrollPosition: notationView.startHorizontalScrollPosition

                verticalScrollbarSize: notationView.verticalScrollbarSize
                startVerticalScrollPosition: notationView.startVerticalScrollPosition

                NotationPaintView {
                    id: notationView
                    anchors.fill: parent

                    Rectangle {
                        id: noteTools
                        visible: Qt.platform.os === "android" && notationView.selectionMenuVisible
                        z: 1000
                        width: noteButtons.implicitWidth + 8
                        height: noteButtons.implicitHeight + 8
                        x: Math.max(6, Math.min(notationView.width - width - 6,
                                               notationView.selectedNotePosition.x + 24 > notationView.width - width
                                               ? notationView.selectedNotePosition.x - width - 24
                                               : notationView.selectedNotePosition.x + 24))
                        y: Math.max(6, Math.min(notationView.height - height - 6,
                                               notationView.selectedNotePosition.y - height - 24 >= 0
                                               ? notationView.selectedNotePosition.y - height - 24
                                               : notationView.selectedNotePosition.y + 24))
                        radius: 10
                        color: ui.theme.backgroundPrimaryColor
                        border.color: ui.theme.strokeColor
                        border.width: 1

                        Grid {
                            id: noteButtons
                            anchors.centerIn: parent
                            columns: 4
                            spacing: 2
                            Repeater {
                                model: [ { label: "◀♪", action: "select-prev-chord", hint: "Seleccionar figura anterior" },
                                         { label: "♪▶", action: "select-next-chord", hint: "Seleccionar figura siguiente" },
                                         { label: "◀│", action: "select-prev-measure", hint: "Seleccionar compás anterior" },
                                         { label: "│▶", action: "select-next-measure", hint: "Seleccionar compás siguiente" },
                                         { label: "𝄞↑", action: "select-staff-above", hint: "Añadir pentagrama superior" },
                                         { label: "𝄞↓", action: "select-staff-below", hint: "Añadir pentagrama inferior" },
                                         { label: "↑", action: "pitch-up", hint: "Subir un semitono" },
                                         { label: "↓", action: "pitch-down", hint: "Bajar un semitono" },
                                         { label: "↶", action: "undo", hint: "Deshacer" },
                                         { label: "↷", action: "redo", hint: "Rehacer" },
                                         { label: "Copiar", action: "notation-copy", hint: "Copiar selección" },
                                         { label: "Pegar", action: "notation-paste", hint: "Pegar" },
                                         { label: "⌫", action: "delete", hint: "Eliminar selección" } ]
                                Button {
                                    id: toolButton
                                    required property var modelData

                                    width: 31
                                    height: 30
                                    focusPolicy: Qt.NoFocus
                                    text: modelData.label
                                    font.pixelSize: modelData.label.length > 3 ? 9 : 15
                                    contentItem: Text {
                                        text: toolButton.text
                                        font: toolButton.font
                                        color: ui.theme.fontPrimaryColor
                                        horizontalAlignment: Text.AlignHCenter
                                        verticalAlignment: Text.AlignVCenter
                                        elide: Text.ElideRight
                                    }
                                    background: Rectangle {
                                        radius: 7
                                        color: toolButton.down ? ui.theme.accentColor : ui.theme.backgroundSecondaryColor
                                        border.color: ui.theme.strokeColor
                                        border.width: 1
                                    }
                                    enabled: (modelData.action !== "pitch-up" && modelData.action !== "pitch-down") || notationView.selectedNote
                                    Accessible.name: modelData.hint
                                    ToolTip.visible: hovered
                                    ToolTip.text: modelData.hint
                                    onClicked: notationView.noteToolAction(modelData.action)
                                }
                            }
                        }
                    }

                    property NavigationPanel navigationPanel: NavigationPanel {
                        name: "ScoreView"
                        section: navSec
                        enabled: notationView.enabled && notationView.visible
                        direction: NavigationPanel.Both
                        order: tabPanel.navigationPanel.order + 1
                    }

                    NavigationControl {
                        id: fakeNavCtrl
                        name: "Score"
                        enabled: notationView.enabled && notationView.visible

                        panel: notationView.navigationPanel
                        order: 1

                        onActiveChanged: {
                            if (fakeNavCtrl.active) {
                                notationView.forceFocusIn()

                                if (notationView.navigationPanel.highlight) {
                                    notationView.selectOnNavigationActive()
                                }
                            } else {
                                notationView.focus = false
                            }
                        }
                    }

                    UiComponentsQml.NavigationFocusBorder {
                        navigationCtrl: fakeNavCtrl
                        drawOutsideParent: false
                    }

                    Rectangle {
                        id: playbackCursor

                        Component.onCompleted: {
                            notationView.setPlaybackCursorItem(playbackCursor)
                        }
                    }

                    onActiveFocusRequested: {
                        fakeNavCtrl.requestActive()
                    }

                    onShowContextMenuRequested: function (elementType, viewPos) {
                        contextMenuModel.loadItems(elementType)
                        contextMenuLoader.show(viewPos, contextMenuModel.items)
                    }

                    onHideContextMenuRequested: {
                        contextMenuLoader.close()
                    }

                    onShowElementPopupRequested: function (popupType) {
                        popUpLoader.updateShow(popupType);
                    }

                    onHideElementPopupRequested: {
                        popUpLoader.updateShow(AbstractElementPopupModel.TYPE_UNDEFINED);
                    }

                    onViewportChanged: {
                        notationNavigator.setCursorRect(viewport)
                    }

                    UiComponentsQml.ContextMenuLoader {
                        id: contextMenuLoader

                        onHandleMenuItem: function(itemId) {
                            contextMenuModel.handleMenuItem(itemId)
                        }

                        onOpened: notationView.onContextMenuIsOpenChanged(true)
                        onClosed: notationView.onContextMenuIsOpenChanged(false)
                    }

                    ElementPopupLoader {
                        id: popUpLoader

                        notationViewNavigationSection: navSec
                        navigationOrderStart: notationView.navigationPanel.order + 1

                        property int popupType: AbstractElementPopupModel.TYPE_UNDEFINED
                        property bool updateShowScheduled: false

                        function updateShow(popupType) {
                            this.popupType = popupType;
                            if (!updateShowScheduled) {
                                Qt.callLater(doUpdateShow)
                                updateShowScheduled = true;
                            }
                        }

                        function doUpdateShow() {
                            updateShowScheduled = false;

                            if (popupType !== AbstractElementPopupModel.TYPE_UNDEFINED) {
                                show(popupType);
                            } else {
                                close();
                            }
                        }

                        onOpened: function(popupType) {
                            notationView.onElementPopupIsOpenChanged(popupType)
                        }

                        onClosed: {
                            notationView.onElementPopupIsOpenChanged(AbstractElementPopupModel.TYPE_UNDEFINED)
                        }
                    }

                    PlaybackQml.NotationRegionsBeingProcessedView {
                        notationViewRect: Qt.rect(notationView.x, notationView.y, notationView.width, notationView.height)
                        notationViewMatrix: notationView.matrix
                    }
                }

                UiComponentsQml.FlatButton {
                    id: palettesToggleButton
                    parent: scoreCanvasArea
                    visible: Qt.platform.os === "android"
                    z: 1100
                    width: 44
                    height: 56
                    anchors.left: parent.left
                    anchors.leftMargin: 2
                    anchors.verticalCenter: parent.verticalCenter
                    text: "☰"
                    toolTipTitle: qsTrc("appshell", "Palettes")
                    accessible.name: qsTrc("appshell", "Show or hide palettes")
                    onClicked: root.togglePalettesRequested()
                }

                onPinchToZoom: function(scale, pos) {
                    notationView.pinchToZoom(scale, pos)
                }

                onScrollHorizontal: function(newPos) {
                    notationView.scrollHorizontal(newPos)
                }

                onScrollVertical: function(newPos) {
                    notationView.scrollVertical(newPos)
                }
            }

            Loader {
                id: notationNavigator

                readonly property NotationNavigator navigatorItem: item as NotationNavigator

                property var orientation: navigatorItem?.orientation ?? Qt.Horizontal

                visible: false

                SplitView.preferredHeight: 100
                SplitView.preferredWidth: 100
                SplitView.minimumWidth: 30
                SplitView.minimumHeight: 30

                sourceComponent: visible ? navigatorComp : null

                function setCursorRect(viewport) {
                    if (navigatorItem) {
                        navigatorItem.setCursorRect(viewport)
                    }
                }
            }

            Loader {
                id: brailleViewLoader

                readonly property int navigationOrder: popUpLoader.navigationOrderEnd + 1

                active: false
                visible: active

                SplitView.fillWidth: true
                SplitView.preferredHeight: 50
                SplitView.minimumHeight: 30

                sourceComponent: BrailleQml.BrailleView {
                    navigationPanel.section: navSec
                    navigationPanel.order: brailleViewLoader.navigationOrder

                    navigationPanel.onActiveChanged: function (active) {
                        if (active) {
                            notationView.navigationPanel.setActive(false);
                            fakeNavCtrl.setActive(false);
                        }
                    }
                }
            }

            Component {
                id: navigatorComp

                NotationNavigator {

                    property bool isVertical: orientation === Qt.Vertical

                    objectName: root.name + "Navigator"

                    Component.onCompleted: {
                        load()
                    }

                    onMoveNotationRequested: function(dx, dy) {
                        notationView.moveCanvas(dx, dy)
                    }
                }
            }

            handle: Rectangle {
                id: resizingHandle

                implicitWidth: 4
                implicitHeight: 4

                color: ui.theme.strokeColor

                states: [
                    State {
                        name: "PRESSED"
                        when: resizingHandle.SplitHandle.pressed
                        PropertyChanges {
                            target: resizingHandle
                            opacity: ui.theme.accentOpacityHit
                        }
                    },
                    State {
                        name: "HOVERED"
                        when: resizingHandle.SplitHandle.hovered
                        PropertyChanges {
                            target: resizingHandle
                            opacity: ui.theme.accentOpacityHover
                        }
                    }
                ]
            }
        }

        SearchPopup {
            id: searchPopup

            Layout.fillWidth: true

            navigationPanel.section: navSec
            navigationOrderStart: brailleViewLoader.navigationOrder + 1

            onClosed: {
                fakeNavCtrl.requestActive()
            }
        }
    }
}
