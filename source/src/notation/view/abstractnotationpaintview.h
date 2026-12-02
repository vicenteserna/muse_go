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
#ifndef MU_NOTATION_ABSTRACTNOTATIONPAINTVIEW_H
#define MU_NOTATION_ABSTRACTNOTATIONPAINTVIEW_H

#include <QTimer>

#include "modularity/ioc.h"

#include "notation/inotationconfiguration.h"

#include "actions/iactionsdispatcher.h"
#include "ui/iuiconfiguration.h"
#include "actions/actionable.h"
#include "context/iglobalcontext.h"
#include "async/asyncable.h"
#include "playback/iplaybackcontroller.h"
#include "ui/iuicontextresolver.h"
#include "ui/imainwindow.h"
#include "ui/iuiactionsregister.h"
#include "uicomponents/view/abstractmenumodel.h"
#include "uicomponents/view/quickpaintedview.h"

#include "notationviewinputcontroller.h"
#include "noteinputcursor.h"
#include "notationruler.h"
#include "playbackcursor.h"
#include "loopmarker.h"
#include "continuouspanel.h"
#include "abstractelementpopupmodel.h"

namespace mu::notation {
class AbstractNotationPaintView : public muse::uicomponents::QuickPaintedView, public IControlledView, public muse::Injectable,
    public muse::async::Asyncable, public muse::actions::Actionable
{
    Q_OBJECT

    Q_PROPERTY(qreal startHorizontalScrollPosition READ startHorizontalScrollPosition NOTIFY horizontalScrollChanged)
    Q_PROPERTY(qreal horizontalScrollbarSize READ horizontalScrollbarSize NOTIFY horizontalScrollChanged)
    Q_PROPERTY(qreal startVerticalScrollPosition READ startVerticalScrollPosition NOTIFY verticalScrollChanged)
    Q_PROPERTY(qreal verticalScrollbarSize READ verticalScrollbarSize NOTIFY verticalScrollChanged)

    Q_PROPERTY(QVariant matrix READ matrix NOTIFY matrixChanged)
    Q_PROPERTY(QRectF viewport READ viewport_property NOTIFY viewportChanged)
    Q_PROPERTY(bool selectedNote READ selectedNote NOTIFY selectedNoteChanged)
    Q_PROPERTY(bool selectionMenuVisible READ selectionMenuVisible NOTIFY selectedNoteChanged)
    Q_PROPERTY(QPointF selectedNotePosition READ selectedNotePosition NOTIFY selectedNoteChanged)

    Q_PROPERTY(bool publishMode READ publishMode WRITE setPublishMode NOTIFY publishModeChanged)

    Q_PROPERTY(bool isMainView READ isMainView WRITE setIsMainView NOTIFY isMainViewChanged)

    muse::Inject<INotationConfiguration> configuration = { this };
    muse::Inject<engraving::IEngravingConfiguration> engravingConfiguration = { this };
    muse::Inject<muse::ui::IUiConfiguration> uiConfiguration = { this };
    muse::Inject<muse::actions::IActionsDispatcher> dispatcher = { this };
    muse::Inject<context::IGlobalContext> globalContext = { this };
    muse::Inject<playback::IPlaybackController> playbackController = { this };
    muse::Inject<muse::ui::IUiContextResolver> uiContextResolver = { this };
    muse::Inject<muse::ui::IMainWindow> mainWindow = { this };
    muse::Inject<muse::ui::IUiActionsRegister> actionsRegister = { this };

public:
    explicit AbstractNotationPaintView(QQuickItem* parent = nullptr);
    ~AbstractNotationPaintView() override;

    Q_INVOKABLE void load();
    bool selectedNote() const;
    bool selectionMenuVisible() const;
    QPointF selectedNotePosition() const;
    Q_INVOKABLE void noteToolAction(const QString& action);

    Q_INVOKABLE void scrollHorizontal(qreal position);
    Q_INVOKABLE void scrollVertical(qreal position);

    Q_INVOKABLE void zoomIn();
    Q_INVOKABLE void zoomOut();

    Q_INVOKABLE void selectOnNavigationActive();

    Q_INVOKABLE void forceFocusIn();

    Q_INVOKABLE void onContextMenuIsOpenChanged(bool open);
    Q_INVOKABLE void onElementPopupIsOpenChanged(const PopupModelType& popupType = PopupModelType::TYPE_UNDEFINED);

    Q_INVOKABLE void setPlaybackCursorItem(QQuickItem* cursor);

    qreal width() const override;
    qreal height() const override;

    muse::PointF toLogical(const muse::PointF& point) const override;
    muse::PointF toLogical(const QPointF& point) const override;
    muse::RectF toLogical(const muse::RectF& rect) const;

    muse::PointF fromLogical(const muse::PointF& point) const override;
    muse::RectF fromLogical(const muse::RectF& rect) const override;

    Q_INVOKABLE bool moveCanvas(qreal dx, qreal dy) override;
    void moveCanvasVertical(qreal dy) override;
    void moveCanvasHorizontal(qreal dx) override;

    qreal currentScaling() const override;
    void setScaling(qreal scaling, const muse::PointF& pos, bool overrideZoomType = true) override;
    void scale(qreal factor, const muse::PointF& pos, bool overrideZoomType = true);

    Q_INVOKABLE void pinchToZoom(qreal scaleFactor, const QPointF& pos);

    bool isNoteEnterMode() const override;
    void showShadowNote(const muse::PointF& pos) override;

#ifdef Q_OS_ANDROID
    //! 返回手写笔是否活跃(30秒内有事件)。
    //! 在 note input 模式下,手写笔活跃时手指不输入音符,但仍可滑动/缩放乐谱。
    bool isStylusActive() const;
#endif

    void showContextMenu(const ElementType& elementType, const QPointF& pos) override;
    void hideContextMenu() override;

    void showElementPopup(const ElementType& elementType) override;
    void hideElementPopup(const ElementType& elementType) override;
    void hideElementPopup(PopupModelType modelType = PopupModelType::TYPE_UNDEFINED) override;
    void toggleElementPopup(const ElementType& elementType) override;

    bool elementPopupIsOpen(const ElementType& elementType) const override;

    INotationInteractionPtr notationInteraction() const override;
    INotationPlaybackPtr notationPlayback() const override;

    QQuickItem* asItem() override;

    qreal startHorizontalScrollPosition() const;
    qreal horizontalScrollbarSize() const;
    qreal startVerticalScrollPosition() const;
    qreal verticalScrollbarSize() const;

    QVariant matrix() const;

    muse::PointF viewportTopLeft() const override;
    muse::RectF viewport() const;
    QRectF viewport_property() const;

    bool publishMode() const;
    void setPublishMode(bool arg);

    bool isMainView() const;
    void setIsMainView(bool isMainView);

signals:
    void showContextMenuRequested(int elementType, const QPointF& viewPos);
    void hideContextMenuRequested();

    void showElementPopupRequested(mu::notation::PopupModelType modelType);
    void hideElementPopupRequested();
    void isPopupOpenChanged(bool isPopupOpen);

    void horizontalScrollChanged();
    void verticalScrollChanged();

    void backgroundColorChanged(QColor color);
    void matrixChanged();
    void viewportChanged();
    void selectedNoteChanged();
    void publishModeChanged();

    void activeFocusRequested();

    void isMainViewChanged(bool isMainView);

protected:
    INotationPtr notation() const;
    void setNotation(INotationPtr notation);

    NotationViewInputController* inputController() const;

    void setReadonly(bool readonly);
    void setMatrix(const muse::draw::Transform& matrix);

    void moveCanvasToCenter();
    bool moveCanvasToPosition(const muse::PointF& logicPos);

    muse::RectF notationContentRect() const override;

    // Draw
    void paint(QPainter* painter) override;

    virtual void onNotationSetup();

    virtual void onLoadNotation(INotationPtr notation);
    virtual void onUnloadNotation(INotationPtr notation);

    virtual void initZoomAndPosition();

    virtual void onMatrixChanged(const muse::draw::Transform& oldMatrix, const muse::draw::Transform& newMatrix, bool overrideZoomType);

protected slots:
    virtual void onViewSizeChanged();

private:
    INotationNoteInputPtr notationNoteInput() const;
    INotationElementsPtr notationElements() const;
    INotationStylePtr notationStyle() const;
    INotationSelectionPtr notationSelection() const;

    void clear();
    void initBackground();
    void initNavigatorOrientation();

    bool canReceiveAction(const muse::actions::ActionCode& actionCode) const override;
    void onCurrentNotationChanged();
    bool isInited() const;

    bool doMoveCanvas(qreal dx, qreal dy);

    void scheduleRedraw(const muse::RectF& rect = muse::RectF());
    muse::RectF correctDrawRect(const muse::RectF& rect) const;

    // Input
    void wheelEvent(QWheelEvent* event) override;
    void mousePressEvent(QMouseEvent* event) override;
    void mouseMoveEvent(QMouseEvent* event) override;
    void mouseDoubleClickEvent(QMouseEvent* event) override;
    void mouseReleaseEvent(QMouseEvent* event) override;
    void hoverMoveEvent(QHoverEvent* event) override;
    //! NOTE: QQuickItem does not declare tabletEvent() as virtual, so we
    //! cannot use 'override'. We handle QTabletEvent manually via event().
    void tabletEvent(QTabletEvent* event);
    bool event(QEvent* event) override;
    bool shortcutOverride(QKeyEvent* event);
    void keyPressEvent(QKeyEvent* event) override;
    void keyReleaseEvent(QKeyEvent* event) override;
    void dragEnterEvent(QDragEnterEvent* event) override;
    void dragLeaveEvent(QDragLeaveEvent* event) override;
    void dragMoveEvent(QDragMoveEvent* event) override;
    void dropEvent(QDropEvent* event) override;
    void inputMethodEvent(QInputMethodEvent* event) override;
    QVariant inputMethodQuery(Qt::InputMethodQuery query) const override;

    bool ensureViewportInsideScrollableArea();

    muse::RectF scrollableAreaRect() const;

    qreal horizontalScrollableSize() const;
    qreal verticalScrollableSize() const;

    bool adjustCanvasPosition(const muse::RectF& logicRect, bool adjustVertically = true);
    bool adjustCanvasPositionSmoothPan(const muse::RectF& cursorRect);

    void onNoteInputStateChanged();

    void onShowItemRequested(const INotationInteraction::ShowItemRequest& request);

    void onPlayingChanged();
    void movePlaybackCursor(muse::midi::tick_t tick);
    bool needAdjustCanvasVerticallyWhilePlayback(const muse::RectF& cursorRect);

    void onPlaybackCursorRectChanged();

    void updateLoopMarkers();
    void updateShadowNoteVisibility();

    const Page* pageByPoint(const muse::PointF& point) const;
    muse::PointF alignToCurrentPageBorder(const muse::RectF& showRect, const muse::PointF& pos) const;

    void paintBackground(const muse::RectF& rect, muse::draw::Painter* painter);

    muse::PointF canvasCenter() const;
    std::pair<qreal, qreal> constraintCanvas(qreal dx, qreal dy) const;

    INotationPtr m_notation;
    muse::draw::Transform m_matrix;

    bool m_loadCalled = false;
    std::unique_ptr<NotationViewInputController> m_inputController;
    std::unique_ptr<PlaybackCursor> m_playbackCursor;
    std::unique_ptr<NoteInputCursor> m_noteInputCursor;
    std::unique_ptr<NotationRuler> m_ruler;
    std::unique_ptr<LoopMarker> m_loopInMarker;
    std::unique_ptr<LoopMarker> m_loopOutMarker;
    std::unique_ptr<ContinuousPanel> m_continuousPanel;

    qreal m_previousVerticalScrollPosition = 0;
    qreal m_previousHorizontalScrollPosition = 0;

    bool m_readonly = false;
    bool m_publishMode = false;
    int m_lastAcceptedKey = -1;
    bool m_isMainView = false;

    bool m_autoScrollEnabled = true;
    QTimer m_enableAutoScrollTimer;

    PopupModelType m_currentElementPopupType = PopupModelType::TYPE_UNDEFINED;
    bool m_isContextMenuOpen = false;

    muse::RectF m_shadowNoteRect;

    QQuickItem* m_playbackCursorItem = nullptr;

    //! NOTE: Tracks the previous stylus hover position so that the
    //! synthesized QHoverEvent carries a correct oldPosF. Without this,
    //! passing the same value for pos and oldPos causes
    //! NotationViewInputController::hoverMoveEvent to return early
    //! (it skips when oldPos == pos), so the shadow note never updates.
    QPointF m_lastStylusHoverPos;

#ifdef Q_OS_ANDROID
    //! NOTE: "Hold + Tap" right-click gesture tracking.
    //! When one finger holds still (>200ms) and another finger taps
    //! (<300ms press-release), a context menu is triggered at the
    //! held finger's position. This mirrors iOS/Android secondary
    //! click gestures and is more reliable than long-press on small
    //! screens where finger jitter can be misclassified as drag.
    bool eventFilter(QObject* watched, QEvent* event) override;
    void onTouchPointPressed(int id, const QPointF& scenePos);
    void onTouchPointUpdated(int id, const QPointF& scenePos);
    void onTouchPointReleased(int id);

    struct TouchTrack {
        QPointF scenePos;
        qint64 pressMs = 0;
        bool moved = false;
    };
    QHash<int, TouchTrack> m_touchTracks;
    bool m_holdTapTriggered = false;  //!< Prevents repeat until all fingers released

    //! NOTE: 手写笔活跃检测。
    //! m_stylusHovering 在以下情况设为 true:
    //! 1. QTabletEvent (TabletMove/Press) 到达时 (通过 tabletEvent())
    //! 2. QTouchEvent 的设备类型为 Stylus 时 (通过 eventFilter)
    //! m_lastStylusHoverMs 记录最后活跃时间戳。
    //! 在 note input 模式下,如果手写笔最近活跃 (30秒内),
    //! 消费手指触摸事件,防止误触音符输入。
    //! 30秒窗口:用户持笔时可能静止不动(无 TabletMove 事件),
    //! 但仍希望屏蔽手指输入。30秒覆盖大多数使用场景。
    bool m_stylusHovering = false;
    qint64 m_lastStylusHoverMs = 0;

    //! NOTE: 活跃手指触摸点数量与多指误触防护。
    //! 当第二个手指触摸时(note input 模式,无手写笔),
    //! 自动 dispatch "undo" 撤销第一个手指刚输入的音符,
    //! 让 PinchArea 接管双指缩放/平移手势。
    int m_activeFingerTouchCount = 0;
    qint64 m_lastNoteInputMs = 0;       //!< 最近一次 mousePress(音符输入) 的时间戳
    bool m_multiTouchUndoDone = false;  //!< 当前多指手势期间是否已执行 undo
#endif
};
}

#endif // MU_NOTATION_ABSTRACTNOTATIONPAINTVIEW_H
