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

#include "popupviewclosecontroller.h"

#include <QApplication>
#include <QWindow>
#include <QQuickItem>
#include <QQuickWindow>

#ifdef Q_OS_ANDROID
#include <android/log.h>
#define ALOGI(...) __android_log_print(ANDROID_LOG_INFO, "muses_go", __VA_ARGS__)
#else
#define ALOGI(...) do {} while(0)
#endif

using namespace muse::uicomponents;

PopupViewCloseController::PopupViewCloseController(const modularity::ContextPtr& iocCtx, QObject* parent)
    : QObject(parent), muse::Injectable(iocCtx)
{
}

void PopupViewCloseController::init()
{
    ALOGI("[AboutDebug] PopupViewCloseController::init ENTER, this=%p", this);
    connect(qApp, &QApplication::applicationStateChanged, this, &PopupViewCloseController::onApplicationStateChanged);

    interactiveProvider()->currentUriAboutToBeChanged().onNotify(this, [this]() {
        ALOGI("[AboutDebug] closeController=%p: currentUriAboutToBeChanged -> notifyAboutClose", this);
        notifyAboutClose();
    });
}

bool PopupViewCloseController::active() const
{
    return m_active;
}

void PopupViewCloseController::setActive(bool active)
{
    if (m_active == active) {
        return;
    }

    ALOGI("[AboutDebug] closeController=%p: setActive %d -> %d", this, m_active, active);
    m_active = active;

    doUpdateEventFilters();
}

QQuickItem* PopupViewCloseController::parentItem() const
{
    return m_parentItem;
}

void PopupViewCloseController::setParentItem(QQuickItem* parentItem)
{
    ALOGI("[AboutDebug] closeController=%p: setParentItem old=%p new=%p", this, m_parentItem, parentItem);
    if (m_parentItem) {
        m_parentItem->disconnect(this);
    }

    m_parentItem = parentItem;

    connect(m_parentItem, &QQuickItem::visibleChanged, this, [this]() {
        ALOGI("[AboutDebug] closeController=%p: parentItem visibleChanged, isVisible=%d -> %s",
              this, m_parentItem ? m_parentItem->isVisible() : false,
              (!m_parentItem || !m_parentItem->isVisible()) ? "notifyAboutClose" : "KEEP");
        if (!m_parentItem || !m_parentItem->isVisible()) {
            notifyAboutClose();
        }
    });

    connect(m_parentItem, &QQuickItem::destroyed, this, [this]() {
        ALOGI("[AboutDebug] closeController=%p: parentItem destroyed -> notifyAboutClose", this);
        qApp->removeEventFilter(this);
        notifyAboutClose();
    });
}

void PopupViewCloseController::setWindow(QWindow* window)
{
    m_popupWindow = window;
}

bool PopupViewCloseController::popupHasFocus() const
{
    return m_popupHasFocus;
}

void PopupViewCloseController::setPopupHasFocus(bool hasFocus)
{
    ALOGI("[SubMenuDebug] closeController=%p: setPopupHasFocus %d -> %d", this, m_popupHasFocus, hasFocus);
    m_popupHasFocus = hasFocus;
}

void PopupViewCloseController::setIsCloseOnPressOutsideParent(bool close)
{
    ALOGI("[SubMenuDebug] closeController=%p: setIsCloseOnPressOutsideParent %d -> %d", this, m_isCloseOnPressOutsideParent, close);
    m_isCloseOnPressOutsideParent = close;
}

muse::async::Notification PopupViewCloseController::closeNotification() const
{
    return m_closeNotification;
}

