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
#include "popupwindow_qquickview.h"

#include <QTimer>
#include <QMouseEvent>
#include <QKeyEvent>
#include <QTouchEvent>
#include <QGuiApplication>
#include <QScreen>
#include <QCoreApplication>

#include "log.h"

#ifdef Q_OS_ANDROID
#include <android/log.h>
#include <QJniObject>
#include <QJniEnvironment>
//! HACK: Qt 私有头文件,用于修正 Qt::Popup 子窗口的触摸坐标偏移
//! CMakeLists.txt 中通过 MODULE_INCLUDE_PRIVATE = Qt6Gui_PRIVATE_INCLUDE_DIRS
//! 添加了 Qt 私有头文件包含路径
#include <QtGui/private/qeventpoint_p.h>
#define ALOGI(...) __android_log_print(ANDROID_LOG_INFO, "muses_go", __VA_ARGS__)

//! 查询 Android 状态栏高度（物理像素），返回逻辑像素值
static qreal getStatusBarHeightLogical(qreal dpr)
{
    QJniObject activity = QJniObject::callStaticObjectMethod(
        "org/qtproject/qt/android/QtNative",
        "activity",
        "()Landroid/app/Activity;");
    if (!activity.isValid()) {
        return 0.0;
    }

    QJniObject resources = activity.callObjectMethod(
        "getResources", "()Landroid/content/res/Resources;");
    if (!resources.isValid()) {
        return 0.0;
    }

    QJniObject name = QJniObject::fromString("status_bar_height");
    QJniObject defType = QJniObject::fromString("dimen");
    QJniObject defPackage = QJniObject::fromString("android");
    jint resourceId = resources.callMethod<jint>(
        "getIdentifier",
        "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)I",
        name.object<jstring>(), defType.object<jstring>(), defPackage.object<jstring>());

    if (resourceId == 0) {
        return 0.0;
    }

    jint heightPx = resources.callMethod<jint>(
        "getDimensionPixelSize", "(I)I", resourceId);

    ALOGI("[DialogGeo] status_bar_height = %d px (physical), dpr = %.2f, logical = %.1f",
          heightPx, dpr, static_cast<qreal>(heightPx) / dpr);

    return static_cast<qreal>(heightPx) / dpr;
}

//! 查询窗口根 View 在屏幕上的实际位置（物理像素）
static void logActualWindowPositionOnScreen()
{
    QJniEnvironment env;
    JNIEnv* jenv = env.jniEnv();
    if (!jenv) {
        return;
    }

    QJniObject activity = QJniObject::callStaticObjectMethod(
        "org/qtproject/qt/android/QtNative",
        "activity",
        "()Landroid/app/Activity;");
    if (!activity.isValid()) {
        return;
    }

    QJniObject window = activity.callObjectMethod("getWindow", "()Landroid/view/Window;");
    if (!window.isValid()) {
        return;
    }

    QJniObject decorView = window.callObjectMethod("getDecorView", "()Landroid/view/View;");
    if (!decorView.isValid()) {
        return;
    }

    jintArray intArray = jenv->NewIntArray(2);
    if (!intArray) {
        return;
    }
    decorView.callMethod<void>("getLocationOnScreen", "([I)V", intArray);

    jint* loc = jenv->GetIntArrayElements(intArray, nullptr);
    if (loc) {
        ALOGI("[DialogGeo] ACTUAL DecorView screen pos = (%d, %d) physical", loc[0], loc[1]);
        jenv->ReleaseIntArrayElements(intArray, loc, JNI_ABORT);
    }
    jenv->DeleteLocalRef(intArray);
}



//! 计算 TYPE_APPLICATION_PANEL 弹窗的 system_inset。
//!
//! 根因分析(实测验证, 日志数据):
//! Qt Android 对 Qt::Popup 子窗口的 QTouchEvent, 其 globalPosition 公式为:
//!   globalPosition = true_screen + winGeo - statusBar
//! 其中:
//!   - true_screen: 触摸点的真实屏幕坐标(逻辑像素)
//!   - winGeo: m_view->geometry() 的位置
//!   - statusBar: 状态栏高度(逻辑像素)
//!
//! 实测验证(日志):
//!   globalPos=(685.7, 513.3) winGeo=(321,175) statusBar=30
//!   偏移 = globalPos - true_screen = (291, 145) = (winGeo.x-sb, winGeo.y-sb) ✓
//!
//! 修正公式:
//!   correctGlobal = globalPosition - winGeo + statusBar = true_screen
//!   correctPos    = correctGlobal - winGeo = true_local
//!
//! X 和 Y 方向的 inset 都是 statusBar 高度:
//!   - DecorView 内容区域四周都有 padding = statusBar
//!   - MotionEvent.getX/Y() 返回相对于 padding 后内容区域的坐标
//!   - Qt 误将其当作全局坐标, 导致偏移 = winGeo - statusBar
//!
//! 返回逻辑像素坐标 (physical / dpr)
//! (getContentViewPosition 已移除, 改用 getStatusBarHeightLogical 直接获取 statusBar 高度)
#else
#define ALOGI(...) do {} while(0)
#endif

