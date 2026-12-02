/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-CLA-applies
 *
 * MuseScore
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

import Muse.Dock

DockPageView {
    id: root

    readonly property var dockLocations: ({ Left: 1, Right: 2, Center: 3, Top: 4, Bottom: 5 })

    property Component central: null

    property var toolBarLeftDropDestination: { "dock": toolBarLeftDockingHolder, "dropLocation": root.dockLocations.Top }
    property var toolBarRightDropDestination: { "dock": toolBarRightDockingHolder, "dropLocation": root.dockLocations.Top }
    property var toolBarTopDropDestination: { "dock": toolBarTopDockingHolder, "dropLocation": root.dockLocations.Left }
    property var toolBarBottomDropDestination: { "dock": toolBarBottomDockingHolder, "dropLocation": root.dockLocations.Left }

    property var panelLeftDropDestination: { "dock": panelLeftDockingHolder, "dropLocation": root.dockLocations.Top }
    property var panelRightDropDestination: { "dock": panelRightDockingHolder, "dropLocation": root.dockLocations.Top }
    property var panelTopDropDestination: { "dock": panelTopDockingHolder, "dropLocation": root.dockLocations.Left }
    property var panelBottomDropDestination: { "dock": panelBottomDockingHolder, "dropLocation": root.dockLocations.Left }

    property bool completed: false
    Component.onCompleted: root.completed = true
    Component.onDestruction: root.completed = false

    centralDock: DockCentralView {
        objectName: root.objectName + "_central"

        navigationSection: Boolean(central.item) && Boolean(central.item.navigationSection) ?
                            central.item.navigationSection : null

        Loader {
            id: central
            anchors.fill: parent
            sourceComponent: (root.completed && root.visible) ? root.central : null
        }
    }

    toolBarsDockingHolders: [
        DockingHolder {
            id: toolBarLeftDockingHolder

            objectName: root.objectName + "_toolBarsDockingHolderLeft"
            location: root.dockLocations.Left
        },
        DockingHolder {
            id: toolBarRightDockingHolder

            objectName: root.objectName + "_toolBarsDockingHolderRight"
            location: root.dockLocations.Right
        },
        DockingHolder {
            id: toolBarTopDockingHolder

            objectName: root.objectName + "_toolBarsDockingHolderTop"
            location: root.dockLocations.Top
        },
        DockingHolder {
            id: toolBarBottomDockingHolder

            objectName: root.objectName + "_toolBarsDockingHolderBottom"
            location: root.dockLocations.Bottom
        }
    ]

    panelsDockingHolders: [
        DockingHolder {
            id: panelLeftDockingHolder

            objectName: root.objectName + "_panelsDockingHolderLeft"
            location: root.dockLocations.Left
        },
        DockingHolder {
            id: panelRightDockingHolder

            objectName: root.objectName + "_panelsDockingHolderRight"
            location: root.dockLocations.Right
        },
        DockingHolder {
            id: panelTopDockingHolder

            objectName: root.objectName + "_panelsDockingHolderTop"
            location: root.dockLocations.Top
        },
        DockingHolder {
            id: panelBottomDockingHolder

            objectName: root.objectName + "_panelsDockingHolderBottom"
            location: root.dockLocations.Bottom
        }
    ]
}
