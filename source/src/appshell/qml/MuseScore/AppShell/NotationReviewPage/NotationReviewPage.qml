/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * MuseScore Studio
 * Music Composition & Notation
 *
 * Copyright (C) 2026 MuseScore Limited and others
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

import Muse.Ui
import "qrc:/Muse/UiComponents" as UiComponentsQml
import Muse.UiComponents
import "qrc:/Muse/Dock"
import "qrc:/Muse/Extensions" as ExtensionsQml
import MuseScore.AppShell

import MuseScore.NotationScene
import "qrc:/MuseScore/NotationScene" as NotationSceneQml
import "qrc:/MuseScore/Playback" as PlaybackQml
import "qrc:/MuseScore/AppShell/NotationPage" as NotationPageQml

DockPage {
    id: root

    objectName: "NotationReview"
    uri: "musescore://notation/review"

    required property NavigationSection topToolbarKeyNavSec

    property NotationPageModel pageModel: NotationPageModel {}

    //! Same toolbars as the Score page, but disabled - review page is view-only
    mainToolBars: [
        DockToolBar {
            id: notationToolBar

            objectName: root.objectName + "_notationToolBar"
            title: qsTrc("appshell", "Notation toolbar")

            floatable: false
            closable: false
            resizable: false
            separatorsVisible: false

            alignment: DockToolBarAlignment.Center
            contentBottomPadding: 2

            navigationSection: root.topToolbarKeyNavSec

            NotationSceneQml.NotationToolBar {
                enabled: false

                navigationPanel.section: notationToolBar.navigationSection
                navigationPanel.order: 2
            }
        },

        DockToolBar {
            id: playbackToolBar

            objectName: root.pageModel.playbackToolBarName()
            title: qsTrc("appshell", "Playback controls")

            floatable: false
            closable: false
            resizable: false
            separatorsVisible: false

            alignment: DockToolBarAlignment.Right

            contentBottomPadding: floating ? 8 : 2
            contentTopPadding: floating ? 8 : 0

            dropDestinations: [
                { "dock": notationToolBar, "dropLocation": root.dockLocations.Right }
            ]

            navigationSection: root.topToolbarKeyNavSec

            PlaybackQml.PlaybackToolBar {
                enabled: false

                navigationPanelSection: playbackToolBar.navigationSection
                navigationPanelOrder: 3

                floating: playbackToolBar.floating
            }
        },

        DockToolBar {
            id: extDockToolBar

            objectName: root.pageModel.extensionsToolBarName()
            title: qsTrc("appshell", "Extensions toolbar")

            floatable: false
            closable: false
            resizable: false
            separatorsVisible: false

            orientation: Qt.Horizontal
            alignment: DockToolBarAlignment.Right

            contentBottomPadding: floating ? 8 : 2
            contentTopPadding: floating ? 8 : 0

            dropDestinations: [
                { "dock": notationToolBar, "dropLocation": root.dockLocations.Right },
                { "dock": playbackToolBar, "dropLocation": root.dockLocations.Right }
            ]

            navigationSection: root.topToolbarKeyNavSec

            ExtensionsQml.ExtensionsToolBar {
                id: extToolBar

                enabled: false

                navigationPanel.section: extDockToolBar.navigationSection
                navigationPanel.order: 4
            }
        },

        DockToolBar {
            id: undoRedoToolBar

            objectName: root.pageModel.undoRedoToolBarName()
            title: qsTrc("appshell", "Undo/redo")

            floatable: false
            closable: false
            resizable: false
            separatorsVisible: false

            alignment: DockToolBarAlignment.Right
            contentBottomPadding: 2

            navigationSection: root.topToolbarKeyNavSec

            NotationSceneQml.UndoRedoToolBar {
                enabled: false

                navigationPanel.section: undoRedoToolBar.navigationSection
                navigationPanel.order: 5
            }
        }
    ]

    central: ReviewNotationView {
        name: "ReviewNotationView"
    }

    statusBar: DockStatusBar {
        objectName: "reviewStatusBar"

        navigationSection: content.navigationSection

        NotationPageQml.NotationStatusBar {
            id: content

            viewOnly: true
        }
    }
}