using namespace muse::uicomponents;

PopupWindow_QQuickView::PopupWindow_QQuickView(const modularity::ContextPtr& iocCtx, QObject* parent)
    : IPopupWindow(parent), muse::Injectable(iocCtx)
{
    setObjectName("PopupWindow");
}

PopupWindow_QQuickView::~PopupWindow_QQuickView()
{
    delete m_view;
}

void PopupWindow_QQuickView::init(QQmlEngine* engine, bool isDialogMode, bool isFrameless)
{
    m_isDialogMode = isDialogMode;
    QQuickWindow::setDefaultAlphaBuffer(!isDialogMode);

    //! NOTE: do not set the window when constructing the view
    //! This causes different bugs on different OS (e.g., no transparency for popups on windows)
    m_view = new QQuickView(engine, nullptr);

    //! NOTE: We must set the parent
    //! Otherwise, the garbage collector may take ownership of the view and destroy it when we don't expect it
    m_view->QObject::setParent(this);

    m_view->setObjectName("PopupWindow_QQuickView");
    m_view->setResizeMode(QQuickView::SizeRootObjectToView);

    //! NOTE It is important that there is a connection to this signal with an error,
    //! otherwise the default action will be performed - displaying a message and terminating.
    //! We will not be able to switch to another backend.
    QObject::connect(m_view, &QQuickWindow::sceneGraphError, this, [](QQuickWindow::SceneGraphError, const QString& msg) {
        LOGE() << "[PopupWindow] scene graph error: " << msg;
    });

    // dialog
    if (isDialogMode) {
#ifdef Q_OS_ANDROID
        //! NOTE: On Android, Qt::Dialog windows are positioned by the Android
        //! window manager BELOW the status bar, creating a Y offset that causes
        //! touch coordinates to be wrong. Qt::Popup windows use TYPE_APPLICATION_PANEL
        //! which is positioned at exact coordinates (no offset).
        //!
        //! Qt::Popup normally auto-closes when clicking outside. We prevent this
        //! by intercepting QEvent::Close in the event filter (see below).
        //! The Back button is handled via KeyPress detection.
        //!
        //! NOTE: 不使用 Qt::BypassWindowManagerHint。该标志是为 Linux/Gnome 添加的,
        //! 在 Android 上会导致 QTouchEvent 的 scenePosition 返回全局屏幕坐标
        //! 而非窗口相对坐标,造成手指触摸偏移 = 窗口位置。
        m_view->setFlags(Qt::Popup
                         | Qt::FramelessWindowHint
                         | Qt::NoDropShadowWindowHint);
#else
        m_view->setFlags(Qt::Dialog);
#endif
        m_view->setIcon(QIcon(uiConfiguration()->appIconPath().toString()));

        if (isFrameless) {
            m_view->setColor(QColor(Qt::transparent));
        } else {
            auto updateBackgroundColor = [this]() {
                if (!m_view) {
                    return;
                }

                QString bgColorStr = uiConfiguration()->currentTheme().values.value(ui::BACKGROUND_PRIMARY_COLOR).toString();
                m_view->setColor(QColor(bgColorStr));
            };

            uiConfiguration()->currentThemeChanged().onNotify(this, updateBackgroundColor);

            updateBackgroundColor();
        }
    }
    // popup
    else {
        Qt::WindowFlags flags(
#if defined(Q_OS_WIN) || defined(Q_OS_MACOS)
            Qt::Tool
#else
            Qt::Popup // Popups can't be Qt::Tool on Linux Wayland, or they can't be relatvely positioned.
#endif
            | Qt::FramelessWindowHint            // Without border
            | Qt::NoDropShadowWindowHint         // Without system shadow
#ifndef Q_OS_ANDROID
            //! NOTE: BypassWindowManagerHint 是为 Linux/Gnome 添加的。
            //! 在 Android 上会导致 QTouchEvent 的 scenePosition 返回全局坐标
            //! 而非窗口相对坐标,造成手指触摸偏移。
            | Qt::BypassWindowManagerHint        // Otherwise, it does not work correctly on Gnome (Linux) when resizing)
#endif
            );

        m_view->setFlags(flags);
        m_view->setColor(QColor(Qt::transparent));
    }

    // TODO: Can't use new `connect` syntax because the QQuickView::closing
    // has a parameter of type QQuickCloseEvent, which is not public, so we
    // can't include any header for it and it will always be an incomplete
    // type, which is not allowed for the new `connect` syntax.
    //connect(m_view, &QQuickWindow::closing, this, &PopupWindow_QQuickView::aboutToClose);
    connect(m_view, SIGNAL(closing(QQuickCloseEvent*)), this, SIGNAL(aboutToClose(QQuickCloseEvent*)));

    m_view->installEventFilter(this);

#ifdef Q_OS_ANDROID
    //! 窗口位置变化时 (包括拖动) 更新触摸修正, 确保拖动后点击仍然准确。
    connect(m_view, &QWindow::xChanged, this, [this](int) { updateTouchCorrection(); });
    connect(m_view, &QWindow::yChanged, this, [this](int) { updateTouchCorrection(); });
#endif
}

