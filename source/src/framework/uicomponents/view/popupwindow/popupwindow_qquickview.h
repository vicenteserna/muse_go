/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-CLA-applies
 *
 * MuseScore
 * Music Composition & Notation
 *
 * Copyright (C) 2021 MuseScore BVBA and others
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
#ifndef MUSE_UICOMPONENTS_POPUPWINDOW_QQUICKVIEW_H
#define MUSE_UICOMPONENTS_POPUPWINDOW_QQUICKVIEW_H

#include <QObject>
#include <QHash>
#include <QPair>
#include <QQuickView>

#include "async/asyncable.h"

#include "modularity/ioc.h"
#include "ui/iinteractiveprovider.h"
#include "ui/imainwindow.h"
#include "ui/iuiconfiguration.h"

#include "ipopupwindow.h"

namespace muse::uicomponents {
class PopupWindow_QQuickView : public IPopupWindow, public muse::Injectable, public async::Asyncable
{
    Q_OBJECT

    muse::Inject<ui::IInteractiveProvider> interactiveProvider = { this };
    muse::Inject<ui::IMainWindow> mainWindow = { this };
    muse::Inject<ui::IUiConfiguration> uiConfiguration  = { this };

public:
    explicit PopupWindow_QQuickView(const muse::modularity::ContextPtr& iocCtx, QObject* parent = nullptr);
    ~PopupWindow_QQuickView();

    void init(QQmlEngine* engine, bool isDialogMode, bool isFrameless) override;

    void setContent(QQmlComponent* component, QQuickItem* item) override;

    void show(QScreen* screen, QRect geometry, bool activateFocus) override;
    void close() override;
    void raise() override;
    void setPosition(QPoint position) override;

    QWindow* qWindow() const override;
    bool isVisible() const override;
    QRect geometry() const override;

    QWindow* parentWindow() const override;
    void setParentWindow(QWindow* window) override;

    bool resizable() const override;
    void setResizable(bool resizable) override;

    void setPosition(const QPoint& position) const override;

    bool hasActiveFocus() const override;
    void forceActiveFocus() override;

    void setOnHidden(const std::function<void()>& callback) override;
    void setTakeFocusOnClick(bool takeFocusOnClick) override;

private:
    bool eventFilter(QObject* watched, QEvent* event) override;

    void updateSize(const QSize& newSize);

    QQuickView* m_view = nullptr;
    bool m_resizable = false;
    bool m_isDialogMode = false;
    std::function<void()> m_onHidden;
    bool m_activeFocusOnParentOnClose = false;
    bool m_takeFocusOnClick = true;

    QWindow* m_parentWindow = nullptr;

#ifdef Q_OS_ANDROID
    qreal m_statusBarOffset = 0.0;
    bool m_explicitClose = false;
    bool m_backKeyPressed = false;
    //! 系统 inset (status bar 高度), 用于修正 Qt::Popup 窗口的触摸坐标
    qreal m_systemInsetY = 0.0;
    //! 触摸坐标修正: 窗口显示/移动时用公式计算, 每次触摸直接复用。
    //! globalPos = true_screen + winGeo - statusBar (X/Y 对称)
    //! correction = (-winGeo.x + sb, -winGeo.y + sb)
    QPointF m_touchCorrection;
    bool m_touchCorrectionValid = false;
    //! 记录计算修正时用的 winGeo, 用于检测窗口是否移动 (stale 检查)
    QRect m_correctionGeo;
    //! 触摸速度修正: 平台/投递层会基于"修正前 vs 修正后"的位置跳变计算出
    //! 荒谬的速度 (实测 ~18000-309166 px/s 且方向错误), Flickable 松手时
    //! 拿到正的巨大速度会向顶部惯性滚动 (弹回顶部)。
    //! 这里用修正后的坐标自行计算正确速度并覆盖事件速度。
    //! key = touch point id, value = (上次修正后的窗口坐标, 上次时间戳)
    QHash<int, QPair<QPointF, ulong> > m_touchVelCache;
    //! 窗口显示/移动时更新触摸修正
    void updateTouchCorrection();
#endif
};
}
#endif // MUSE_UICOMPONENTS_POPUPWINDOW_QQUICKVIEW_H
