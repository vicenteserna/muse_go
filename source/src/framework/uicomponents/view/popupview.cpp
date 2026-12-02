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

#include "popupview.h"

#include <functional>
#include <QQuickView>
#include <QQmlEngine>
#include <QUrl>
#include <QQmlContext>
#include <QApplication>
#include <QTimer>
#include <QScreen>

#include "ui/inavigation.h"

#include "popupwindow/popupwindow_qquickview.h"

#if defined(Q_OS_MAC)
#include "internal/platform/macos/macospopupviewclosecontroller.h"
#elif defined(Q_OS_WIN)
#include "internal/platform/win/winpopupviewclosecontroller.h"
#endif

#include "log.h"

#ifdef Q_OS_ANDROID
#include <android/log.h>
#define ALOGI(...) __android_log_print(ANDROID_LOG_INFO, "muses_go", __VA_ARGS__)
#define ALOGE(...) __android_log_print(ANDROID_LOG_ERROR, "muses_go", __VA_ARGS__)
#else
#define ALOGI(...) do {} while(0)
#define ALOGE(...) do {} while(0)
#endif

using namespace muse::uicomponents;

PopupView::PopupView(QQuickItem* parent)
    : QObject(parent), Injectable(muse::iocCtxForQmlObject(this))
{
    setObjectName("PopupView");
    setErrCode(Ret::Code::Ok);

    setPadding(12);
    setShowArrow(true);
}

PopupView::~PopupView()
{
    if (m_window) {
        m_window->setOnHidden(std::function<void()>());
    }

    if (m_closeController) {
        delete m_closeController;
    }
}

QQuickItem* PopupView::parentItem() const
{
    if (!parent()) {
        return nullptr;
    }

    return qobject_cast<QQuickItem*>(parent());
}

void PopupView::setParentItem(QQuickItem* parent)
{
    if (parentItem() == parent) {
        return;
    }

    QObject::setParent(parent);

    if (m_closeController) {
        m_closeController->setParentItem(parent);
    }

    emit parentItemChanged();
}

void PopupView::setEngine(QQmlEngine* engine)
{
    if (m_engine == engine) {
        return;
    }

    m_engine = engine;
}

void PopupView::setComponent(QQmlComponent* component)
{
    if (m_component == component) {
        return;
    }

    m_component = component;
}

void PopupView::forceActiveFocus()
{
    IF_ASSERT_FAILED(m_window) {
        return;
    }
    m_window->forceActiveFocus();
}

bool PopupView::isDialog() const
{
    return false;
}

void PopupView::classBegin()
{
}

void PopupView::init()
{
    QQmlEngine* engine = this->engine();
    IF_ASSERT_FAILED(engine) {
        return;
    }

    m_window = new PopupWindow_QQuickView(muse::iocCtxForQmlEngine(engine), this);
    m_window->init(engine, isDialog(), frameless());
    m_window->setOnHidden([this]() { onHidden(); });
    m_window->setContent(m_component, m_contentItem);
    m_window->setTakeFocusOnClick(m_focusPolicies & FocusPolicy::ClickFocus);

    // TODO: Can't use new `connect` syntax because the IPopupWindow::aboutToClose
    // has a parameter of type QQuickCloseEvent, which is not public, so we
    // can't include any header for it and it will always be an incomplete
    // type, which is not allowed for the new `connect` syntax.
    //connect(m_window, &IPopupWindow::aboutToClose, this, &PopupView::aboutToClose);
    connect(m_window, SIGNAL(aboutToClose(QQuickCloseEvent*)), this, SIGNAL(aboutToClose(QQuickCloseEvent*)));

    connect(this, &PopupView::isContentReadyChanged, this, [this]() {
        if (isContentReady() && m_shouldOpenOnReady) {
            doOpen();
        }
    });

    navigationController()->navigationChanged().onNotify(this, [this]() {
        if (!(m_focusPolicies & FocusPolicy::TabFocus)) {
            return;
        }

        ui::INavigationPanel* navigationPanel = navigationController()->activePanel();
        if (!navigationPanel) {
            return;
        }

        if (navigationPanel->window() == m_window->qWindow() && !m_window->hasActiveFocus()) {
#ifdef Q_OS_ANDROID
            //! NOTE: Android 上,当用户触摸对话框内的按钮时,FlatButton.onPressed
            //!       会调用 navigation.requestActiveByInteraction(),触发
            //!       navigationChanged 信号。此时对话框窗口可能因 Android WM
            //!       重新激活主窗口而失去 active focus (activeFocusItem() == null)。
            //!
            //!       如果在此处调用 forceActiveFocus(),会将焦点从正在被触摸的
            //!       按钮窃取到根项,导致按钮的 click 信号丢失。
            //!       这与之前 FocusIn 路径是同一类 bug (触摸期间 forceActiveFocus
            //!       窃取焦点),只是触发路径不同 (导航系统而非窗口事件)。
            //!
            //!       修复:Android 上跳过此 forceActiveFocus 调用。对话框的初始
            //!       焦点已在 show() 中通过 requestActivate() + 延迟
            //!       forceActiveFocus() 设置,无需在每次导航变更时重复设置。
            //!       桌面平台仍需要此逻辑来恢复跨窗口切换时的焦点。
#else
            m_window->forceActiveFocus();
#endif
        }
    });

    emit windowChanged();
}