void PopupWindow_QQuickView::setContent(QQmlComponent* component, QQuickItem* item)
{
    m_view->setContent(QUrl(), component, item);
    m_view->setObjectName(item->objectName() + "_(PopupWindow_QQuickView)");

    connect(item, &QQuickItem::implicitWidthChanged, this, [this, item]() {
        if (!m_view->isVisible()) {
            return;
        }
        if (item->implicitWidth() != m_view->width()) {
            updateSize(QSize(item->implicitWidth(), item->implicitHeight()));
        }
    });

    connect(item, &QQuickItem::implicitHeightChanged, this, [this, item]() {
        if (!m_view->isVisible()) {
            return;
        }
        if (item->implicitHeight() != m_view->height()) {
            updateSize(QSize(item->implicitWidth(), item->implicitHeight()));
        }
    });
}

void PopupWindow_QQuickView::forceActiveFocus()
{
    if (!m_view) {
        return;
    }

    m_view->setFlags(m_view->flags() & (~Qt::WindowDoesNotAcceptFocus));
    m_view->requestActivate();

    QQuickItem* rootObject = m_view->rootObject();
    if (!rootObject) {
        return;
    }

    if (!rootObject->hasActiveFocus()) {
        rootObject->forceActiveFocus();
    }
}

#ifdef Q_OS_ANDROID
void PopupWindow_QQuickView::updateTouchCorrection()
{
    if (!m_view) return;
    QRect wg = m_view->geometry();
    qreal dpr = m_view->devicePixelRatio();
    if (m_systemInsetY > 0.5 && wg.width() > 0 && wg.height() > 0 && dpr > 0.5) {
        //! Qt Android 对 Qt::Popup (TYPE_APPLICATION_PANEL) 窗口的 QTouchEvent 坐标 bug:
        //!
        //! Qt 的 globalPosition 计算混用了物理像素和逻辑像素:
        //!   globalPosition = (raw_physical + winGeo_logical) / dpr - (0, statusBar)
        //! 其中 winGeo_logical 是 m_view->geometry() (逻辑像素),
        //! raw_physical 是 MotionEvent.getRawX/Y() (物理像素)。
        //! Qt 误把逻辑像素的 winGeo 当物理像素一起除了 dpr。
        //!
        //! 导致 position (窗口相对) = globalPosition - winGeo 偏移:
        //!   position = raw/dpr + winGeo/dpr - (0,sb) - winGeo
        //!            = raw/dpr - winGeo*(1 - 1/dpr) - (0,sb)
        //! 正确的 position 应为:
        //!   correctPos = raw/dpr - winGeo
        //!
        //! 修正:
        //!   correction = correctPos - position
        //!              = -winGeo*(1 - 1/dpr) + (0,sb) ... 不对, 重新推导:
        //!   correction = (raw/dpr - winGeo) - (raw/dpr - winGeo*(1-1/dpr) - (0,sb))
        //!              = -winGeo + winGeo - winGeo/dpr + (0,sb)
        //!              = -winGeo/dpr + (0, statusBar)
        //!
        //! 最终公式 (X, Y 分量):
        //!   corrX = -winGeo.x / dpr
        //!   corrY = -winGeo.y / dpr
        //!
        //! 注意: Y 方向不加 statusBar。虽然 globalPosition 公式中 Y 有 -statusBar 项,
        //! 但 correctPos = correctGlobal - winGeo 还需要再减 statusBar (因为 Android
        //! 状态栏覆盖窗口顶部, 窗口实际可见区域从 winGeo.y + statusBar 开始)。
        //! 两者抵消: correction.y = -winGeo.y/dpr + sb - sb = -winGeo.y/dpr
        //!
        //! 实测验证: 用户反馈此公式下所有窗口统一向下偏移约一个状态栏高度,
        //! 去掉 +statusBar 后偏移消除。
        m_touchCorrection = QPointF(-wg.x() / dpr, -wg.y() / dpr);
        m_correctionGeo = wg;
        m_touchCorrectionValid = true;
        ALOGI("[TOUCH_CORR] Updated: corr=(%.1f,%.1f) winGeo=(%d,%d %dx%d) dpr=%.2f sb=%.1f",
              m_touchCorrection.x(), m_touchCorrection.y(),
              wg.x(), wg.y(), wg.width(), wg.height(), dpr, m_systemInsetY);
    }
}
#endif