bool PopupViewCloseController::eventFilter(QObject* watched, QEvent* event)
{
    if (QEvent::Close == event->type() && watched == mainWindow()->qWindow()) {
        ALOGI("[AboutDebug] closeController=%p: mainWindow Close event -> notifyAboutClose", this);
        notifyAboutClose();
    }

    if (!m_popupHasFocus) {
        //! NOTE: On Android, finger touches generate QTouchEvent, not QMouseEvent,
        //!       unless Qt's touch→mouse synthesis is active. Handle TouchBegin
        //!       explicitly so popups/menus close when tapped outside on Android
        //!       even if the synthesized mouse event is delayed or lost.
        //!
        //!       IMPORTANT: Android 上只处理 TouchBegin, 不处理 MouseButtonPress。
        //!       因为 Qt 从触摸合成的 MouseButtonPress 事件的 globalPosition 有偏移
        //!       (true_screen + winGeo - statusBar), 且 watched 是 QQuickItem
        //!       (MouseArea), 其 window() 可能不等于 popupWindow (子菜单窗口),
        //!       导致 isInsidePopup 检查失败, 误关闭子菜单。
        //!       QML MouseArea 的 onClicked 会从 QTouchEvent 直接触发,
        //!       不需要合成 MouseButtonPress 来驱动菜单项点击。
        if (QEvent::TouchBegin == event->type()) {
            ALOGI("[AboutDebug] closeController=%p: %s event while !popupHasFocus, watched=%p, popupWindow=%p",
                  this,
                  event->type() == QEvent::TouchBegin ? "TouchBegin" : "MouseButtonPress",
                  watched, popupWindow());

            //! NOTE: On Android, Qt::Popup 子窗口的 QTouchEvent 和由触摸合成的
            //!       MouseButtonPress 事件的 globalPosition 有偏移
            //!       (true_screen + winGeo - statusBar), 导致 isMouseWithinBoundaries
            //!       用原始坐标判断时, 即使触摸在窗口内部也会误判为外部。
            //!
            //!       TouchBegin 事件的 watched 是 popup 窗口本身;
            //!       合成的 MouseButtonPress 事件的 watched 是 MouseArea (QQuickItem),
            //!       它属于 popup 窗口。
            //!       两种情况下都应跳过关闭逻辑 — 窗口自身的 eventFilter 会修正
            //!       坐标并分发给 QML。仅当 watched 既不是 popup 窗口本身, 也不是
            //!       popup 窗口的子对象时(触摸在窗口外), 才执行关闭检查。
            bool isInsidePopup = (watched == popupWindow());
            if (!isInsidePopup) {
                QQuickItem* item = qobject_cast<QQuickItem*>(watched);
                QQuickWindow* itemWindow = item ? item->window() : nullptr;
                if (itemWindow && itemWindow == popupWindow()) {
                    isInsidePopup = true;
                }
                //! NOTE: Android 上, 当子菜单打开时, 用户手指按下子菜单项会同时触发
                //! 父菜单窗口的 TouchBegin (watched = 父菜单 popup 窗口)。
                //! 如果用未修正的触摸坐标判断, 会误判为"外部"并关闭子菜单。
                //! 沿 transientParent 链向上查找: 如果 watched 窗口是 popup 窗口本身
                //! 或其子窗口(子菜单), 说明触摸在 popup 层级内部, 应跳过关闭检查。
                QWindow* watchedWindow = qobject_cast<QWindow*>(watched);
                if (watchedWindow) {
                    QWindow* p = watchedWindow;
                    while (p) {
                        if (p == popupWindow()) {
                            isInsidePopup = true;
                            break;
                        }
                        p = p->transientParent();
                    }
                    //! 如果 watched 是 popup 窗口的父菜单(自己也是 popup), 也跳过
                    //! (子菜单的 close controller 收到父菜单窗口的 TouchBegin 时)
                    if (!isInsidePopup && popupWindow()) {
                        QWindow* pp = popupWindow()->transientParent();
                        while (pp) {
                            if (pp == watchedWindow) {
                                isInsidePopup = true;
                                break;
                            }
                            pp = pp->transientParent();
                        }
                    }
                }
            }
            if (isInsidePopup) {
                ALOGI("[AboutDebug] closeController=%p: watched is inside popup (watched=%p, popupWindow=%p), skipping close check",
                      this, watched, popupWindow());
                return QObject::eventFilter(watched, event);
            }

            //! NOTE: QCursor::pos() returns an unreliable/stale position for Android
            //!       touch events. Extract the actual global position from the event
            //!       so that popups opened by tapping a parent item (e.g. About dialog
            //!       from the Help menu) are NOT closed immediately due to a wrong
            //!       cursor position being detected as "outside" the popup.
            QPointF globalPos;
            bool gotPos = false;
            if (event->type() == QEvent::TouchBegin) {
                const auto* touchEvent = static_cast<QTouchEvent*>(event);
                if (!touchEvent->touchPoints().isEmpty()) {
                    globalPos = touchEvent->touchPoints().first().globalPosition();
                    gotPos = true;
                }
            } else {
                const auto* mouseEvent = static_cast<QMouseEvent*>(event);
                globalPos = mouseEvent->globalPosition();
                gotPos = true;
            }
            if (gotPos) {
                doFocusOut(globalPos);
            } else {
                doFocusOut();
            }
        }
    } else {
        if (QEvent::FocusOut == event->type() && watched == popupWindow()) {
            ALOGI("[AboutDebug] closeController=%p: FocusOut on popupWindow -> doFocusOut", this);
            doFocusOut();
        }
    }

    return QObject::eventFilter(watched, event);
}