void PopupView::initCloseController()
{
#if defined(Q_OS_MAC)
    m_closeController = new MacOSPopupViewCloseController(muse::iocCtxForQmlEngine(this->engine()));
#elif defined(Q_OS_WIN)
    m_closeController = new WinPopupViewCloseController(muse::iocCtxForQmlEngine(this->engine()));
#else
    m_closeController = new PopupViewCloseController(muse::iocCtxForQmlEngine(this->engine()));
#endif

    m_closeController->init();

    m_closeController->setParentItem(parentItem());
    m_closeController->setWindow(window());
    m_closeController->setPopupHasFocus(!(m_openPolicies & OpenPolicy::NoActivateFocus));
    m_closeController->setIsCloseOnPressOutsideParent(m_closePolicies & ClosePolicy::CloseOnPressOutsideParent);

    m_closeController->closeNotification().onNotify(this, [this]() {
        ALOGI("[AboutDebug] PopupView: closeNotification notified -> calling close(true), this=%p", this);
        close(true);
    });
}

void PopupView::componentComplete()
{
    init();
}

bool PopupView::eventFilter(QObject* watched, QEvent* event)
{
    if (QEvent::UpdateRequest == event->type()
        || (event->type() == QEvent::Move && watched == mainWindow()->qWindow())) {
        repositionWindowIfNeed();
    }

    return QObject::eventFilter(watched, event);
}

QWindow* PopupView::qWindow() const
{
    return m_window ? m_window->qWindow() : nullptr;
}

void PopupView::open()
{
    if ((m_openPolicies & OpenPolicy::OpenOnContentReady) && !m_isContentReady) {
        m_shouldOpenOnReady = true;
        return;
    }

    doOpen();
}

void PopupView::beforeOpen()
{
}