void PopupWindow_QQuickView::show(QScreen* screen, QRect geometry, bool activateFocus)
{
    QRect sg = screen ? screen->geometry() : QRect();
    ALOGI("[AboutDebug] PopupWindow_QQuickView::show ENTER, geometry: (%d,%d %dx%d), screen: (%d,%d %dx%d), activateFocus: %d",
          geometry.x(), geometry.y(), geometry.width(), geometry.height(),
          sg.x(), sg.y(), sg.width(), sg.height(), activateFocus);
    m_view->setGeometry(geometry);
    m_view->setScreen(screen);

    m_activeFocusOnParentOnClose = activateFocus;

#ifdef Q_OS_ANDROID
    //! 公式法无需学习, 不需要重置状态。correction 在每次触摸时动态计算。
#endif

    if (!activateFocus) {
        m_view->setFlag(Qt::WindowDoesNotAcceptFocus);
    }

    QWindow* parent = m_parentWindow ? m_parentWindow : interactiveProvider()->topWindow();
    m_view->setTransientParent(parent);
    ALOGI("[AboutDebug] setTransientParent: %p, parent isVisible: %d",
          parent, parent ? parent->isVisible() : false);

    //! NOTE: 在 Android 上,主窗口 visibility 会在窗口转场/应用状态切换时短暂变为 false,
    //!       若连接 visibleChanged 信号,会误触发 close() 导致对话框来不及显示就被关闭。
    //!       因此 Android 上跳过此连接,依赖用户主动关闭。
    //!       桌面端保留此逻辑用于主窗口关闭时同步关闭子对话框。
#ifndef Q_OS_ANDROID
    connect(parent, &QWindow::visibleChanged, this, [this](){
        if (!m_view->transientParent() || !m_view->transientParent()->isVisible()) {
            close();
        }
    }, Qt::UniqueConnection);
#endif

    ALOGI("[AboutDebug] about to call m_view->show()");
    ALOGI("[DialogGeo] BEFORE show: requested geometry = (%d,%d %dx%d), frameGeometry = (%d,%d %dx%d)",
          geometry.x(), geometry.y(), geometry.width(), geometry.height(),
          m_view->frameGeometry().x(), m_view->frameGeometry().y(),
          m_view->frameGeometry().width(), m_view->frameGeometry().height());
    m_view->show();
    QRect vg = m_view->geometry();
    ALOGI("[DialogGeo] AFTER show: m_view->geometry() = (%d,%d %dx%d), frameGeometry = (%d,%d %dx%d)",
          vg.x(), vg.y(), vg.width(), vg.height(),
          m_view->frameGeometry().x(), m_view->frameGeometry().y(),
          m_view->frameGeometry().width(), m_view->frameGeometry().height());

#ifdef Q_OS_ANDROID
    //! NOTE: Android 上 Qt::Dialog 窗口的 geometry 使用 ContentView 坐标系(不含状态栏),
    //! 但触摸事件的 globalPosition 使用屏幕坐标系(含状态栏)。
    //! 这导致 Qt 计算的 local Y = globalPos - windowGeometry 比实际大一个状态栏高度,
    //! 使触摸点击落在视觉目标下方。
    //!
    //! 之前的方案:调用 setGeometry() 更新 Qt 缓存 → 失败!setGeometry() 会同时移动
    //! 窗口和缓存,偏移量不变。
    //!
    //! 正确方案:在 eventFilter 中拦截鼠标/触摸事件,减去状态栏高度后再分发给 QML。
    //! 参见 eventFilter 中的实现。
    if (m_isDialogMode) {
        qreal dpr = m_view->devicePixelRatio();
        m_statusBarOffset = getStatusBarHeightLogical(dpr);
        ALOGI("[DialogGeo] Dialog mode: Qt cache Y=%d, m_statusBarOffset=%.1f, ACTUAL window Y should be=%.1f",
              vg.y(), m_statusBarOffset, vg.y() + m_statusBarOffset);
        ALOGI("[DialogGeo] logActualWindowPositionOnScreen():");
        logActualWindowPositionOnScreen();
    }

    //! NOTE: 立即设置 statusBar inset 并计算触摸修正。
    //! 菜单(popup模式)弹出后用户可能立即触摸,如果 inset=0 会导致修正公式错误。
    //! getStatusBarHeightLogical() 返回 statusBar 高度, 不依赖窗口位置,
    //! 可以在 show() 时立即调用。
    {
        qreal dpr = m_view->devicePixelRatio();
        m_systemInsetY = getStatusBarHeightLogical(dpr);
        ALOGI("[INSET] show() immediate: statusBar = %.1f, mode=%s",
              m_systemInsetY, m_isDialogMode ? "dialog" : "popup");
        updateTouchCorrection();
    }
#endif

    //! NOTE: 延迟 100ms 后再次检查 geometry,看 Qt 平台插件是否在 show() 后修改了位置。
    QTimer::singleShot(100, this, [this]() {
        if (!m_view) return;
        QRect g = m_view->geometry();
        ALOGI("[DialogGeo] 100ms LATER: m_view->geometry() = (%d,%d %dx%d)",
              g.x(), g.y(), g.width(), g.height());
#ifdef Q_OS_ANDROID
        qreal dpr = m_view->devicePixelRatio();
        ALOGI("[DialogGeo] 100ms LATER: dpr = %.2f, winGeo physical = (%d,%d %dx%d)",
              dpr,
              static_cast<int>(g.x() * dpr),
              static_cast<int>(g.y() * dpr),
              static_cast<int>(g.width() * dpr),
              static_cast<int>(g.height() * dpr));

        //! 重新查询 statusBar 高度并更新触摸修正 (geometry 已稳定)
        m_systemInsetY = getStatusBarHeightLogical(dpr);
        ALOGI("[INSET] 100ms: statusBar = %.1f, Qt geo = (%d, %d)",
              m_systemInsetY, g.x(), g.y());
        updateTouchCorrection();
#endif
    });

#ifdef Q_OS_ANDROID
    //! NOTE: On Android, newly shown dialog windows may not appear above the
    //! main window without an explicit raise(). This ensures dialogs (like the
    //! About dialog) are visible on top after showing.
    m_view->raise();
    ALOGI("[AboutDebug] Android: m_view->raise() called");
#endif

    if (activateFocus) {
        m_view->requestActivate();
        ALOGI("[AboutDebug] requestActivate called");
    }

    QQuickItem* item = m_view->rootObject();
    QSize initialSize(item ? item->implicitWidth() : 0, item ? item->implicitHeight() : 0);
    ALOGI("[AboutDebug] rootObject: %p, initialSize: (%dx%d)", item, initialSize.width(), initialSize.height());

    //! NOTE: Only call updateSize if the implicit size is already valid.
    //! On Android (and other platforms), QML layout may not have completed
    //! by the time we reach here, leaving implicitWidth/Height at 0.
    //! Calling updateSize with a 0x0 size on a non-resizable window would
    //! set min/max to 0x0 and resize the window to 0x0, making it invisible.
    //! We rely on the implicitWidthChanged/implicitHeightChanged signals
    //! (connected in setContent) to update the size once layout completes.
    if (!initialSize.isEmpty()) {
        ALOGI("[AboutDebug] calling updateSize with initialSize: (%dx%d)", initialSize.width(), initialSize.height());
        updateSize(initialSize);
    } else {
        ALOGI("[AboutDebug] initialSize is empty, deferring size update");
    }

    //! NOTE: Schedule a deferred size update as a safety net. By the next
    //! event loop iteration, QML layout should be complete and we can ensure
    //! the window is sized correctly.
    QTimer::singleShot(0, this, [this]() {
        if (!m_view || !m_view->isVisible()) {
            ALOGI("[AboutDebug] deferred size update: view not visible, skipping");
            return;
        }
        QQuickItem* rootItem = m_view->rootObject();
        if (!rootItem) {
            ALOGI("[AboutDebug] deferred size update: no rootItem, skipping");
            return;
        }
        QSize size(rootItem->implicitWidth(), rootItem->implicitHeight());
        if (!size.isEmpty() && size != m_view->size()) {
            ALOGI("[AboutDebug] deferred size update: calling updateSize with (%dx%d)", size.width(), size.height());
            updateSize(size);
        } else {
            ALOGI("[AboutDebug] deferred size update: size unchanged or empty, current: (%dx%d)", m_view->size().width(), m_view->size().height());
        }
    });

    if (activateFocus) {
#ifndef Q_OS_ANDROID
        //! NOTE: Android 上跳过延迟 forceActiveFocus。show() 中已调用
        //!       requestActivate() 激活窗口,forceActiveFocus 可能与
        //!       navigationChanged 路径一样,在用户触摸按钮时窃取焦点。
        //!       桌面平台仍需要此逻辑设置初始键盘焦点。
        QTimer::singleShot(0, this, [this]() {
            forceActiveFocus();
        });
#endif
    }
    ALOGI("[AboutDebug] PopupWindow_QQuickView::show EXIT");
}