void PopupViewCloseController::onApplicationStateChanged(Qt::ApplicationState state)
{
    if (!m_active || !m_isCloseOnPressOutsideParent) {
        return;
    }

    if (state != Qt::ApplicationActive) {
        notifyAboutClose();
    }
}

void PopupViewCloseController::doFocusOut(const QPointF& globalPos)
{
    ALOGI("[AboutDebug] closeController=%p: doFocusOut ENTER, globalPos=(%.1f,%.1f), isCloseOnPressOutsideParent=%d",
          this, globalPos.x(), globalPos.y(), m_isCloseOnPressOutsideParent);
    if (m_isCloseOnPressOutsideParent) {
        //! NOTE: If a valid globalPos is provided (from a touch/mouse event), use it.
        //!       Otherwise fall back to QCursor::pos() (for FocusOut events without
        //!       an explicit position, e.g. window deactivation).
        QPoint pos;
        if (!globalPos.isNull()) {
            pos = globalPos.toPoint();
        } else {
            pos = QCursor::pos();
        }
        bool within = isMouseWithinBoundaries(pos);
        ALOGI("[AboutDebug] closeController=%p: pos=(%d,%d), withinBoundaries=%d -> %s",
              this, pos.x(), pos.y(), within, within ? "KEEP" : "notifyAboutClose");
        if (!within) {
            notifyAboutClose();
        }
    }
}

void PopupViewCloseController::doUpdateEventFilters()
{
    if (active()) {
        qApp->installEventFilter(this);
    } else {
        qApp->removeEventFilter(this);
    }
}

bool PopupViewCloseController::isMouseWithinBoundaries(const QPoint& mousePos) const
{
    QWindow* window = popupWindow();
    if (!window) {
        return false;
    }

    QRect viewRect = window->geometry();
    bool contains = viewRect.contains(mousePos);
    if (!contains) {
        //! NOTE We also check the parent because often clicking on the parent should toggle the popup,
        //! but if we don't check a parent here, the popup will be closed and reopened.
        QQuickItem* parent = parentItem();
        QPointF localPos = parent->mapFromGlobal(mousePos);
        QRectF parentRect = QRectF(0, 0, parent->width(), parent->height());
        contains = parentRect.contains(localPos);
    }

    return contains;
}

void PopupViewCloseController::notifyAboutClose()
{
    m_closeNotification.notify();
}

QWindow* PopupViewCloseController::popupWindow() const
{
    return m_popupWindow;
}