void PopupView::doOpen()
{
    ALOGI("[AboutDebug] PopupView::doOpen ENTER, title: %s, isDialog: %d, modal: %d, resizable: %d, frameless: %d",
          m_title.toStdString().c_str(),
          isDialog(), m_modal, m_resizable, m_frameless);
    if (isOpened()) {
        ALOGI("[AboutDebug] PopupView::doOpen already opened, repositioning");
        repositionWindowIfNeed();
        return;
    }

    IF_ASSERT_FAILED(m_window) {
        ALOGE("[AboutDebug] PopupView::doOpen m_window is null!");
        return;
    }

    beforeOpen();

    updateGeometry();

    if (!isDialog()) {
        updateContentPosition();
    }

    if (isDialog()) {
        QWindow* qWindow = m_window->qWindow();
        IF_ASSERT_FAILED(qWindow) {
            ALOGE("[AboutDebug] PopupView::doOpen qWindow is null!");
            return;
        }

        qWindow->setTitle(m_title);

        if (m_alwaysOnTop) {
#ifdef Q_OS_MAC
            auto updateStayOnTopHint = [this]() {
                bool stay = qApp->applicationState() == Qt::ApplicationActive;
                m_window->qWindow()->setFlag(Qt::WindowStaysOnTopHint, stay);
            };
            updateStayOnTopHint();
            connect(qApp, &QApplication::applicationStateChanged, this, updateStayOnTopHint);
#endif
        } else {
            qWindow->setModality(m_modal ? Qt::ApplicationModal : Qt::NonModal);
        }

        qWindow->setFlag(Qt::FramelessWindowHint, m_frameless);
#ifdef MUSE_MODULE_UI_DISABLE_MODALITY
        qWindow->setModality(Qt::NonModal);
#endif
        m_window->setResizable(m_resizable);
    }

    resolveNavigationParentControl();

    QScreen* screen = resolveScreen();
    QRect vg = viewGeometry();
    QRect sg = screen ? screen->geometry() : QRect();
    ALOGI("[AboutDebug] about to call m_window->show, viewGeometry: (%d,%d %dx%d), screen: (%d,%d %dx%d), activateFocus: %d",
          vg.x(), vg.y(), vg.width(), vg.height(),
          sg.x(), sg.y(), sg.width(), sg.height(),
          !(m_openPolicies & OpenPolicy::NoActivateFocus));
    m_window->show(screen, viewGeometry(), !(m_openPolicies & OpenPolicy::NoActivateFocus));
    ALOGI("[AboutDebug] m_window->show returned, isOpened: %d", isOpened());

    m_globalPos = QPointF(); // invalidate

#ifdef Q_OS_ANDROID
    //! NOTE: On Android, the dialog's contentWidth/contentHeight may be
    //! incorrect (too small) when updateGeometry() runs before show(),
    //! because QML layout hasn't completed yet. After show(), the actual
    //! window size becomes available. Re-center the dialog using the actual
    //! window size to fix the touch coordinate mismatch — the dialog was
    //! positioned using the wrong initial size, causing it to appear
    //! off-center (e.g. 64px too low for the save prompt dialog).
    if (isDialog()) {
        QTimer::singleShot(0, this, [this]() {
            if (!isOpened() || !m_window) {
                return;
            }
            QWindow* qWindow = m_window->qWindow();
            if (!qWindow) {
                return;
            }
            QRect actualGeo = qWindow->geometry();
            if (actualGeo.isEmpty()) {
                return;
            }
            QScreen* scr = resolveScreen();
            QRect refRect = scr ? scr->availableGeometry() : QRect();
            if (refRect.isEmpty()) {
                return;
            }
            QPoint newPos(
                refRect.x() + (refRect.width() - actualGeo.width()) / 2,
                refRect.y() + (refRect.height() - actualGeo.height()) / 2);
            if (newPos != actualGeo.topLeft()) {
                qWindow->setPosition(newPos);
                ALOGI("[DialogGeo] recenter after show: (%d,%d) -> (%d,%d), size=(%dx%d)",
                      actualGeo.x(), actualGeo.y(), newPos.x(), newPos.y(),
                      actualGeo.width(), actualGeo.height());
            }
        });
    }
#endif

    if (!isDialog()) {
        if (!m_closeController) {
            initCloseController();
        }

        m_closeController->setActive(true);
    }

    qApp->installEventFilter(this);

    emit isOpenedChanged();
    emit opened();
    ALOGI("[AboutDebug] PopupView::doOpen EXIT, opened signal emitted");
}

void PopupView::onHidden()
{
    emit isOpenedChanged();
    emit closed(m_forceClosed);
}

void PopupView::close(bool force)
{
    ALOGI("[AboutDebug] PopupView::close ENTER, force=%d, isOpened=%d, m_window=%p",
          force, isOpened(), m_window ? m_window->isVisible() : false);
    if (!isOpened()) {
        ALOGI("[AboutDebug] PopupView::close: not opened, returning");
        return;
    }

    IF_ASSERT_FAILED(m_window) {
        return;
    }

    if (m_closeController) {
        m_closeController->setActive(false);
    }

    qApp->removeEventFilter(this);

    m_forceClosed = force;
    m_window->close();

    activateNavigationParentControl();
    ALOGI("[AboutDebug] PopupView::close EXIT");
}

void PopupView::toggleOpened()
{
    if (isOpened()) {
        close();
    } else {
        open();
    }
}

void PopupView::setParentWindow(QWindow* window)
{
    m_window->setParentWindow(window);
}

bool PopupView::isOpened() const
{
    return m_window ? m_window->isVisible() : false;
}

PopupView::OpenPolicies PopupView::openPolicies() const
{
    return m_openPolicies;
}