void PopupWindow_QQuickView::close()
{
    ALOGI("[AboutDebug] PopupWindow_QQuickView::close ENTER, m_view: %p, isVisible: %d",
          m_view, m_view ? m_view->isVisible() : false);
#ifdef Q_OS_ANDROID
    m_explicitClose = true;
#endif
    if (m_view) {
        m_view->close();
    }
    ALOGI("[AboutDebug] PopupWindow_QQuickView::close EXIT");
}

void PopupWindow_QQuickView::raise()
{
    m_view->raise();
}

void PopupWindow_QQuickView::setPosition(QPoint position)
{
    m_view->setPosition(position);
}

QWindow* PopupWindow_QQuickView::qWindow() const
{
    return m_view;
}

bool PopupWindow_QQuickView::isVisible() const
{
    return m_view ? m_view->isVisible() : false;
}

QRect PopupWindow_QQuickView::geometry() const
{
    return m_view ? m_view->geometry() : QRect();
}

QWindow* PopupWindow_QQuickView::parentWindow() const
{
    return m_parentWindow;
}

void PopupWindow_QQuickView::setParentWindow(QWindow* window)
{
    m_parentWindow = window;
}

bool PopupWindow_QQuickView::resizable() const
{
    return m_resizable;
}

void PopupWindow_QQuickView::setResizable(bool resizable)
{
    if (m_resizable == resizable) {
        return;
    }

    m_resizable = resizable;
    if (m_view && isVisible()) {
        updateSize(m_view->size());
    }
}

