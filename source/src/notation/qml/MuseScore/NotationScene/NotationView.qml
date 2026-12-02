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
import QtQuick.Controls 2.15

import Muse.Ui 1.0
import Muse.UiComponents 1.0
import MuseScore.NotationScene 1.0
import MuseScore.Braille 1.0
import MuseScore.Playback 1.0

import "internal"

FocusScope {
    id: root

    signal togglePalettesRequested()

    property alias name: notationView.objectName
    property alias publishMode: notationView.publishMode

    property alias paintView: notationView

    property alias isNavigatorVisible: notationNavigator.visible
    property alias isBraillePanelVisible: brailleViewLoader.active
    property alias isMainView: notationView.isMainView

    property alias defaultNavigationControl: fakeNavCtrl

    readonly property alias navigationSection: navSec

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

        SeparatorLine { visible: tabPanel.visible }

        SplitView {
            id: splitView

            Layout.fillWidth: true
            Layout.fillHeight: true

            orientation: notationNavigator.orientation === Qt.Horizontal ? Qt.Vertical : Qt.Horizontal

            StyledViewScrollAndZoomArea {
                id: scoreScrollArea
                SplitView.fillWidth: true
                SplitView.fillHeight: true

                horizontalScrollbarSize: view.horizontalScrollbarSize
                startHorizontalScrollPosition: view.startHorizontalScrollPosition

                verticalScrollbarSize: view.verticalScrollbarSize
                startVerticalScrollPosition: view.startVerticalScrollPosition

                NotationPaintView {
                    id: notationView
                    anchors.fill: parent

                    Rectangle {
                        id: noteTools
                        visible: Qt.platform.os === "android" && notationView.selectionMenuVisible
                        z: 1000
                        width: noteButtons.implicitWidth + 12
                        height: noteButtons.implicitHeight + 12
                        x: Math.max(0, Math.min(notationView.width - width, notationView.selectedNotePosition.x - width / 2))
                        y: Math.max(0, Math.min(notationView.height - height, notationView.selectedNotePosition.y - height - 12))
                        radius: 8
                        color: "#f5f6f8"
                        border.color: "#7b8490"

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
                                         { label: "−", action: "zoom-out", hint: "Alejar partitura" },
                                         { label: "+", action: "zoom-in", hint: "Acercar partitura" },
                                         { label: "Copiar", action: "notation-copy", hint: "Copiar selección" },
                                         { label: "Pegar", action: "notation-paste", hint: "Pegar" } ]
                                Button {
                                    width: 48
                                    height: 44
                                    focusPolicy: Qt.NoFocus
                                    text: modelData.label
                                    font.pixelSize: modelData.label.length > 3 ? 12 : 20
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

                    NavigationFocusBorder {
                        navigationCtrl: fakeNavCtrl
                        drawOutsideParent: false
                    }

                    Rectangle {
                        id: playbackCursor

                        //! NOTE: 平滑光标移动动画。
                        //! 音频引擎每 ~85ms (4096 采样 @48kHz) 更新一次播放位置,
                        //! 不加插值时光标会离散跳变,视觉上表现为"卡顿"。
                        //! Behavior 在两次位置更新之间做线性插值,使光标平滑滑动。
                        Behavior on x {
                            NumberAnimation { duration: 85; easing.type: Easing.Linear }
                        }
                        Behavior on y {
                            NumberAnimation { duration: 85; easing.type: Easing.Linear }
                        }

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

                    ContextMenuLoader {
                        id: contextMenuLoader

                        onHandleMenuItem: function(itemId) {
                            contextMenuModel.handleMenuItem(itemId)
                        }

                        onOpened: paintView.onContextMenuIsOpenChanged(true)
                        onClosed: paintView.onContextMenuIsOpenChanged(false)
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
                            if (popupType !== AbstractElementPopupModel.TYPE_UNDEFINED) {
                                show(popupType);
                            } else {
                                close();
                            }

                            updateShowScheduled = false;
                        }

                        onOpened: function(popupType) {
                            paintView.onElementPopupIsOpenChanged(popupType)
                        }

                        onClosed: {
                            paintView.onElementPopupIsOpenChanged(AbstractElementPopupModel.TYPE_UNDEFINED)
                        }
                    }

                    NotationRegionsBeingProcessedView {
                        notationViewRect: Qt.rect(notationView.x, notationView.y, notationView.width, notationView.height)
                        notationViewMatrix: notationView.matrix
                    }
                }

                FlatButton {
                    id: palettesToggleButton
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
                    view.pinchToZoom(scale, pos)
                }

                onScrollHorizontal: function(newPos) {
                    view.scrollHorizontal(newPos)
                }

                onScrollVertical: function(newPos) {
                    view.scrollVertical(newPos)
                }
            }

            Loader {
                id: notationNavigator

                property var orientation: notationNavigator.item ? notationNavigator.item.orientation : Qt.Horizontal

                visible: false

                SplitView.preferredHeight: 100
                SplitView.preferredWidth: 100
                SplitView.minimumWidth: 30
                SplitView.minimumHeight: 30

                sourceComponent: notationNavigator.visible ? navigatorComp : null

                function setCursorRect(viewport) {
                    if (notationNavigator.item) {
                        notationNavigator.item.setCursorRect(viewport)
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

                sourceComponent: BrailleView {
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