PopupView::ClosePolicies PopupView::closePolicies() const
{
    return m_closePolicies;
}

PopupView::Placement PopupView::placement() const
{
    return m_placement;
}

bool PopupView::activateParentOnClose() const
{
    return m_activateParentOnClose;
}

PopupView::FocusPolicies PopupView::focusPolicies() const
{
    return m_focusPolicies;
}

muse::ui::INavigationControl* PopupView::navigationParentControl() const
{
    return m_navigationParentControl;
}

void PopupView::setNavigationParentControl(ui::INavigationControl* navigationParentControl)
{
    if (m_navigationParentControl == navigationParentControl) {
        return;
    }

    m_navigationParentControl = navigationParentControl;
    emit navigationParentControlChanged(m_navigationParentControl);
}

void PopupView::setContentItem(QQuickItem* content)
{
    if (m_contentItem == content) {
        return;
    }

    m_contentItem = content;
    emit contentItemChanged();
}

QQuickItem* PopupView::contentItem() const
{
    return m_contentItem;
}

int PopupView::contentWidth() const
{
    return m_contentWidth;
}

void PopupView::setContentWidth(int contentWidth)
{
    if (m_contentWidth == contentWidth) {
        return;
    }

    m_contentWidth = contentWidth;
    emit contentWidthChanged();
}

int PopupView::contentHeight() const
{
    return m_contentHeight;
}

void PopupView::setContentHeight(int contentHeight)
{
    if (m_contentHeight == contentHeight) {
        return;
    }

    m_contentHeight = contentHeight;
    emit contentHeightChanged();
}

QWindow* PopupView::window() const
{
    return qWindow();
}

qreal PopupView::localX() const
{
    return m_localPos.x();
}

qreal PopupView::localY() const
{
    return m_localPos.y();
}

QRect PopupView::geometry() const
{
    return m_window->geometry();
}

void PopupView::setLocalX(qreal x)
{
    if (qFuzzyCompare(m_localPos.x(), x)) {
        return;
    }

    m_localPos.setX(x);
    emit xChanged(x);

    repositionWindowIfNeed();
}

void PopupView::setLocalY(qreal y)
{
    if (qFuzzyCompare(m_localPos.y(), y)) {
        return;
    }

    m_localPos.setY(y);
    emit yChanged(y);

    repositionWindowIfNeed();
}

void PopupView::setOpenPolicies(PopupView::OpenPolicies openPolicies)
{
    if (m_openPolicies == openPolicies) {
        return;
    }

    m_openPolicies = openPolicies;

    if (m_closeController) {
        m_closeController->setPopupHasFocus(!(m_openPolicies & OpenPolicy::NoActivateFocus));
    }

    emit openPoliciesChanged(m_openPolicies);
}

void PopupView::repositionWindowIfNeed()
{
    if (isOpened() && !isDialog()) {
        m_globalPos = QPointF();
        updateGeometry();
        updateContentPosition();
        m_window->setPosition(m_globalPos.toPoint());
        m_globalPos = QPoint();
    }
}

void PopupView::setClosePolicies(ClosePolicies closePolicies)
{
    if (m_closePolicies == closePolicies) {
        return;
    }

    ALOGI("[SubMenuDebug] PopupView::setClosePolicies this=%p old=%d new=%d",
          this, static_cast<int>(m_closePolicies), static_cast<int>(closePolicies));

    m_closePolicies = closePolicies;

    if (m_closeController) {
        m_closeController->setIsCloseOnPressOutsideParent(closePolicies & ClosePolicy::CloseOnPressOutsideParent);
    }

    emit closePoliciesChanged(closePolicies);
}

void PopupView::setPlacement(Placement placement)
{
    if (m_placement == placement) {
        return;
    }

    m_placement = placement;
    emit placementChanged(placement);
}

void PopupView::setObjectId(QString objectId)
{
    if (m_objectId == objectId) {
        return;
    }

    m_objectId = objectId;
    emit objectIdChanged(m_objectId);
}

QString PopupView::objectId() const
{
    return m_objectId;
}

QString PopupView::title() const
{
    return m_title;
}

void PopupView::setTitle(QString title)
{
    if (m_title == title) {
        return;
    }

    m_title = title;
    if (qWindow()) {
        qWindow()->setTitle(title);
    }

    emit titleChanged(m_title);
}