void PopupWindow_QQuickView::setPosition(const QPoint& position) const
{
    m_view->setPosition(position);
}

bool PopupWindow_QQuickView::hasActiveFocus() const
{
    return m_view && m_view->activeFocusItem() != nullptr;
}

void PopupWindow_QQuickView::setOnHidden(const std::function<void()>& callback)
{
    m_onHidden = callback;
}

void PopupWindow_QQuickView::setTakeFocusOnClick(bool takeFocusOnClick)
{
    m_takeFocusOnClick = takeFocusOnClick;
}

bool PopupWindow_QQuickView::eventFilter(QObject* watched, QEvent* event)
{
    if (watched == m_view) {
#ifdef Q_OS_ANDROID
        //! 诊断:无条件记录所有 Touch/Mouse 事件,确认 eventFilter 是否被调用
        //! 以及当前模式(dialog/popup)。如果菜单点击没有此日志,说明菜单的
        //! eventFilter 根本未被触发(可能 QTouchEvent 被 Qt delivery 拦截)。
        if (event->type() == QEvent::TouchBegin || event->type() == QEvent::TouchUpdate
            || event->type() == QEvent::TouchEnd
            || event->type() == QEvent::MouseButtonPress) {
            ALOGI("[EF_ENTER] mode=%s evType=%d winGeo=(%d,%d %dx%d) sb=%.1f corrValid=%d",
                  m_isDialogMode ? "dialog" : "popup",
                  (int)event->type(),
                  m_view ? m_view->geometry().x() : -1,
                  m_view ? m_view->geometry().y() : -1,
                  m_view ? m_view->geometry().width() : -1,
                  m_view ? m_view->geometry().height() : -1,
                  m_systemInsetY, (int)m_touchCorrectionValid);
        }
        //! NOTE: Qt::Popup 自动关闭防护
        //!
        //! Qt::Popup 窗口在 Android 上不会偏移(使用 TYPE_APPLICATION_PANEL),
        //! 但会在用户点击外部或按 Back 键时自动关闭。
        //!
        //! 我们拦截 QEvent::Close,仅允许通过显式 close() 调用或 Back 键关闭。
        //! 这实现了对话框行为:不会因点击外部而关闭,但可通过 OK/Cancel/Back 关闭。
        if (m_isDialogMode) {
            if (event->type() == QEvent::KeyPress) {
                auto* ke = static_cast<QKeyEvent*>(event);
                if (ke->key() == Qt::Key_Back) {
                    ALOGI("[PopupClose] Back key pressed, allowing close");
                    m_backKeyPressed = true;
                }
            }

            if (event->type() == QEvent::Close) {
                if (!m_explicitClose && !m_backKeyPressed) {
                    ALOGI("[PopupClose] Auto-close prevented (not explicit, not Back)");
                    return true; //! 消费关闭事件,防止自动关闭
                }
                ALOGI("[PopupClose] Close allowed (explicit=%d, back=%d)",
                      m_explicitClose, m_backKeyPressed);
                m_backKeyPressed = false;
            }
        }

        //! 触摸坐标修正 (dialog 和 popup 模式统一):
        //!
        //! 根因: Qt Android 对 Qt::Popup 窗口的 QTouchEvent, globalPosition 在 X 方向
        //! 包含窗口位置偏移 (globalPos.x = true_screen.x + winGeo.x)。
        //! Y 方向无偏移 (日志验证: posOffY=0)。
        //!
        //! 修正公式:
        //!   correction = (-winGeo.x, 0)
        //!   correctGlobal = globalPos + correction
        //!   correctPos = correctGlobal - winGeo = 真实本地坐标
        //!
        //! 计算时机: 窗口 show()/移动时计算, 每次触摸直接复用 (safety net 检查 winGeo 变化)。
        if (event->type() == QEvent::TouchBegin || event->type() == QEvent::TouchUpdate || event->type() == QEvent::TouchEnd) {
            auto* te = static_cast<QTouchEvent*>(event);
            const QPointingDevice* dev = te->pointingDevice();
            bool isTouchScreen = (dev && dev->type() == QInputDevice::DeviceType::TouchScreen);

            if (isTouchScreen && m_touchCorrectionValid) {
                //! Safety net: 如果 winGeo 变了, 重算
                QRect wg = m_view->geometry();
                if (wg != m_correctionGeo) {
                    updateTouchCorrection();
                }
                qreal dpr = m_view->devicePixelRatio();

                if (m_touchCorrectionValid) {
                    for (const QEventPoint& pt : te->points()) {
                        //! 修正策略: 基于 globalPosition 还原真实屏幕坐标, 再按标准公式
                        //! pos = global - winGeo 重新计算窗口相对坐标。
                        //!
                        //! Qt Android 对 Qt::Popup 窗口的 QTouchEvent 坐标 bug:
                        //!   globalPosition = (raw_physical + winGeo_logical) / dpr - (0, statusBar)
                        //!   导致 globalPosition 偏离真实屏幕坐标 raw/dpr, 偏移量 = winGeo/dpr - (0,sb)
                        //!
                        //! 修正:
                        //!   correctGlobal = globalPosition + correction = raw/dpr (真实屏幕逻辑坐标)
                        //!   correctPos = correctGlobal - winGeo (标准窗口相对坐标)
                        //!
                        //! 之前用 correctPos = position + correction 是错的:
                        //!   position 在不同窗口类型下语义不同 (菜单是偏移过的, dialog 是屏幕坐标),
                        //!   不能用统一公式修正。而 globalPosition 在所有窗口类型下语义一致,
                        //!   都偏移了 winGeo/dpr - (0,sb), 可以统一修正。
                        QPointF correctGlobal = pt.globalPosition() + m_touchCorrection;
                        QPointF correctPos = correctGlobal - QPointF(wg.x(), wg.y());

                        //! 检测是否有偏差 (>1px 才更新, 避免无谓重绘)
                        qreal posOffX = pt.position().x() - correctPos.x();
                        qreal posOffY = pt.position().y() - correctPos.y();

                        if (qAbs(posOffX) > 1.0 || qAbs(posOffY) > 1.0) {
                            QEventPoint* mutablePt = te->pointById(pt.id());
                            if (mutablePt) {
                                //! 修正 press 位置 (只修正一次, 必须幂等!):
                                //! Qt 的 Flickable (QQuickFlickable) 计算拖动增量使用:
                                //!   deltas = position() - mapFromGlobal(globalPressPosition())
                                //! 若 press 位置带 Qt 坐标 bug 偏移而不修正, 增量会带有
                                //! 一个等于窗口位置的常量误差, 导致拖动方向误判/阈值错误/回弹。
                                //!
                                //! 但修正 press 位置不能像 position/globalPosition 那样每个事件
                                //! 都加 correction: Qt 会把本次事件中被修改的点写回
                                //! QPointingDevice::activePoints 缓存, 后续事件 (含同一事件的
                                //! 重复投递) 读取到的 globalPressPosition 已是修正后的值,
                                //! 再次 +correction 会产生累积漂移 (实测每个事件漂移 = correction)。
                                //!
                                //! 幂等判定: 只有"全新按压"事件上 pressGlobal == global
                                //! (同一点, 都带原始 bug 偏移) 才需要修正; 此后 press 位置
                                //! 已被缓存为修正值, 与当前 global 不再相等, 跳过即可。
                                bool isFreshPress = qAbs(pt.globalPressPosition().x() - pt.globalPosition().x()) < 1.0
                                                   && qAbs(pt.globalPressPosition().y() - pt.globalPosition().y()) < 1.0;
                                QPointF correctGlobalPress = isFreshPress ? (pt.globalPressPosition() + m_touchCorrection)
                                                                           : pt.globalPressPosition();

                                //! 速度修正 (关键): 平台/投递层会基于"修正前 vs 修正后"的
                                //! 位置跳变计算出荒谬的速度 (实测 rawVel.y ≈ +18000 ~ +309166,
                                //! 方向错误且量级爆炸), 导致 Flickable 松手时按正的巨大速度
                                //! 向顶部惯性滚动 —— 这就是"松手后弹回顶部"的根因!
                                //! 这里用修正后的窗口坐标自行计算正确速度并覆盖事件速度,
                                //! 使 Flickable 获得正确的惯性方向和量级。
                                ulong nowTs = pt.timestamp();
                                QVector2D correctVel;
                                auto velIt = m_touchVelCache.find(pt.id());
                                if (velIt != m_touchVelCache.end()) {
                                    qint64 dt = static_cast<qint64>(nowTs) - static_cast<qint64>(velIt->second);
                                    if (dt > 0) {
                                        QPointF delta = correctPos - velIt->first;
                                        correctVel = QVector2D(delta.x() * 1000.0 / dt,
                                                               delta.y() * 1000.0 / dt);
                                    }
                                    velIt->first = correctPos;
                                    velIt->second = nowTs;
                                } else {
                                    m_touchVelCache.insert(pt.id(), qMakePair(correctPos, nowTs));
                                }

                                ALOGI("[TOUCH_FIX] corr=(%.1f,%.1f) id=%d %s pos(%.1f,%.1f)->(%.1f,%.1f) global(%.1f,%.1f)->(%.1f,%.1f) pressGlobal(%.1f,%.1f)->(%.1f,%.1f) rawVel(%.1f,%.1f) fixVel(%.1f,%.1f) winGeo=(%d,%d %dx%d) dpr=%.2f",
                                      m_touchCorrection.x(), m_touchCorrection.y(),
                                      pt.id(),
                                      isFreshPress ? "PRESS" : "MOVE",
                                      pt.position().x(), pt.position().y(),
                                      correctPos.x(), correctPos.y(),
                                      pt.globalPosition().x(), pt.globalPosition().y(),
                                      correctGlobal.x(), correctGlobal.y(),
                                      pt.globalPressPosition().x(), pt.globalPressPosition().y(),
                                      correctGlobalPress.x(), correctGlobalPress.y(),
                                      pt.velocity().x(), pt.velocity().y(),
                                      correctVel.x(), correctVel.y(),
                                      wg.x(), wg.y(), wg.width(), wg.height(), dpr);
                                QMutableEventPoint::setPosition(*mutablePt, correctPos);
                                QMutableEventPoint::setScenePosition(*mutablePt, correctPos);
                                QMutableEventPoint::setGlobalPosition(*mutablePt, correctGlobal);
                                if (isFreshPress) {
                                    QMutableEventPoint::setGlobalPressPosition(*mutablePt, correctGlobalPress);
                                }
                                QMutableEventPoint::setVelocity(*mutablePt, correctVel);

                                //! 松手后清理该点的速度缓存
                                if (pt.state() == QEventPoint::State::Released) {
                                    m_touchVelCache.remove(pt.id());
                                }
                            }
                        }
                    }
                }
            }
        }
#endif

        if (event->type() == QEvent::Hide) {
            if (m_onHidden) {
                m_onHidden();
            }
        }

#ifdef Q_OS_ANDROID
        // (FocusIn handling skipped on Android - see comment above)
#else
        if (event->type() == QEvent::FocusIn) {
            m_view->rootObject()->forceActiveFocus();
        }
#endif

        if (m_takeFocusOnClick) {
#ifdef Q_OS_ANDROID
            if (event->type() == QEvent::MouseButtonPress) {
                auto* me = static_cast<QMouseEvent*>(event);
                if (me->source() != Qt::MouseEventSynthesizedByQt
                    && me->source() != Qt::MouseEventSynthesizedBySystem) {
                    forceActiveFocus();
                }
            }
#else
            if (event->type() == QEvent::MouseButtonPress
                || event->type() == QEvent::TouchBegin) {
                forceActiveFocus();
            }
#endif
        }
    }

    return QObject::eventFilter(watched, event);
}

