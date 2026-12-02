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

#include "dialogview.h"

#include <QStyle>
#include <QWindow>
#include <QScreen>
#include <QApplication>

#include "log.h"

#ifdef Q_OS_ANDROID
#include <android/log.h>
#define ALOGI(...) __android_log_print(ANDROID_LOG_INFO, "muses_go", __VA_ARGS__)
#else
#define ALOGI(...) do {} while(0)
#endif

using namespace muse::uicomponents;

static const int DIALOG_WINDOW_FRAME_HEIGHT(20);

DialogView::DialogView(QQuickItem* parent)
    : PopupView(parent)
{
    setObjectName("DialogView");
    setClosePolicies(ClosePolicy::NoAutoClose);
}

bool DialogView::isDialog() const
{
    return true;
}

void DialogView::beforeOpen()
{
    //! NOTE Set default title
    if (m_title.isEmpty()) {
        setTitle(application()->title());
    }
}

void DialogView::onHidden()
{
    PopupView::onHidden();

    if (m_loop.isRunning()) {
        m_loop.exit();
    }
}

QScreen* DialogView::resolveScreen() const
{
    QWindow* qMainWindow = mainWindow()->qWindow();
    QScreen* mainWindowScreen = qMainWindow->screen();
    if (!mainWindowScreen) {
        mainWindowScreen = QGuiApplication::primaryScreen();
    }

    return mainWindowScreen;
}

void DialogView::updateGeometry()
{
    const QScreen* screen = resolveScreen();
    QRect anchorRect = screen->availableGeometry();

    const QWindow* qMainWindow = mainWindow()->qWindow();
    bool mainWindowVisible = qMainWindow->isVisible();
    QRect referenceRect = qMainWindow->geometry();

    ALOGI("[DialogGeo] ENTER");
    ALOGI("[DialogGeo] screen->availableGeometry() = (%d,%d %dx%d)",
          anchorRect.x(), anchorRect.y(), anchorRect.width(), anchorRect.height());
    ALOGI("[DialogGeo] mainWindow->geometry() = (%d,%d %dx%d)",
          referenceRect.x(), referenceRect.y(), referenceRect.width(), referenceRect.height());

    if (referenceRect.isEmpty() || !mainWindowVisible) {
        referenceRect = anchorRect;
    }

#ifdef Q_OS_ANDROID
    //! NOTE: On Android, the main window is typically full-screen and its
    //! geometry().top() is 0 (includes the status bar area). Secondary windows
    //! (dialogs) are placed by the Android window manager below the status bar,
    //! but Qt reports touch coordinates relative to QWindow::geometry(). This
    //! mismatch causes a vertical touch offset equal to the status bar height on
    //! most devices. Use availableGeometry (which excludes the status bar) as the
    //! positioning reference so the dialog's logical geometry aligns with its
    //! actual on-screen position, eliminating the touch offset.
    referenceRect = anchorRect;
#endif

    ALOGI("[DialogGeo] referenceRect (final) = (%d,%d %dx%d)",
          referenceRect.x(), referenceRect.y(), referenceRect.width(), referenceRect.height());

    QRect dlgRect = viewGeometry();

    // position the dialog in the center of the main window
    dlgRect.moveLeft(referenceRect.x() + (referenceRect.width() - dlgRect.width()) / 2);
#ifdef Q_OS_ANDROID
    //! NOTE: Android 上对话框是 frameless 的(无原生窗口框架),不需要
    //!       DIALOG_WINDOW_FRAME_HEIGHT 偏移。保留这个偏移会导致对话框
    //!       在垂直方向偏下 20px,使按钮的触摸坐标与视觉位置不匹配。
    dlgRect.moveTop(referenceRect.y() + (referenceRect.height() - dlgRect.height()) / 2);
#else
    dlgRect.moveTop(referenceRect.y() + (referenceRect.height() - dlgRect.height()) / 2 + DIALOG_WINDOW_FRAME_HEIGHT);
#endif

    dlgRect.moveLeft(dlgRect.x() + m_localPos.x());
    dlgRect.moveTop(dlgRect.y() + m_localPos.y());

    // try to move the dialog if it doesn't fit on the screen

    //! NOTE: Android 上使用 Fusion 样式 (QT_STYLE_OVERRIDE=Fusion),且无原生窗口装饰,
    //!       PM_TitleBarHeight 可能返回 0 或异常值。Android 上 dialog 是 frameless 的
    //!       (由 StyledDialogView 的 androidTitleBar 提供自定义标题栏),无需考虑原生标题栏高度。
#ifdef Q_OS_ANDROID
    int titleBarHeight = 0;
    int frameHeight = 0;  //!< Android frameless 对话框无框架偏移
#else
    int titleBarHeight = QApplication::style()->pixelMetric(QStyle::PM_TitleBarHeight);
    int frameHeight = DIALOG_WINDOW_FRAME_HEIGHT;
#endif

    if (dlgRect.left() <= anchorRect.left()) {
        dlgRect.moveLeft(anchorRect.left() + frameHeight);
    }

    if (dlgRect.top() - titleBarHeight <= anchorRect.top()) {
        dlgRect.moveTop(anchorRect.top() + titleBarHeight + frameHeight);
    }

    if (dlgRect.right() >= anchorRect.right()) {
        dlgRect.moveRight(anchorRect.right() - frameHeight);
    }

    if (dlgRect.bottom() >= anchorRect.bottom()) {
        dlgRect.moveBottom(anchorRect.bottom() - frameHeight);
    }

    // if after moving the dialog does not fit on the screen, then adjust the size of the dialog
    if (!anchorRect.contains(dlgRect)) {
        anchorRect -= QMargins(frameHeight, frameHeight + titleBarHeight,
                               frameHeight, frameHeight);
        dlgRect = anchorRect.intersected(dlgRect);
    }

    m_globalPos = dlgRect.topLeft();

    ALOGI("[DialogGeo] FINAL m_globalPos = (%.1f, %.1f) size = (%d x %d)",
          m_globalPos.x(), m_globalPos.y(), dlgRect.width(), dlgRect.height());

    setContentWidth(dlgRect.width());
    setContentHeight(dlgRect.height());

    //! NOTE ok will be if they call accept
    setErrCode(Ret::Code::Cancel);
}