bool PopupView::modal() const
{
    return m_modal;
}

void PopupView::setModal(bool modal)
{
    if (m_modal == modal) {
        return;
    }

    m_modal = modal;
    emit modalChanged(m_modal);
}

bool PopupView::frameless() const
{
    return m_frameless;
}

void PopupView::setFrameless(bool frameless)
{
    if (m_frameless == frameless) {
        return;
    }

    m_frameless = frameless;
    emit framelessChanged(m_frameless);
}

bool PopupView::resizable() const
{
    return m_window ? m_window->resizable() : m_resizable;
}

void PopupView::setResizable(bool resizable)
{
    if (this->resizable() == resizable) {
        return;
    }

    m_resizable = resizable;
    if (m_window) {
        m_window->setResizable(m_resizable);
    }
    emit resizableChanged(m_resizable);
}

bool PopupView::alwaysOnTop() const
{
    return m_alwaysOnTop;
}

void PopupView::setAlwaysOnTop(bool alwaysOnTop)
{
    if (m_alwaysOnTop == alwaysOnTop) {
        return;
    }

    m_alwaysOnTop = alwaysOnTop;
    emit alwaysOnTopChanged();
}

void PopupView::setRet(QVariantMap ret)
{
    if (m_ret == ret) {
        return;
    }

    m_ret = ret;
    emit retChanged(m_ret);
}

void PopupView::setOpensUpward(bool opensUpward)
{
    if (m_opensUpward == opensUpward) {
        return;
    }

    m_opensUpward = opensUpward;
    emit opensUpwardChanged(m_opensUpward);
}

void PopupView::setArrowX(int arrowX)
{
    if (m_arrowX == arrowX) {
        return;
    }

    m_arrowX = arrowX;
    emit arrowXChanged(m_arrowX);
}

void PopupView::setPadding(int padding)
{
    if (m_padding == padding) {
        return;
    }

    m_padding = padding;
    emit paddingChanged(m_padding);
}

void PopupView::setShowArrow(bool showArrow)
{
    if (m_showArrow == showArrow) {
        return;
    }

    m_showArrow = showArrow;
    emit showArrowChanged(m_showArrow);
}

void PopupView::setAnchorItem(QQuickItem* anchorItem)
{
    if (m_anchorItem == anchorItem) {
        return;
    }

    m_anchorItem = anchorItem;
    emit anchorItemChanged(m_anchorItem);
}

void PopupView::setActivateParentOnClose(bool activateParentOnClose)
{
    if (m_activateParentOnClose == activateParentOnClose) {
        return;
    }

    m_activateParentOnClose = activateParentOnClose;
    emit activateParentOnCloseChanged(m_activateParentOnClose);
}

void PopupView::setFocusPolicies(const FocusPolicies& policies)
{
    if (m_focusPolicies == policies) {
        return;
    }

    m_focusPolicies = policies;
    emit focusPoliciesChanged();
}

QVariantMap PopupView::ret() const
{
    return m_ret;
}

bool PopupView::opensUpward() const
{
    return m_opensUpward;
}

int PopupView::arrowX() const
{
    return m_arrowX;
}

int PopupView::padding() const
{
    return m_padding;
}

bool PopupView::showArrow() const
{
    return m_showArrow;
}

QQuickItem* PopupView::anchorItem() const
{
    return m_anchorItem;
}

void PopupView::setErrCode(Ret::Code code)
{
    QVariantMap ret;
    ret["errcode"] = static_cast<int>(code);
    setRet(ret);
}

QScreen* PopupView::resolveScreen() const
{
    const QQuickItem* parent = parentItem();
    const QWindow* parentWindow = parent ? parent->window() : nullptr;
    QScreen* screen = parentWindow ? parentWindow->screen() : nullptr;

    if (!screen) {
        screen = QGuiApplication::primaryScreen();
    }

    return screen;
}

QRect PopupView::currentScreenGeometry() const
{
    QScreen* screen = resolveScreen();
    return mainWindow()->isFullScreen() ? screen->geometry() : screen->availableGeometry();
}

