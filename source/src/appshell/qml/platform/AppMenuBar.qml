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

import Muse.Ui 1.0
import Muse.UiComponents 1.0
import MuseScore.AppShell 1.0

//! NOTE: On Android, ListView with `interactive: false` has a bug where certain
//! delegates do not receive touch events, even though they are visible and properly
//! positioned. This affects roughly 1/3 of menu items in a non-deterministic pattern.
//! Using Repeater + Row instead of ListView avoids this issue entirely, as Row
//! does not have any internal touch event routing logic that could interfere.
//! The project memory documents a similar fix for MixerPanelSection.qml.
Item {
    id: root

    height: menuRow.childrenRect.height
    width: menuRow.childrenRect.width

    property alias appWindow: appMenuModel.appWindow

    readonly property int count: repeater.count
    property var __items: []

    function itemAtIndex(index) {
        if (index >= 0 && index < __items.length) {
            return __items[index]
        }
        return null
    }

    function openedArea(menuLoader) {
        if (menuLoader.isMenuOpened) {
            if (menuLoader.menu.subMenuLoader && menuLoader.menu.subMenuLoader.isMenuOpened)
                return openedArea(menuLoader.menu.subMenuLoader)
            return Qt.rect(menuLoader.menu.x, menuLoader.menu.y, menuLoader.menu.width, menuLoader.menu.height)
        }
        return Qt.rect(0, 0, 0, 0)
    }

    AppMenuModel {
        id: appMenuModel

        appMenuAreaRect: Qt.rect(root.x, root.y, root.width, root.height)
        openedMenuAreaRect: openedArea(menuLoader)

        onOpenMenuRequested: function(menuId) {
            prv.openMenu(menuId)
        }

        onCloseOpenedMenuRequested: {
            menuLoader.close()
        }

        onNavigateWithSymbolRequested: function(symbol) {
            if (menuLoader.isMenuOpened) {
                menuLoader.menu.navigateWithSymbolRequested(symbol, appMenuModel)
            }
        }
    }

    AccessibleItem {
        id: panelAccessibleInfo

        visualItem: root
        role: MUAccessible.Panel
        name: qsTrc("appshell", "Application menu")
    }

    Component.onCompleted: {
        appMenuModel.load()
    }

    QtObject {
        id: prv

        property var openedMenu: null
        property bool needRestoreNavigationAfterClose: false
        property string lastOpenedMenuId: ""

        function openMenu(menuId, byHover) {
            for (var i = 0; i < root.count; ++i) {
                var item = root.itemAtIndex(i)
                if (Boolean(item) && item.menuId === menuId) {
                    needRestoreNavigationAfterClose = true
                    lastOpenedMenuId = menuId

                    if (!byHover) {
                        //! NOTE: Detect stuck loader state. loader.active can be
                        //! true (isMenuOpened=true) while the menu is NOT actually
                        //! visible (menu is null or menu.isOpened=false). This
                        //! happens when StyledMenu.close() fails to emit onClosed
                        //! (e.g., the Qt::Popup window was force-closed by the WM
                        //! during a touch event). Without this check, the stuck
                        //! state causes the next click to enter the toggle-close
                        //! branch below, making the menu unopenable for the rest
                        //! of the session.
                        var menuStuck = menuLoader.isMenuOpened
                                        && (!menuLoader.menu || !menuLoader.menu.isOpened)
                        if (menuStuck) {
                            menuLoader.forceReset()
                        }

                        if (menuLoader.isMenuOpened && menuLoader.parent === item) {
                            menuLoader.close()
                            return
                        }
                    }

                    menuLoader.menuId = menuId
                    menuLoader.parent = item
                    menuLoader.accessibleName = item.title

                    //! NOTE: Android 上同步打开菜单(不用 Qt.callLater),
                    //! 避免延迟期间 Qt::Popup 窗口获得焦点后窃取 TouchEnd 的
                    //! MouseButtonRelease 事件,导致 MouseArea.pressed 卡在 true。
                    if (Qt.platform.os === "android") {
                        menuLoader.open(item.item.subitems)
                    } else {
                        Qt.callLater(menuLoader.open, item.item.subitems)
                    }

                    return
                }
            }
        }

        function hasNavigatedItem() {
            return appMenuModel.highlightedMenuId !== ""
        }
    }

    Row {
        id: menuRow

        spacing: 0

        Repeater {
            id: repeater

            model: appMenuModel

            delegate: FlatButton {
                id: radioButtonDelegate

                property var item: model ? model.itemRole : null
                property string menuId: Boolean(item) ? item.id : ""
                property string title: Boolean(item) ? item.title : ""
                property string titleWithMnemonicUnderline: Boolean(item) ? item.titleWithMnemonicUnderline : ""

                property bool isMenuOpened: menuLoader.isMenuOpened && menuLoader.parent === this
                property bool highlight: appMenuModel.highlightedMenuId === menuId

                property int viewIndex: index

                buttonType: FlatButton.TextOnly
                isNarrow: true
                margins: 8
                drawFocusBorderInsideRect: true

                Component.onCompleted: {
                    root.__items[index] = this
                    if (Qt.platform.os === "android") {
                        mouseArea.hoverEnabled = Qt.binding(function() {
                            return menuLoader.isMenuOpened
                        })
                    }
                }

                transparent: !isMenuOpened
                accentButton: isMenuOpened

                navigation.accessible.ignored: true

                AccessibleItem {
                    id: accessibleInfo

                    accessibleParent: panelAccessibleInfo
                    visualItem: radioButtonDelegate
                    role: MUAccessible.Button
                    name: radioButtonDelegate.title

                    property bool active: radioButtonDelegate.highlight && !radioButtonDelegate.isMenuOpened
                    onActiveChanged: {
                        if (active) {
                            forceActiveFocus()
                            accessibleInfo.readInfo()
                        } else {
                            accessibleInfo.resetFocus()
                        }
                    }

                    function readInfo() {
                        accessibleInfo.ignored = false
                        accessibleInfo.focused = true
                    }

                    function resetFocus() {
                        accessibleInfo.focused = false
                        accessibleInfo.ignored = true
                    }
                }

                contentItem: StyledTextLabel {
                    id: textLabel

                    width: textMetrics.width

                    text: appMenuModel.isNavigationStarted ? radioButtonDelegate.titleWithMnemonicUnderline : radioButtonDelegate.title
                    textFormat: Text.RichText
                    font: ui.theme.defaultFont

                    TextMetrics {
                        id: textMetrics

                        font: textLabel.font
                        text: radioButtonDelegate.title
                    }
                }

                backgroundItem: AppButtonBackground {
                    mouseArea: radioButtonDelegate.mouseArea

                    highlight: radioButtonDelegate.highlight

                    color: radioButtonDelegate.normalColor
                }

                mouseArea.onHoveredChanged: {
                    if (!mouseArea.containsMouse) {
                        return
                    }

                    if (menuLoader.isMenuOpened && menuLoader.parent !== this) {
                        appMenuModel.openMenu(radioButtonDelegate.menuId, true)
                    }
                }

                onClicked: {
                    appMenuModel.openMenu(radioButtonDelegate.menuId, false)
                }
            }
        }
    }

    StyledMenuLoader {
        id: menuLoader

        property string menuId: ""
        property bool hasSiblingMenus: true

        onHandleMenuItem: function(itemId) {
            Qt.callLater(appMenuModel.handleMenuItem, itemId)
        }

        onOpenPrevMenu: {
            appMenuModel.openPrevMenu()
        }

        onOpenNextMenu: {
            appMenuModel.openNextMenu()
        }

        onOpened: {
            appMenuModel.openedMenuId = menuLoader.menuId
        }

        onClosed: {
            appMenuModel.openedMenuId = ""
        }
    }
}
