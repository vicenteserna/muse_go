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
import Muse.Shortcuts 1.0
import MuseScore.AppShell 1.0

import Muse.Tours 1.0

ApplicationWindow {
    id: root

    default property alias windowContent: windowContentItem.data

    objectName: "ApplicationWindow"

    title: titleProvider.title

    //! NOTE: On Android, use Screen.width/height as the initial size so the
    //! window matches the screen even before visibility: Window.Maximized
    //! takes effect. The desktop default (1150x800) is too wide for phones
    //! (e.g. 1080px physical / 2.625 DPR = 411 logical px), and if maximization
    //! is delayed or skipped (e.g. when restoring saved geometry), the window
    //! stays at 1150 logical px and overflows the right edge of the screen.
    width: Qt.platform.os === "android" ? Screen.width : 1150
    height: Qt.platform.os === "android" ? Screen.height : 800

    //! NOTE: On Android the window is always Maximized (see platform/android/Main.qml),
    //! so minimumWidth/Height just need to be small enough to fit any phone screen.
    //! 1050 logical px is far too large for phones (e.g. 1080px physical / 1.5 DPR = 720
    //! logical px), and forces the window to overflow the right edge of the screen.
    //! Use a small minimum on Android; keep desktop values elsewhere.
    minimumWidth: Qt.platform.os === "android" ? 320 : 1050
    minimumHeight: Qt.platform.os === "android" ? 480 : 500

    visible: false

    color: ui.theme.backgroundPrimaryColor

    Component.onCompleted: {
        ui.rootItem = root.contentItem
        titleProvider.load()
    }

    //! NOTE: On Android, when the screen orientation changes (portrait ⇄
    //! landscape), Screen.width and Screen.height swap. Although the window
    //! is Maximized, Qt's internal surface may not always re-layout promptly,
    //! causing the UI to be clipped or use stale dimensions. Toggle
    //! Maximized off/on to force QtWindow to re-read the new surface geometry.
    Connections {
        target: Screen
        ignoreUnknownSignals: true
        function onOrientationChanged(orientation) {
            if (Qt.platform.os !== "android") {
                return
            }
            //! Force Qt to re-apply Maximized with the new screen dimensions
            root.visibility = Window.Windowed
            root.visibility = Window.Maximized
        }
    }

    MainWindowTitleProvider {
        id: titleProvider
    }

    MainWindowBridge {
        id: bridge

        window: root

        //! NOTE These properties of QWindow (of which ApplicationWindow is derived)
        //!      are not available in QML, so we access them via MainWindowBridge
        filePath: titleProvider.filePath
        fileModified: titleProvider.fileModified
    }

    GraphicsTestObject {}

    ToolTipProvider { }

    ToursProvider { }

    //! NOTE Need only create
    Shortcuts { }

    Item {
        id: windowContentItem
        anchors.fill: parent
    }

    function showMinimizedWithSavePreviousState() {
        bridge.showMinimizedWithSavePreviousState()
    }
}
