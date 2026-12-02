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
import QtQuick.Window 2.15

import Muse.UiComponents 1.0
import MuseScore.AppShell 1.0

import "../../"

/**
 * Android 平台主窗口
 *
 * 缩放策略:
 *  - 使用 QT_SCALE_FACTOR 环境变量(在 main.cpp 中于 QApplication 创建前设置)
 *  - 这会影响所有 Qt 渲染:主窗口、对话框、弹出菜单、工具提示等
 *  - 与旧的 QML transform: Scale 不同,此方式不会导致:
 *    - 弹窗/菜单不缩放
 *    - 内容被屏幕边缘裁切
 *    - 渲染模糊
 *    - 底部状态栏被顶起
 *  - 缩放因子默认 1.5x(Android),可在偏好设置中调整
 *  - 更改缩放因子后需要重启应用才能生效
 */
AppWindow {
    id: root

    visibility: Window.Maximized

    //! NOTE: UI scale factor is now handled by QT_SCALE_FACTOR env var.
    //! This property is kept for preferences UI binding only.
    property real uiScaleFactor: framelessWindowModel.uiScaleFactor

    function toggleMaximized() {
        if (root.visibility === Window.Maximized) {
            root.showNormal()
        } else {
            root.showMaximized()
        }
    }

    FramelessWindowModel {
        id: framelessWindowModel

        titleBarMoveArea: appTitleBar.titleMoveAreaRect

        onUiScaleFactorChanged: {
            //! NOTE: React to changes from preferences page
            root.uiScaleFactor = factor
        }
    }

    Component.onCompleted: {
        framelessWindowModel.init()
        window.init()
    }

    AppTitleBar {
        id: appTitleBar

        anchors.top: parent.top
        anchors.left: parent.left
        anchors.right: parent.right

        height: 48

        title: root.title

        windowVisibility: root.visibility

        appWindow: root

        onShowWindowMinimizedRequested: {
            root.showMinimizedWithSavePreviousState()
        }

        onToggleWindowMaximizedRequested: {
            root.toggleMaximized()
        }

        onCloseWindowRequested: {
            root.close()
        }
    }

    WindowContent {
        id: window

        anchors.top: appTitleBar.bottom
        anchors.left: parent.left
        anchors.right: parent.right
        anchors.bottom: parent.bottom
    }
}