QRect DialogView::viewGeometry() const
{
    //! NOTE: Use QPointF::toPoint() which rounds to the nearest integer instead
    //! of truncating. This avoids sub-pixel positioning errors that accumulate
    //! into a visible touch offset on high-DPI Android screens.
    return QRect(m_globalPos.toPoint(), QSize(contentWidth(), contentHeight()));
}

void DialogView::exec()
{
    ALOGI("[AboutDebug] DialogView::exec ENTER");
#ifdef Q_OS_ANDROID
    //! NOTE: On Android, do NOT run a nested QEventLoop here.
    //!
    //! A nested event loop allows QML items to be destroyed while exec() is
    //! blocked waiting for the dialog to close. When a QQuickItem is destroyed
    //! during the nested loop, Qt's QQmlData::destroyed() runs a safety check
    //! that calls QMessageLogger::fatal(), terminating the process with SIGABRT.
    //! The crash backtrace shows: QMessageLogger::fatal <- QQmlData::destroyed
    //! <- ~QQuickItem <- ... <- QEventLoop::exec <- DialogView::exec.
    //!
    //! The synchronous return value of exec() is not consumed by callers: the
    //! dialog result is always delivered asynchronously via the `closed` signal
    //! (see InteractiveProvider.qml obj.closed.connect -> provider.onClose).
    //! So falling back to non-blocking show() is safe and preserves behavior.
    open();
    ALOGI("[AboutDebug] DialogView::exec: open() returned (Android: non-blocking)");
#else
    open();
    ALOGI("[AboutDebug] DialogView::exec: open() returned, entering event loop");
    m_loop.exec();
    ALOGI("[AboutDebug] DialogView::exec: event loop exited");
    activateNavigationParentControl();
#endif
}

void DialogView::show()
{
    ALOGI("[AboutDebug] DialogView::show ENTER (non-blocking)");
    open();
    ALOGI("[AboutDebug] DialogView::show: open() returned");
}

void DialogView::hide()
{
    close();
}

void DialogView::raise()
{
    if (isOpened()) {
        m_window->raise();
    }
}

void DialogView::accept()
{
    setErrCode(Ret::Code::Ok);
    close();
}

void DialogView::reject(int code)
{
    if (code > 0) {
        setErrCode(static_cast<Ret::Code>(code));
    } else {
        setErrCode(Ret::Code::Cancel);
    }

    close();
}