void PopupView::updateGeometry()
{
    const QQuickItem* parent = parentItem();
    IF_ASSERT_FAILED(parent) {
        return;
    }

    QPointF parentTopLeft = parent->mapToGlobal(QPoint(0, 0));

    if (m_globalPos.isNull()) {
        m_globalPos = parentTopLeft + m_localPos;
    }

    QRectF anchorRect = anchorGeometry();
    QRectF viewRect = viewGeometry();

    auto movePos = [this, &viewRect](qreal x, qreal y) {
        m_globalPos.setX(x);
        m_globalPos.setY(y);

        viewRect.moveTopLeft(m_globalPos);
    };

    bool canFitAbove = viewRect.height() < parentTopLeft.y();
    bool canFitBelow = viewRect.bottom() < anchorRect.bottom();

    if (placement() == Placement::PreferAbove && canFitAbove) {
        movePos(m_globalPos.x(), parentTopLeft.y() - viewRect.height());
        setOpensUpward(true);
    } else if (placement() == Placement::PreferBelow && canFitBelow) {
        movePos(m_globalPos.x(), parentTopLeft.y() + parent->height());
    } else if (!canFitBelow) {
        if (canFitAbove) {
            // move to the top of the parent
            movePos(m_globalPos.x(), parentTopLeft.y() - viewRect.height());
            setOpensUpward(true);
        } else {
            // move to the right of the parent and move to top to an area that doesn't fit
            movePos(parentTopLeft.x() + parent->width(), m_globalPos.y() - (viewRect.bottom() - anchorRect.bottom()) + padding());
        }
    }

    if (viewRect.left() < anchorRect.left()) {
        // move to the right to an area that doesn't fit
        movePos(m_globalPos.x() + anchorRect.left() - viewRect.left(), m_globalPos.y());
    }

    if (viewRect.right() > anchorRect.right()) {
        // move to the left to an area that doesn't fit
        movePos(m_globalPos.x() - (viewRect.right() - anchorRect.right()), m_globalPos.y());
    }

    if (!showArrow()) {
        movePos(m_globalPos.x() - padding(), m_globalPos.y());
    }
}

void PopupView::updateContentPosition()
{
    if (showArrow()) {
        const QQuickItem* parent = parentItem();
        IF_ASSERT_FAILED(parent) {
            return;
        }

        QPointF parentTopLeft = parent->mapToGlobal(QPoint(0, 0));

        QRect viewGeometry = this->viewGeometry();
        QPointF viewTopLeft = QPointF(viewGeometry.x(), viewGeometry.y());
        QPointF viewTopRight = QPointF(viewGeometry.x() + viewGeometry.width(), viewGeometry.y());

        if (parentTopLeft.x() < viewTopLeft.x() || parentTopLeft.x() > viewTopRight.x()) {
            setArrowX(viewGeometry.width() / 2);
        } else {
            setArrowX(parentTopLeft.x() + (parent->width() / 2) - m_globalPos.x());
        }
    }
}

QRect PopupView::viewGeometry() const
{
    return QRect(m_globalPos.toPoint(), contentItem()->size().toSize());
}

QRectF PopupView::anchorGeometry() const
{
    QRectF geometry = currentScreenGeometry();
    if (m_anchorItem) {
        QPointF anchorItemTopLeft = m_anchorItem->mapToGlobal(QPoint(0, 0));
        geometry &= QRectF(anchorItemTopLeft, m_anchorItem->size());
    }

    return geometry;
}

void PopupView::resolveNavigationParentControl()
{
    ui::INavigationControl* ctrl = navigationController()->activeControl();
    setNavigationParentControl(ctrl);

    //! NOTE At the moment we have only qml navigation controls
    QObject* qmlCtrl = dynamic_cast<QObject*>(ctrl);

    if (qmlCtrl) {
        connect(qmlCtrl, &QObject::destroyed, this, [this]() {
            setNavigationParentControl(nullptr);
        });

        setParentWindow(ctrl->window());
    }
}

void PopupView::activateNavigationParentControl()
{
    if (m_activateParentOnClose && m_navigationParentControl) {
        m_navigationParentControl->requestActive();
    }
}

QQmlEngine* PopupView::engine() const
{
    if (m_engine) {
        return m_engine;
    }

    return qmlEngine(this);
}

bool PopupView::isContentReady() const
{
    return m_isContentReady;
}

void PopupView::setIsContentReady(bool ready)
{
    if (m_isContentReady == ready) {
        return;
    }

    m_isContentReady = ready;
    emit isContentReadyChanged();
}