void PopupWindow_QQuickView::updateSize(const QSize& newSize)
{
    ALOGI("[AboutDebug] updateSize ENTER, newSize: (%dx%d), m_resizable: %d, current size: (%dx%d)",
          newSize.width(), newSize.height(), m_resizable,
          m_view ? m_view->size().width() : -1, m_view ? m_view->size().height() : -1);
    if (!m_view) {
        ALOGI("[AboutDebug] updateSize: m_view is null, returning");
        return;
    }

    //! NOTE: Reject zero-size updates. On non-resizable windows this would
    //! set min/max to 0x0 and resize the window to 0x0, making it invisible.
    //! This can happen if implicitWidthChanged/implicitHeightChanged fire
    //! during QML layout transitions before final sizes are calculated.
    if (newSize.isEmpty()) {
        ALOGI("[AboutDebug] updateSize: newSize is empty, returning");
        return;
    }

    if (m_resizable) {
#ifdef Q_OS_ANDROID
        //! NOTE: On Android phone screens (~360x640dp), a dialog with
        //! contentWidth=520/contentHeight=580 (e.g. AboutDialog) would have
        //! its minimumSize locked to 520x580 by setMinimumSize(newSize).
        //! The Android window manager respects minimumSize strictly and
        //! refuses to shrink the window below it, so the dialog becomes
        //! wider/taller than the screen and is effectively invisible.
        //! Setting minimumSize to (0,0) lets the WM clamp the window to
        //! the available screen area, while maximumSize stays unconstrained
        //! so the dialog can still grow if needed.
        m_view->setMinimumSize(QSize(0, 0));
#else
        m_view->setMinimumSize(newSize);
#endif
        m_view->setMaximumSize(QSize(16777215, 16777215));
        m_view->resize(m_view->size().expandedTo(newSize));
        ALOGI("[AboutDebug] updateSize (resizable): final size: (%dx%d)", m_view->size().width(), m_view->size().height());
    } else {
#ifdef Q_OS_ANDROID
        //! NOTE: Same rationale as above — non-resizable dialogs also need
        //! minimumSize=0 on Android so the WM can clamp them to the screen.
        //! maximumSize is still locked to newSize to preserve the
        //! "non-resizable" semantic (window cannot grow beyond content).
        m_view->setMinimumSize(QSize(0, 0));
        m_view->setMaximumSize(newSize);
        m_view->resize(newSize);
        ALOGI("[AboutDebug] updateSize (non-resizable Android): final size: (%dx%d)", m_view->size().width(), m_view->size().height());
#else
        m_view->setMinimumSize(newSize);
        m_view->setMaximumSize(newSize);
        m_view->resize(newSize);
#endif
    }
}
