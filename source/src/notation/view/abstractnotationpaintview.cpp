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
#include "abstractnotationpaintview.h"

#include <QPainter>
#include <QGuiApplication>
#include <QInputMethod>
#include <QTabletEvent>
#include <QHoverEvent>
#include <QMouseEvent>
#include <QQuickWindow>
#include <QTouchEvent>
#include <QDateTime>
#include <cmath>

#include "actions/actiontypes.h"

#include "log.h"

#ifdef Q_OS_ANDROID
#include <android/log.h>
#define COORD_LOG(fmt, ...) __android_log_print(ANDROID_LOG_INFO, "muses_go", "[CoordDebug] " fmt, ##__VA_ARGS__)
#else
#define COORD_LOG(fmt, ...) ((void)0)
#endif

using namespace mu;
using namespace mu::notation;
using namespace muse;
using namespace muse::ui;
using namespace muse::draw;
using namespace muse::actions;

static constexpr qreal SCROLL_LIMIT_OFF_OVERSCROLL_FACTOR = 0.75;

static void compensateFloatPart(RectF& rect)
{
    rect.adjust(-1, -1, 1, 1);
}

AbstractNotationPaintView::AbstractNotationPaintView(QQuickItem* parent)
    : muse::uicomponents::QuickPaintedView(parent), muse::Injectable(muse::iocCtxForQmlObject(this))
{
    connect(this, &AbstractNotationPaintView::viewportChanged, this, &AbstractNotationPaintView::selectedNoteChanged);
    setFlag(ItemHasContents, true);
    setFlag(ItemAcceptsDrops, true);
    setAcceptedMouseButtons(Qt::AllButtons);

    connect(this, &QQuickPaintedItem::widthChanged, this, &AbstractNotationPaintView::onViewSizeChanged);
    connect(this, &QQuickPaintedItem::heightChanged, this, &AbstractNotationPaintView::onViewSizeChanged);

    connect(this, &AbstractNotationPaintView::horizontalScrollChanged, [this]() {
        m_previousHorizontalScrollPosition = startHorizontalScrollPosition();
    });

    connect(this, &AbstractNotationPaintView::verticalScrollChanged, [this]() {
        m_previousVerticalScrollPosition = startVerticalScrollPosition();
    });

    m_enableAutoScrollTimer.setSingleShot(true);
    connect(&m_enableAutoScrollTimer, &QTimer::timeout, this, [this]() {
        m_autoScrollEnabled = true;
    });

#ifdef Q_OS_ANDROID
    //! NOTE: Install event filter on the QQuickWindow to observe QTouchEvent
    //! for "hold + tap" right-click gesture detection. The filter only OBSERVES
    //! events (returns false = not consumed), so normal touch→mouse synthesis
    //! and PinchArea handling continue to work unaffected.
    connect(this, &QQuickItem::windowChanged, this, [this](QQuickWindow* window) {
        if (window) {
            window->installEventFilter(this);
        }
    });
#endif
}

AbstractNotationPaintView::~AbstractNotationPaintView()
{
    if (m_notation && isMainView()) {
        m_notation->accessibility()->setMapToScreenFunc(nullptr);
        m_notation->interaction()->setGetViewRectFunc(nullptr);
    }

    clear();
}

void AbstractNotationPaintView::load()
{
    TRACEFUNC;

    m_inputController = std::make_unique<NotationViewInputController>(this, iocContext());
    m_playbackCursor = std::make_unique<PlaybackCursor>(iocContext());
    m_playbackCursor->setVisible(false);
    m_noteInputCursor = std::make_unique<NoteInputCursor>(configuration()->thinNoteInputCursor());
    m_ruler = std::make_unique<NotationRuler>(iocContext());

    m_loopInMarker = std::make_unique<LoopMarker>(LoopBoundaryType::LoopIn, iocContext());
    m_loopOutMarker = std::make_unique<LoopMarker>(LoopBoundaryType::LoopOut, iocContext());

    m_continuousPanel = std::make_unique<ContinuousPanel>(iocContext());

    //! NOTE For diagnostic tools
    if (!dispatcher()->isReg(this)) {
        dispatcher()->reg(this, "diagnostic-notationview-redraw", [this]() {
            scheduleRedraw();
        });
    }

    m_inputController->setReadonly(m_readonly);
    m_inputController->init();

    onNotationSetup();

    initBackground();
    initNavigatorOrientation();

    configuration()->isLimitCanvasScrollAreaChanged().onNotify(this, [this]() {
        ensureViewportInsideScrollableArea();

        emit horizontalScrollChanged();
        emit verticalScrollChanged();
        emit viewportChanged();
    });

    scheduleRedraw();
}

void AbstractNotationPaintView::initBackground()
{
    emit backgroundColorChanged(configuration()->backgroundColor());

    configuration()->backgroundChanged().onNotify(this, [this]() {
        emit backgroundColorChanged(configuration()->backgroundColor());
        scheduleRedraw();
    });
}

void AbstractNotationPaintView::initNavigatorOrientation()
{
    configuration()->canvasOrientation().ch.onReceive(this, [this](muse::Orientation) {
        moveCanvasToPosition(PointF(0, 0));
    });
}

void AbstractNotationPaintView::moveCanvasToCenter()
{
    TRACEFUNC;

    if (!isInited()) {
        return;
    }

    PointF canvasCenter = this->canvasCenter();
    Transform oldMatrix = m_matrix;

    if (doMoveCanvas(canvasCenter.x(), canvasCenter.y())) {
        onMatrixChanged(oldMatrix, m_matrix, false);
    }
}

void AbstractNotationPaintView::scrollHorizontal(qreal position)
{
    TRACEFUNC;

    qreal scrollStep = position - m_previousHorizontalScrollPosition;
    if (qFuzzyIsNull(scrollStep)) {
        return;
    }

    qreal dx = horizontalScrollableSize() * scrollStep;
    moveCanvasHorizontal(-dx);
}

void AbstractNotationPaintView::scrollVertical(qreal position)
{
    TRACEFUNC;

    qreal scrollStep = position - m_previousVerticalScrollPosition;
    if (qFuzzyIsNull(scrollStep)) {
        return;
    }

    qreal dy = verticalScrollableSize() * scrollStep;
    moveCanvasVertical(-dy);
}

void AbstractNotationPaintView::zoomIn()
{
    m_inputController->zoomIn();
}

void AbstractNotationPaintView::zoomOut()
{
    m_inputController->zoomOut();
}

void AbstractNotationPaintView::selectOnNavigationActive()
{
    TRACEFUNC;

    if (!notation()) {
        return;
    }

    auto interaction = notation()->interaction();
    if (!interaction->selection()->isNone()) {
        return;
    }

    interaction->selectFirstElement(false);
}

bool AbstractNotationPaintView::canReceiveAction(const ActionCode& actionCode) const
{
    if (actionCode == "diagnostic-notationview-redraw") {
        return true;
    }

    return hasFocus();
}

void AbstractNotationPaintView::onCurrentNotationChanged()
{
    TRACEFUNC;

    if (m_notation) {
        onUnloadNotation(m_notation);
    }

    setNotation(globalContext()->currentNotation());

    if (!m_notation) {
        return;
    }

    onLoadNotation(m_notation);
}

void AbstractNotationPaintView::onLoadNotation(INotationPtr)
{
    if (viewport().isValid() && !m_notation->viewState()->isMatrixInited()) {
        initZoomAndPosition();
    }

    if (publishMode()) {
        m_notation->painting()->setViewMode(ViewMode::PAGE);
    } else {
        m_notation->painting()->setViewMode(m_notation->viewState()->viewMode());
    }

    m_notation->notationChanged().onNotify(this, [this]() {
        if (INotationInteractionPtr interaction = notationInteraction()) {
            interaction->hideShadowNote();
        }
        m_shadowNoteRect = RectF();
        scheduleRedraw();
    });

    onNoteInputStateChanged();
    if (isNoteEnterMode()) {
        emit activeFocusRequested();
    }

    INotationInteractionPtr interaction = notationInteraction();

    interaction->noteInput()->stateChanged().onNotify(this, [this]() {
        onNoteInputStateChanged();
    });

    interaction->noteInput()->noteInputStarted().onReceive(this, [this](bool focusNotation) {
        if (focusNotation) {
            emit activeFocusRequested();
        }
    });

    interaction->selectionChanged().onNotify(this, [this]() {
        scheduleRedraw();
        emit selectedNoteChanged();
    });

    interaction->showItemRequested().onReceive(this, [this](const INotationInteraction::ShowItemRequest& request) {
        onShowItemRequested(request);
    });

    interaction->textEditingStarted().onNotify(this, [this]() {
        setFlag(ItemAcceptsInputMethod, true);
        forceFocusIn();
        //! Explicitly show the virtual keyboard on Android/touch platforms.
        //! Qt's QML focus chain alone does not reliably trigger the IME on Android.
        QGuiApplication::inputMethod()->update(Qt::ImQueryInput);
        QGuiApplication::inputMethod()->show();
    });

    interaction->textEditingEnded().onReceive(this, [this](const engraving::TextBase*) {
        setFlag(ItemAcceptsInputMethod, false);
        QGuiApplication::inputMethod()->hide();
        forceFocusIn();
    });

    interaction->dropChanged().onNotify(this, [this]() {
        if (!hasActiveFocus()) {
            forceFocusIn(); // grab keyboard focus after element added from palette
        }
    });

    updateLoopMarkers();
    notationPlayback()->loopBoundariesChanged().onNotify(this, [this]() {
        updateLoopMarkers();
    });

    m_notation->viewModeChanged().onNotify(this, [this]() {
        updateLoopMarkers();
        ensureViewportInsideScrollableArea();
    });

    if (isMainView()) {
        connect(this, &QQuickPaintedItem::focusChanged, this, [this](bool focused) {
            if (notation()) {
                notation()->accessibility()->setEnabled(focused);
            }
        });

        notation()->accessibility()->setMapToScreenFunc([this](const RectF& elementRect) {
            if (elementRect.isEmpty()) {
                return RectF(PointF::fromQPointF(mapToGlobal({ 0, 0 })), SizeF(width(), height()));
            }

            auto res = fromLogical(elementRect);
            res = RectF(PointF::fromQPointF(mapToGlobal(res.topLeft().toQPointF())), SizeF(res.width(), res.height()));

            return res;
        });

        notation()->interaction()->setGetViewRectFunc([this]() {
            return viewport();
        });
    }

    forceFocusIn();
    scheduleRedraw();

    emit horizontalScrollChanged();
    emit verticalScrollChanged();
    emit viewportChanged();
}

void AbstractNotationPaintView::onUnloadNotation(INotationPtr)
{
    m_notation->notationChanged().resetOnNotify(this);
    INotationInteractionPtr interaction = m_notation->interaction();
    interaction->noteInput()->stateChanged().resetOnNotify(this);
    interaction->selectionChanged().resetOnNotify(this);

    if (isMainView()) {
        m_notation->accessibility()->setMapToScreenFunc(nullptr);
        m_notation->interaction()->setGetViewRectFunc(nullptr);
    }
}

void AbstractNotationPaintView::initZoomAndPosition()
{
}

void AbstractNotationPaintView::setMatrix(const Transform& matrix)
{
    if (m_matrix == matrix) {
        return;
    }

    Transform oldMatrix = m_matrix;
    m_matrix = matrix;

    // If `ensureViewportInsideScrollableArea` returns true, it has already
    // notified about matrix changed, so no need to do it again.
    if (ensureViewportInsideScrollableArea()) {
        return;
    }

    onMatrixChanged(oldMatrix, m_matrix, false);
}

void AbstractNotationPaintView::onMatrixChanged(const Transform& oldMatrix, const Transform& newMatrix, bool overrideZoomType)
{
    UNUSED(overrideZoomType);

    Transform oldMatrixInverted = oldMatrix.inverted();

    if (m_shadowNoteRect.isValid()) {
        RectF logicRect = oldMatrixInverted.map(m_shadowNoteRect);
        m_shadowNoteRect = newMatrix.map(logicRect);
    }

    scheduleRedraw();

    emit horizontalScrollChanged();
    emit verticalScrollChanged();
    emit viewportChanged();

    onPlaybackCursorRectChanged();
}

void AbstractNotationPaintView::onViewSizeChanged()
{
    TRACEFUNC;

    if (!notation()) {
        return;
    }

    if (viewport().isValid()) {
        if (!notation()->viewState()->isMatrixInited()) {
            initZoomAndPosition();
        } else {
            m_inputController->updateZoomAfterSizeChange();
        }
    }

    ensureViewportInsideScrollableArea();

    scheduleRedraw();

    emit horizontalScrollChanged();
    emit verticalScrollChanged();
    emit viewportChanged();

    onPlaybackCursorRectChanged();
}

void AbstractNotationPaintView::updateLoopMarkers()
{
    TRACEFUNC;

    const LoopBoundaries& loop = notationPlayback()->loopBoundaries();

    m_loopInMarker->move(loop.loopInTick);
    m_loopOutMarker->move(loop.loopOutTick);

    m_loopInMarker->setVisible(loop.enabled);
    m_loopOutMarker->setVisible(loop.enabled);

    scheduleRedraw();
}

NotationViewInputController* AbstractNotationPaintView::inputController() const
{
    return m_inputController.get();
}

INotationPtr AbstractNotationPaintView::notation() const
{
    return m_notation;
}

INotationInteractionPtr AbstractNotationPaintView::notationInteraction() const
{
    return notation() ? notation()->interaction() : nullptr;
}

bool AbstractNotationPaintView::selectedNote() const
{
    auto interaction = notationInteraction();
    auto selection = interaction ? interaction->selection() : nullptr;
    return selection && !selection->notes().empty();
}

bool AbstractNotationPaintView::selectionMenuVisible() const
{
    auto interaction = notationInteraction();
    auto selection = interaction ? interaction->selection() : nullptr;
    if (!selection || selection->isNone()) {
        return false;
    }
    auto element = selection->element();
    return selection->isRange() || (element && (element->isNote() || element->isRest() || element->isMeasure()));
}

QPointF AbstractNotationPaintView::selectedNotePosition() const
{
    auto interaction = notationInteraction();
    auto selection = interaction ? interaction->selection() : nullptr;
    return selection && !selection->isNone()
           ? fromLogical(selection->canvasBoundingRect().center()).toQPointF() : QPointF();
}

void AbstractNotationPaintView::noteToolAction(const QString& action)
{
    if (action == "zoom-in") {
        zoomIn();
    } else if (action == "zoom-out") {
        zoomOut();
    } else if ((action == "pitch-up" || action == "pitch-down") && selectedNote()) {
        notationInteraction()->movePitch(action == "pitch-up" ? MoveDirection::Up : MoveDirection::Down,
                                        PitchMode::CHROMATIC);
        emit selectedNoteChanged();
    } else if (action == "undo" || action == "redo" || action == "notation-copy" || action == "notation-paste"
               || action == "select-next-chord" || action == "select-prev-chord"
               || action == "select-next-measure" || action == "select-prev-measure"
               || action == "select-staff-above" || action == "select-staff-below") {
        dispatcher()->dispatch(action.toStdString());
        emit selectedNoteChanged();
    }
}

INotationPlaybackPtr AbstractNotationPaintView::notationPlayback() const
{
    return globalContext()->currentMasterNotation() ? globalContext()->currentMasterNotation()->playback() : nullptr;
}

QQuickItem* AbstractNotationPaintView::asItem()
{
    return this;
}

INotationNoteInputPtr AbstractNotationPaintView::notationNoteInput() const
{
    return notationInteraction() ? notationInteraction()->noteInput() : nullptr;
}

INotationElementsPtr AbstractNotationPaintView::notationElements() const
{
    return notation() ? notation()->elements() : nullptr;
}

INotationStylePtr AbstractNotationPaintView::notationStyle() const
{
    return notation() ? notation()->style() : nullptr;
}

INotationSelectionPtr AbstractNotationPaintView::notationSelection() const
{
    return notationInteraction() ? notationInteraction()->selection() : nullptr;
}

void AbstractNotationPaintView::onNoteInputStateChanged()
{
    TRACEFUNC;

    setAcceptHoverEvents(isNoteEnterMode());

#ifdef Q_OS_ANDROID
    //! 重置触摸跟踪状态,防止状态切换时残留的触摸点计数导致行为异常
    m_activeFingerTouchCount = 0;
    m_multiTouchUndoDone = false;
    m_lastNoteInputMs = 0;
#endif

    if (INotationInteractionPtr interaction = notationInteraction()) {
        interaction->hideShadowNote();
        m_shadowNoteRect = RectF();
        scheduleRedraw();
    }
}

void AbstractNotationPaintView::onShowItemRequested(const INotationInteraction::ShowItemRequest& request)
{
    IF_ASSERT_FAILED(request.item) {
        return;
    }

    RectF viewRect = viewport();

    RectF showRect = request.showRect;
    RectF itemBoundingRect = request.item->canvasBoundingRect();

    if (viewRect.width() < showRect.width()) {
        showRect.setLeft(itemBoundingRect.x());
        showRect.setWidth(itemBoundingRect.width());
    }

    if (viewRect.height() < showRect.height()) {
        showRect.setTop(itemBoundingRect.y());
        showRect.setHeight(itemBoundingRect.height());
    }

    adjustCanvasPosition(showRect);
}

bool AbstractNotationPaintView::isNoteEnterMode() const
{
    return notationNoteInput() ? notationNoteInput()->isNoteInputMode() : false;
}

#ifdef Q_OS_ANDROID
bool AbstractNotationPaintView::isStylusActive() const
{
    if (!m_stylusHovering) {
        return false;
    }
    qint64 now = QDateTime::currentMSecsSinceEpoch();
    return (now - m_lastStylusHoverMs < 30000);
}
#endif

void AbstractNotationPaintView::showShadowNote(const PointF& pos)
{
    TRACEFUNC;

    bool visible = notationInteraction()->showShadowNote(pos);

    if (m_shadowNoteRect.isValid()) {
        scheduleRedraw(m_shadowNoteRect);

        if (!visible) {
            m_shadowNoteRect = RectF();
            return;
        }
    }

    RectF shadowNoteRect = fromLogical(notationInteraction()->shadowNoteRect());

    if (shadowNoteRect.isValid()) {
        compensateFloatPart(shadowNoteRect);
        scheduleRedraw(shadowNoteRect);
    }

    m_shadowNoteRect = shadowNoteRect;
}

void AbstractNotationPaintView::showContextMenu(const ElementType& elementType, const QPointF& pos)
{
    TRACEFUNC;

    QPointF _pos = pos;
    if (_pos.isNull()) {
        _pos = QPointF(width() / 2, height() / 2);
    }

    emit showContextMenuRequested(static_cast<int>(elementType), pos);
}

void AbstractNotationPaintView::hideContextMenu()
{
    TRACEFUNC;

    if (m_isContextMenuOpen) {
        emit hideContextMenuRequested();
    }
}

void AbstractNotationPaintView::showElementPopup(const ElementType& elementType)
{
    TRACEFUNC;

    const PopupModelType modelType = AbstractElementPopupModel::modelTypeFromElement(elementType);
    if (m_currentElementPopupType == modelType) {
        // Don't do anything if a popup of this type is already open...
        return;
    }

    emit showElementPopupRequested(modelType);
}

void AbstractNotationPaintView::hideElementPopup(const ElementType& elementType)
{
    TRACEFUNC;

    hideElementPopup(AbstractElementPopupModel::modelTypeFromElement(elementType));
}

void AbstractNotationPaintView::hideElementPopup(PopupModelType modelType)
{
    TRACEFUNC;

    if (m_currentElementPopupType == PopupModelType::TYPE_UNDEFINED) {
        // Popup is already hidden...
        return;
    }

    if (modelType == m_currentElementPopupType || modelType == PopupModelType::TYPE_UNDEFINED) {
        m_currentElementPopupType = PopupModelType::TYPE_UNDEFINED;
        emit hideElementPopupRequested();
    }
}

void AbstractNotationPaintView::toggleElementPopup(const ElementType& elementType)
{
    if (m_currentElementPopupType != PopupModelType::TYPE_UNDEFINED) {
        hideElementPopup(elementType);
        return;
    }

    showElementPopup(elementType);
}

QVariant AbstractNotationPaintView::matrix() const
{
    return Transform::toQTransform(m_matrix);
}

bool AbstractNotationPaintView::elementPopupIsOpen(const ElementType& elementType) const
{
    const PopupModelType modelType = AbstractElementPopupModel::modelTypeFromElement(elementType);
    return m_currentElementPopupType == modelType;
}

void AbstractNotationPaintView::paint(QPainter* qp)
{
    TRACEFUNC;

    RectF rect = RectF::fromQRectF(qp->clipBoundingRect());
    rect = correctDrawRect(rect);

    muse::draw::Painter mup(qp, objectName().toStdString());
    muse::draw::Painter* painter = &mup;

    paintBackground(rect, painter);

    if (!isInited()) {
        return;
    }

    qreal guiScaling = configuration()->guiScaling();

    Transform guiScalingCompensation;
    guiScalingCompensation.scale(guiScaling, guiScaling);
    painter->setWorldTransform(m_matrix * guiScalingCompensation);

    bool isPrinting = publishMode() || m_inputController->readonly();

    notation()->painting()->paintView(painter, toLogical(rect), isPrinting);

    const ui::UiContext uiCtx = uiContextResolver()->currentUiContext();
    const bool isOnNotationPage = uiCtx == ui::UiCtxProjectOpened || uiCtx == ui::UiCtxProjectFocused;

    const INotationNoteInputPtr noteInput = notationNoteInput();
    if (noteInput->isNoteInputMode() && isOnNotationPage) {
        if (noteInput->usingNoteInputMethod(NoteInputMethod::BY_DURATION)
            && !configuration()->useNoteInputCursorInInputByDuration()) {
            m_ruler->paint(painter, noteInput->state());
        } else {
            m_noteInputCursor->paint(painter);
        }
    }

    m_loopInMarker->paint(painter);
    m_loopOutMarker->paint(painter);

    if (notation()->viewMode() == engraving::LayoutMode::LINE) {
        ContinuousPanel::NotationViewContext nvCtx;
        nvCtx.xOffset = m_matrix.dx();
        nvCtx.yOffset = m_matrix.dy();
        nvCtx.scaling = currentScaling();
        nvCtx.fromLogical = [this](const PointF& pos) -> PointF { return fromLogical(pos); };
        m_continuousPanel->paint(*painter, nvCtx);
    }
}

void AbstractNotationPaintView::onNotationSetup()
{
    TRACEFUNC;
    onCurrentNotationChanged();
    onPlayingChanged();

    globalContext()->currentNotationChanged().onNotify(this, [this]() {
        onCurrentNotationChanged();
    });

    playbackController()->isPlayingChanged().onNotify(this, [this]() {
        onPlayingChanged();
    });

    playbackController()->currentPlaybackPositionChanged().onReceive(this, [this](audio::secs_t, midi::tick_t tick) {
        movePlaybackCursor(tick);
    });

    configuration()->foregroundChanged().onNotify(this, [this]() {
        scheduleRedraw();
    });

    uiConfiguration()->currentThemeChanged().onNotify(this, [this]() {
        scheduleRedraw();
    });

    engravingConfiguration()->debuggingOptionsChanged().onNotify(this, [this]() {
        scheduleRedraw();
    });
}

void AbstractNotationPaintView::paintBackground(const RectF& rect, muse::draw::Painter* painter)
{
    TRACEFUNC;

    const QPixmap& wallpaper = configuration()->backgroundWallpaper();

    if (configuration()->backgroundUseColor() || wallpaper.isNull()) {
        painter->fillRect(rect, configuration()->backgroundColor());
    } else {
        painter->drawTiledPixmap(rect, wallpaper, rect.topLeft() - PointF(m_matrix.m31(), m_matrix.m32()));
    }
}

PointF AbstractNotationPaintView::canvasCenter() const
{
    TRACEFUNC;
    RectF canvasRect = m_matrix.map(notationContentRect());

    qreal canvasWidth = canvasRect.width();
    qreal canvasHeight = canvasRect.height();

    qreal x = (width() - canvasWidth) / 2;
    qreal y = (height() - canvasHeight) / 2;

    return toLogical(PointF(x, y));
}

std::pair<qreal, qreal> AbstractNotationPaintView::constraintCanvas(qreal dx, qreal dy) const
{
    TRACEFUNC;
    RectF scrollableArea = scrollableAreaRect();
    RectF viewport = this->viewport();

    // horizontal
    {
        qreal newLeft = viewport.left() - dx;
        if (viewport.width() > scrollableArea.width()) {
            newLeft = scrollableArea.center().x() - viewport.width() / 2;
        } else {
            newLeft = qBound(scrollableArea.left(), newLeft, scrollableArea.right() - viewport.width());
        }
        dx = viewport.left() - newLeft;
    }

    // vertical
    {
        qreal newTop = viewport.top() - dy;
        if (viewport.height() > scrollableArea.height()) {
            newTop = scrollableArea.center().y() - viewport.height() / 2;
        } else {
            newTop = qBound(scrollableArea.top(), newTop, scrollableArea.bottom() - viewport.height());
        }
        dy = viewport.top() - newTop;
    }

    return { dx, dy };
}

PointF AbstractNotationPaintView::viewportTopLeft() const
{
    return toLogical(PointF(0.0, 0.0));
}

RectF AbstractNotationPaintView::viewport() const
{
    return toLogical(RectF(0.0, 0.0, width(), height()));
}

QRectF AbstractNotationPaintView::viewport_property() const
{
    return viewport().toQRectF();
}

RectF AbstractNotationPaintView::notationContentRect() const
{
    TRACEFUNC;
    if (!notationElements()) {
        return RectF();
    }

    RectF result;
    for (const Page* page: notationElements()->pages()) {
        result.unite(page->ldata()->bbox().translated(page->pos()));
    }

    return result;
}

RectF AbstractNotationPaintView::scrollableAreaRect() const
{
    TRACEFUNC;
    RectF viewport = this->viewport();
    qreal overscrollFactor = configuration()->isLimitCanvasScrollArea() ? 0.0 : SCROLL_LIMIT_OFF_OVERSCROLL_FACTOR;

    qreal overscrollX = viewport.width() * overscrollFactor;
    qreal overscrollY = viewport.height() * overscrollFactor;

    return notationContentRect().adjusted(-overscrollX, -overscrollY, overscrollX, overscrollY);
}

qreal AbstractNotationPaintView::horizontalScrollableSize() const
{
    TRACEFUNC;
    RectF viewport = this->viewport();
    RectF contentRect = notationContentRect();

    qreal left = std::min(contentRect.left(), viewport.left());
    qreal right = std::max(contentRect.right(), viewport.right());

    qreal size = 0;
    if ((left < 0) && (right > 0)) {
        size = std::abs(left) + right;
    } else {
        size = std::abs(right) - std::abs(left);
    }

    return size;
}

qreal AbstractNotationPaintView::verticalScrollableSize() const
{
    TRACEFUNC;
    RectF viewport = this->viewport();
    RectF contentRect = notationContentRect();

    qreal top = std::min(contentRect.top(), viewport.top());
    qreal bottom = std::max(contentRect.bottom(), viewport.bottom());

    qreal size = 0;
    if ((top < 0) && (bottom > 0)) {
        size = std::abs(top) + bottom;
    } else {
        size = std::abs(bottom) - std::abs(top);
    }

    return size;
}

qreal AbstractNotationPaintView::horizontalScrollbarSize() const
{
    TRACEFUNC;
    RectF viewport = this->viewport();
    RectF contentRect = notationContentRect();

    if (viewport.left() < contentRect.left()
        && viewport.right() > contentRect.right()) {
        return 0;
    }

    qreal scrollableWidth = horizontalScrollableSize();
    if (qFuzzyIsNull(scrollableWidth)) {
        return 0;
    }

    return viewport.width() / scrollableWidth;
}

qreal AbstractNotationPaintView::verticalScrollbarSize() const
{
    TRACEFUNC;
    RectF viewport = this->viewport();
    RectF contentRect = notationContentRect();

    if (viewport.top() < contentRect.top()
        && viewport.bottom() > contentRect.bottom()) {
        return 0;
    }

    qreal scrollableHeight = verticalScrollableSize();
    if (qFuzzyIsNull(scrollableHeight)) {
        return 0;
    }

    return viewport.height() / scrollableHeight;
}

qreal AbstractNotationPaintView::startHorizontalScrollPosition() const
{
    TRACEFUNC;
    RectF viewport = this->viewport();
    RectF contentRect = notationContentRect();

    if (!viewport.isValid() || !contentRect.isValid()) {
        return 0.0;
    }

    return (viewport.left() - contentRect.left()) / contentRect.width();
}

qreal AbstractNotationPaintView::startVerticalScrollPosition() const
{
    TRACEFUNC;
    RectF viewport = this->viewport();
    RectF contentRect = notationContentRect();

    if (!viewport.isValid() || !contentRect.isValid()) {
        return 0.0;
    }

    return (viewport.top() - contentRect.top()) / contentRect.height();
}

bool AbstractNotationPaintView::adjustCanvasPosition(const RectF& logicRect, bool adjustVertically)
{
    TRACEFUNC;

    RectF viewRect = viewport();

    double viewArea = viewRect.width() * viewRect.height();
    double logicRectArea = logicRect.width() * logicRect.height();

    if (viewArea < logicRectArea) {
        return false;
    }

    if (viewRect.contains(logicRect)) {
        return false;
    }

    constexpr int BORDER_SPACING_RATIO = 3;

    double _spatium = notationStyle()->styleValue(StyleId::spatium).toDouble();
    qreal border = _spatium * BORDER_SPACING_RATIO;
    qreal _scale = currentScaling();
    if (qFuzzyIsNull(_scale)) {
        _scale = 1;
    }

    PointF pos = viewRect.topLeft();
    PointF oldPos = pos;

    RectF showRect = logicRect;

    if (showRect.left() < viewRect.left()) {
        pos.setX(showRect.left() - border);
    } else if (showRect.left() > viewRect.right()) {
        pos.setX(showRect.right() - width() / _scale + border);
    } else if (viewRect.width() >= showRect.width() && showRect.right() > viewRect.right()) {
        pos.setX(showRect.left() - border);
    }

    if (adjustVertically) {
        if (showRect.top() < viewRect.top() && showRect.bottom() < viewRect.bottom()) {
            pos.setY(showRect.top() - border);
        } else if (showRect.top() > viewRect.bottom()) {
            pos.setY(showRect.bottom() - height() / _scale + border);
        } else if (viewRect.height() >= showRect.height() && showRect.bottom() > viewRect.bottom()) {
            pos.setY(showRect.top() - border);
        }
    }

    pos = alignToCurrentPageBorder(showRect, pos);

    if (pos == oldPos) {
        return false;
    }

    return moveCanvasToPosition(pos);
}

bool AbstractNotationPaintView::adjustCanvasPositionSmoothPan(const RectF& cursorRect)
{
    RectF viewRect = viewport();
    PointF pos(cursorRect.x() - (viewRect.width() / 2), viewRect.y());

    if (!viewport().intersects(cursorRect)) {
        pos.setY(cursorRect.y() - (viewRect.height() / 2));
    }

    return moveCanvasToPosition(pos);
}

bool AbstractNotationPaintView::ensureViewportInsideScrollableArea()
{
    TRACEFUNC;

    if (!m_notation) {
        return false;
    }

    auto [dx, dy] = constraintCanvas(0, 0);
    if (qFuzzyIsNull(dx) && qFuzzyIsNull(dy)) {
        return false;
    }

    Transform oldMatrix = m_matrix;
    m_matrix.translate(dx, dy);
    onMatrixChanged(oldMatrix, m_matrix, false);
    return true;
}

bool AbstractNotationPaintView::moveCanvasToPosition(const PointF& logicPos)
{
    TRACEFUNC;

    PointF viewTopLeft = viewportTopLeft();
    Transform oldMatrix = m_matrix;
    if (doMoveCanvas(viewTopLeft.x() - logicPos.x(), viewTopLeft.y() - logicPos.y())) {
        onMatrixChanged(oldMatrix, m_matrix, false);
        return true;
    }

    return false;
}

bool AbstractNotationPaintView::moveCanvas(qreal dx, qreal dy)
{
    TRACEFUNC;

    Transform oldMatrix = m_matrix;
    bool moved = doMoveCanvas(dx, dy);

    if (moved) {
        onMatrixChanged(oldMatrix, m_matrix, false);

        m_autoScrollEnabled = false;
        m_enableAutoScrollTimer.start(2000);

        hideElementPopup();
    }

    return moved;
}

bool AbstractNotationPaintView::doMoveCanvas(qreal dx, qreal dy)
{
    if (!m_notation) {
        return false;
    }

    if (qFuzzyIsNull(dx) && qFuzzyIsNull(dy)) {
        return false;
    }

    auto [correctedDX, correctedDY] = constraintCanvas(dx, dy);
    if (qFuzzyIsNull(correctedDX) && qFuzzyIsNull(correctedDY)) {
        return false;
    }

    m_matrix.translate(correctedDX, correctedDY);

    return true;
}

void AbstractNotationPaintView::scheduleRedraw(const muse::RectF& rect)
{
    QRect qrect = correctDrawRect(rect).toQRect();
    update(qrect);
}

RectF AbstractNotationPaintView::correctDrawRect(const RectF& rect) const
{
    if (!rect.isValid() || rect.isNull()) {
        return RectF(0, 0, width(), height());
    }

    return rect;
}

void AbstractNotationPaintView::moveCanvasVertical(qreal dy)
{
    moveCanvas(0, dy);
}

void AbstractNotationPaintView::moveCanvasHorizontal(qreal dx)
{
    moveCanvas(dx, 0);
}

qreal AbstractNotationPaintView::currentScaling() const
{
    return m_matrix.m11();
}

void AbstractNotationPaintView::setScaling(qreal scaling, const PointF& pos, bool overrideZoomType)
{
    TRACEFUNC;

    if (!m_notation) {
        return;
    }

    hideElementPopup();

    qreal currentScaling = this->currentScaling();

    IF_ASSERT_FAILED(!qFuzzyIsNull(scaling)) {
        return;
    }

    if (qFuzzyCompare(currentScaling, scaling)) {
        return;
    }

    if (qFuzzyIsNull(currentScaling)) {
        currentScaling = 1;
    }

    qreal deltaScaling = scaling / currentScaling;
    scale(deltaScaling, pos, overrideZoomType);
}

void AbstractNotationPaintView::scale(qreal factor, const PointF& pos, bool overrideZoomType)
{
    TRACEFUNC;

    if (!m_notation) {
        return;
    }

    if (qFuzzyCompare(factor, 1.0)) {
        return;
    }

    PointF pointBeforeScaling = toLogical(pos);

    Transform oldMatrix = m_matrix;
    m_matrix.scale(factor, factor);

    PointF pointAfterScaling = toLogical(pos);

    qreal dx = pointAfterScaling.x() - pointBeforeScaling.x();
    qreal dy = pointAfterScaling.y() - pointBeforeScaling.y();

    doMoveCanvas(dx, dy);

    onMatrixChanged(oldMatrix, m_matrix, overrideZoomType);
}

void AbstractNotationPaintView::pinchToZoom(qreal scaleFactor, const QPointF& pos)
{
    if (isInited()) {
        m_inputController->pinchToZoom(scaleFactor, pos);
    }
}

void AbstractNotationPaintView::wheelEvent(QWheelEvent* event)
{
    TRACEFUNC;
    if (isInited()) {
        m_inputController->wheelEvent(event);
    }
}

void AbstractNotationPaintView::forceFocusIn()
{
    TRACEFUNC;
    //! NOTE: Guard against calls during QML scene destruction (e.g. project
    //! close while text editing is active). Without this, forceActiveFocus()
    //! on a semi-destroyed QQuickItem can crash.
    if (!isInited()) {
        return;
    }
    setFocus(true);
    emit activeFocusRequested();
    forceActiveFocus();
}

void AbstractNotationPaintView::onContextMenuIsOpenChanged(bool open)
{
    m_isContextMenuOpen = open;
}

void AbstractNotationPaintView::onElementPopupIsOpenChanged(const PopupModelType& popupType)
{
    m_currentElementPopupType = popupType;
}

void AbstractNotationPaintView::mousePressEvent(QMouseEvent* event)
{
    TRACEFUNC;
    forceFocusIn();

    if (isInited()) {
#ifdef Q_OS_ANDROID
        //! 当手写笔活跃且在 note input 模式时,跳过音符输入。
        //! 这让手指可以滑动乐谱(不输入音符),手写笔仍可输入。
        bool skipNote = isNoteEnterMode() && isStylusActive();

        //! 记录音符输入时间戳(仅在实际输入音符时),用于双指误触防护
        if (isNoteEnterMode() && !skipNote) {
            m_lastNoteInputMs = QDateTime::currentMSecsSinceEpoch();
        }
#endif
        //! NOTE: In Qt 6, QMouseEvent::position() returns item-local logical
        //!       coordinates that are already correct for any UI scale factor.
        //!       The previous sanitizeLocalPos() workaround (which recomputed
        //!       the position via window()->mapFromGlobal(globalPos) +
        //!       mapFromItem(contentItem, ...)) introduced sub-pixel drift
        //!       because the round-trip through global coordinates loses
        //!       precision and can be affected by Qt's internal coordinate
        //!       conversion caches. Using event->position() directly is both
        //!       simpler and more accurate.
        m_inputController->mousePressEvent(event);
    }
}

void AbstractNotationPaintView::mouseMoveEvent(QMouseEvent* event)
{
    TRACEFUNC;
    if (isInited()) {
        m_inputController->mouseMoveEvent(event);
    }
}

void AbstractNotationPaintView::mouseDoubleClickEvent(QMouseEvent* event)
{
    TRACEFUNC;
    forceFocusIn();

    if (isInited()) {
        m_inputController->mouseDoubleClickEvent(event);
    }
}

void AbstractNotationPaintView::mouseReleaseEvent(QMouseEvent* event)
{
    if (isInited()) {
        m_inputController->mouseReleaseEvent(event);
    }
}

void AbstractNotationPaintView::hoverMoveEvent(QHoverEvent* event)
{
    if (isInited()) {
        m_inputController->hoverMoveEvent(event);
    }
}

void AbstractNotationPaintView::tabletEvent(QTabletEvent* event)
{
    //! NOTE: 触控笔 (stylus) 事件处理。
    //! 在 Android 上,Qt 6 可能将 stylus 输入作为 QTabletEvent 派发给 QQuickItem,
    //! 而非合成为 QMouseEvent。如果不显式处理,stylus 悬停/点击将不会触发
    //! hover/mouse 事件链,导致谱面交互失效。
    //!
    //! 本处理器将 QTabletEvent 转换为对应的 QHoverEvent / QMouseEvent,
    //! 复用现有 mousePress/mouseMove/mouseRelease/hoverMove 链路,
    //! 确保 stylus 输入与触控/鼠标行为一致,且坐标转换 (toLogical) 自动生效。
    //!
    //! 关键点:
    //! 1. QTabletEvent::position() 在 Qt 6 上应返回 item-local 逻辑坐标,
    //!    与 QMouseEvent::position() 一致。直接使用即可,无需通过 globalPosition
    //!    转换。之前的 globalPosition 转换在部分设备/缩放下会引入偏差。
    //! 2. QHoverEvent 必须传入不同的 pos 和 oldPos,否则 hoverMoveEvent 会因
    //!    oldPos == pos 提前返回,导致 shadow note 不更新。
    //! 3. QMouseEvent 使用 7 参数构造函数 (无需 windowPos),避免坐标空间混淆。
    if (!isInited()) {
        event->ignore();
        return;
    }

#ifdef Q_OS_ANDROID
    COORD_LOG("[Stylus] tabletEvent type=%d pos=(%.1f,%.1f) buttons=%d",
              (int)event->type(), event->position().x(), event->position().y(),
              (int)event->buttons());
#endif

    QPointF globalPos = event->globalPosition();
    QPointF pos = event->position();

    switch (event->type()) {
    case QEvent::TabletMove: {
        // 悬停 (stylus pen 未接触屏幕) 或 拖动 (已接触)
        Qt::MouseButtons buttons = event->buttons();

        if (buttons == Qt::NoButton) {
            // 悬停:转发到 hoverMoveEvent
            //! NOTE: 传入 m_lastStylusHoverPos 作为 oldPos,使 hoverMoveEvent
            //!       能正确检测位置变化并更新 shadow note。
            //! NOTE: 使用 Qt 6.3+ 新的 QHoverEvent 构造函数 (scenePos, globalPos,
            //!       oldPos) 替代已弃用的 (pos, oldPos) 版本,避免
            //!       -Wdeprecated-declarations 警告被当作错误中断构建。
            QHoverEvent hoverEvent(QEvent::HoverMove, pos, globalPos, m_lastStylusHoverPos);
            m_inputController->hoverMoveEvent(&hoverEvent);
            m_lastStylusHoverPos = pos;
#ifdef Q_OS_ANDROID
            //! 标记手写笔正在悬停,用于在 note input 模式下屏蔽手指触摸
            m_stylusHovering = true;
            m_lastStylusHoverMs = QDateTime::currentMSecsSinceEpoch();
#endif
        } else {
#ifdef Q_OS_ANDROID
            //! 手写笔接触屏幕 (拖动/点击),也更新悬停时间戳
            m_stylusHovering = true;
            m_lastStylusHoverMs = QDateTime::currentMSecsSinceEpoch();
#endif
            // 拖动:转发到 mouseMoveEvent (携带 button 状态)
            //! NOTE: 使用 8 参数构造函数 (含 scenePos),因为 Qt 6.7.3 的
            //!       6 参数版本不接受 Qt::MouseEventSource 参数。
            QMouseEvent mouseEvent(QEvent::MouseMove, pos, pos, globalPos,
                                   Qt::LeftButton, buttons, event->modifiers(),
                                   Qt::MouseEventSynthesizedByQt);
            m_inputController->mouseMoveEvent(&mouseEvent);
        }
        event->accept();
        break;
    }
    case QEvent::TabletPress: {
        QMouseEvent mouseEvent(QEvent::MouseButtonPress, pos, pos, globalPos,
                               Qt::LeftButton, Qt::LeftButton, event->modifiers(),
                               Qt::MouseEventSynthesizedByQt);
        m_inputController->mousePressEvent(&mouseEvent);
        m_lastStylusHoverPos = pos;
        event->accept();
        break;
    }
    case QEvent::TabletRelease: {
        QMouseEvent mouseEvent(QEvent::MouseButtonRelease, pos, pos, globalPos,
                               Qt::LeftButton, Qt::NoButton, event->modifiers(),
                               Qt::MouseEventSynthesizedByQt);
        m_inputController->mouseReleaseEvent(&mouseEvent);
        event->accept();
        break;
    }
    default:
        event->ignore();
        break;
    }
}

bool AbstractNotationPaintView::shortcutOverride(QKeyEvent* event)
{
    if (isInited()) {
        return m_inputController->shortcutOverrideEvent(event);
    }

    return false;
}

void AbstractNotationPaintView::keyPressEvent(QKeyEvent* event)
{
    if (isInited()) {
        m_inputController->keyPressEvent(event);
    }

    if (event->key() == m_lastAcceptedKey) {
        // required to prevent Qt-Quick from changing focus on tab
        m_lastAcceptedKey = -1;
    }

    return;
}

void AbstractNotationPaintView::keyReleaseEvent(QKeyEvent* event)
{
    if (isInited()) {
        m_inputController->keyReleaseEvent(event);
    }
}

bool AbstractNotationPaintView::event(QEvent* event)
{
    QEvent::Type eventType = event->type();

    //! NOTE: QQuickItem does not have a virtual tabletEvent() that would be
    //! called automatically by Qt's event dispatching. We manually route
    //! QTabletEvent (stylus input on Android) to our tabletEvent() handler
    //! so that hover/click from a stylus can be converted to mouse events.
    if (eventType == QEvent::TabletPress || eventType == QEvent::TabletMove || eventType == QEvent::TabletRelease) {
        if (auto* tEvent = dynamic_cast<QTabletEvent*>(event)) {
            tabletEvent(tEvent);
            if (tEvent->isAccepted()) {
                return true;
            }
        }
    }

    auto keyEvent = dynamic_cast<QKeyEvent*>(event);

    bool isContextMenuEvent = ((eventType == QEvent::ShortcutOverride && keyEvent->key() == Qt::Key_Menu)
                               || eventType == QEvent::Type::ContextMenu)
#ifdef Q_OS_ANDROID
    ;
    //! NOTE: On Android, do NOT require hasFocus() for ContextMenu events.
    //! After editing a score element (e.g., text editing), focus may be on
    //! a different QML item. The long-press gesture still generates a
    //! QEvent::ContextMenu targeting this paint view, but hasFocus() would
    //! return false, causing the context menu to never appear.
#else
                               && hasFocus();
#endif

#ifdef Q_OS_ANDROID
    //! NOTE: Android 上长按手势会被 Qt 平台插件合成为 QEvent::ContextMenu。
    //! Previously, m_isCanvasDragged was checked here to suppress the menu
    //! during canvas panning. But this caused long-press to fail after editing
    //! because editing operations can leave drag state stuck (even with the
    //! reset in mousePressEvent, there are race conditions during gesture
    //! recognition). Since Qt's long-press detection already requires the
    //! finger to be stationary for ~500ms, if a ContextMenu event fires, the
    //! user intended a long-press. Always show the menu.
    //! (m_isCanvasDragged check removed for reliability)
#endif

    if (isContextMenuEvent) {
        showContextMenu(m_inputController->selectionType(),
                        fromLogical(m_inputController->selectionElementPos()).toQPointF());
    } else if (eventType == QEvent::Type::ShortcutOverride) {
        bool shouldOverrideShortcut = shortcutOverride(keyEvent);

        if (shouldOverrideShortcut) {
            m_lastAcceptedKey = keyEvent->key();
            keyEvent->accept();
            return true;
        }
    }

    return QQuickPaintedItem::event(event);
}

void AbstractNotationPaintView::inputMethodEvent(QInputMethodEvent* event)
{
    if (isInited()) {
        m_inputController->inputMethodEvent(event);
    }
}

QVariant AbstractNotationPaintView::inputMethodQuery(Qt::InputMethodQuery query) const
{
    if (isInited() && m_inputController->canHandleInputMethodQuery(query)) {
        return m_inputController->inputMethodQuery(query);
    }

    return QQuickPaintedItem::inputMethodQuery(query);
}

void AbstractNotationPaintView::dragEnterEvent(QDragEnterEvent* event)
{
    if (isInited()) {
        m_inputController->dragEnterEvent(event);
    }
}

void AbstractNotationPaintView::dragLeaveEvent(QDragLeaveEvent* event)
{
    if (isInited()) {
        m_inputController->dragLeaveEvent(event);
    }
}

void AbstractNotationPaintView::dragMoveEvent(QDragMoveEvent* event)
{
    if (isInited()) {
        m_inputController->dragMoveEvent(event);
    }
}

void AbstractNotationPaintView::dropEvent(QDropEvent* event)
{
    if (isInited()) {
        m_inputController->dropEvent(event);
    }
}

void AbstractNotationPaintView::setNotation(INotationPtr notation)
{
    m_notation = notation;
    if (m_continuousPanel) {
        m_continuousPanel->setNotation(m_notation);
    }
    if (m_playbackCursor) {
        m_playbackCursor->setNotation(m_notation);
    }
    if (m_loopInMarker) {
        m_loopInMarker->setNotation(m_notation);
    }
    if (m_loopOutMarker) {
        m_loopOutMarker->setNotation(m_notation);
    }
}

void AbstractNotationPaintView::setReadonly(bool readonly)
{
    m_readonly = readonly;
    if (m_inputController) {
        m_inputController->setReadonly(m_readonly);
    }
}

void AbstractNotationPaintView::clear()
{
    Transform oldMatrix = m_matrix;
    m_matrix = Transform();
    m_previousHorizontalScrollPosition = 0;
    m_previousVerticalScrollPosition = 0;
    m_shadowNoteRect = RectF();
    onMatrixChanged(oldMatrix, m_matrix, false);
}

qreal AbstractNotationPaintView::width() const
{
    return QQuickPaintedItem::width();
}

qreal AbstractNotationPaintView::height() const
{
    return QQuickPaintedItem::height();
}

PointF AbstractNotationPaintView::toLogical(const PointF& point) const
{
    return m_matrix.inverted().map(point);
}

PointF AbstractNotationPaintView::toLogical(const QPointF& point) const
{
    //! NOTE: On Android, QMouseEvent::position() synthesized from touch input may
    //! occasionally contain NaN/inf coordinates (especially during multi-touch or
    //! right-after-press edge cases). PointF::fromQPointF calls check_valid() which
    //! would assert on NaN and crash the app. Sanitize here so all callers are safe.
    QPointF sanitized = point;
    if (std::isnan(sanitized.x()) || std::isinf(sanitized.x())) {
        sanitized.setX(0.0);
    }
    if (std::isnan(sanitized.y()) || std::isinf(sanitized.y())) {
        sanitized.setY(0.0);
    }
    return toLogical(PointF::fromQPointF(sanitized));
}

RectF AbstractNotationPaintView::toLogical(const RectF& rect) const
{
    return m_matrix.inverted().map(rect);
}

PointF AbstractNotationPaintView::fromLogical(const PointF& point) const
{
    return m_matrix.map(point);
}

RectF AbstractNotationPaintView::fromLogical(const RectF& rect) const
{
    return m_matrix.map(rect);
}

bool AbstractNotationPaintView::isInited() const
{
    if (qFuzzyIsNull(width()) || qFuzzyIsNull(height())) {
        return false;
    }

    return notation() != nullptr;
}

void AbstractNotationPaintView::onPlayingChanged()
{
    TRACEFUNC;

    if (!notationPlayback()) {
        return;
    }

    bool isPlaying = playbackController()->isPlaying();
    m_playbackCursor->setVisible(isPlaying);

    if (m_playbackCursorItem) {
        m_playbackCursorItem->setVisible(isPlaying);
    }

    m_autoScrollEnabled = true;
    m_enableAutoScrollTimer.stop();

    if (isPlaying) {
        audio::secs_t pos = globalContext()->playbackState()->playbackPosition();
        muse::midi::tick_t tick = notationPlayback()->secToTick(pos);
        movePlaybackCursor(tick);
    } else {
        scheduleRedraw();
    }
}

void AbstractNotationPaintView::movePlaybackCursor(muse::midi::tick_t tick)
{
    TRACEFUNC;

    if (!notationPlayback()) {
        return;
    }

    RectF oldCursorRect = m_playbackCursor->rect();
    m_playbackCursor->move(tick);
    const RectF& newCursorRect = m_playbackCursor->rect();

    if (newCursorRect != oldCursorRect) {
        onPlaybackCursorRectChanged();
    }

    if (!m_playbackCursor->visible() || newCursorRect.isNull()) {
        return;
    }

    if (configuration()->isAutomaticallyPanEnabled()) {
        if ((notation()->viewMode() == engraving::LayoutMode::LINE) && configuration()->isSmoothPanning()
            && adjustCanvasPositionSmoothPan(newCursorRect)) {
            return;
        }

        if (m_autoScrollEnabled) {
            bool adjustVertically = needAdjustCanvasVerticallyWhilePlayback(newCursorRect);
            if (adjustCanvasPosition(newCursorRect, adjustVertically)) {
                return;
            }
        }
    }
}

bool AbstractNotationPaintView::needAdjustCanvasVerticallyWhilePlayback(const RectF& cursorRect)
{
    if (!viewport().intersects(cursorRect)) {
        return true;
    }

    const Page* page = pageByPoint(cursorRect.topRight());
    if (!page) {
        return false;
    }

    int nonEmptySystemCount = 0;

    for (const System* system : page->systems()) {
        if (!system->staves().empty()) {
            nonEmptySystemCount++;
        }
    }

    return nonEmptySystemCount > 1;
}

void AbstractNotationPaintView::onPlaybackCursorRectChanged()
{
    if (!m_playbackCursor || !m_playbackCursorItem) {
        return;
    }

    QRectF cursorRect = fromLogical(m_playbackCursor->rect()).toQRectF();
    cursorRect.setWidth(std::max(std::round(cursorRect.width()), 1.0)); // makes it move more smoothly

    QRectF viewRect(0.0, 0.0, width(), height());
    QRectF newRect = cursorRect.intersected(viewRect);

    m_playbackCursorItem->setX(newRect.x());
    m_playbackCursorItem->setY(newRect.y());
    m_playbackCursorItem->setSize(newRect.size());
}

const Page* AbstractNotationPaintView::pageByPoint(const PointF& point) const
{
    INotationElementsPtr elements = notationElements();
    return elements ? elements->pageByPoint(point) : nullptr;
}

PointF AbstractNotationPaintView::alignToCurrentPageBorder(const RectF& showRect, const PointF& pos) const
{
    TRACEFUNC;

    PointF result = pos;
    const Page* page = pageByPoint(showRect.topLeft());
    if (!page) {
        return result;
    }

    RectF viewRect = viewport();

    if (result.x() < page->x() || viewRect.width() >= page->width()) {
        result.setX(page->x());
    } else if (viewRect.width() < page->width() && viewRect.width() + pos.x() > page->width() + page->x()) {
        result.setX((page->width() + page->x()) - viewRect.width());
    }
    if (result.y() < page->y() || viewRect.height() >= page->height()) {
        result.setY(page->y());
    } else if (viewRect.height() < page->height() && viewRect.height() + pos.y() > page->height() + page->y()) {
        result.setY((page->height() + page->y()) - viewRect.height());
    }

    return result;
}

bool AbstractNotationPaintView::publishMode() const
{
    return m_publishMode;
}

void AbstractNotationPaintView::setPublishMode(bool arg)
{
    if (m_publishMode == arg) {
        return;
    }

    m_publishMode = arg;
    emit publishModeChanged();
}

bool AbstractNotationPaintView::isMainView() const
{
    return m_isMainView;
}

void AbstractNotationPaintView::setIsMainView(bool isMainView)
{
    if (m_isMainView == isMainView) {
        return;
    }

    m_isMainView = isMainView;
    emit isMainViewChanged(m_isMainView);
}

void AbstractNotationPaintView::setPlaybackCursorItem(QQuickItem* cursor)
{
    if (m_playbackCursorItem == cursor) {
        return;
    }

    m_playbackCursorItem = cursor;

    if (m_playbackCursorItem) {
        m_playbackCursorItem->setVisible(playbackController()->isPlaying());
        m_playbackCursorItem->setEnabled(false); // ignore mouse & keyboard events
        m_playbackCursorItem->setProperty("color", configuration()->playbackCursorColor());

        connect(m_playbackCursorItem, &QObject::destroyed, this, [this]() {
            m_playbackCursorItem = nullptr;
        });
    }
}

#ifdef Q_OS_ANDROID
//! NOTE: "Hold + Tap" right-click gesture for Android.
//!
//! Gesture: one finger holds still (>200ms), another finger taps (<300ms).
//! Result: context menu opens at the HELD finger's position.
//!
//! Implementation: eventFilter is installed on the QQuickWindow (see ctor).
//! For most events it only OBSERVES (returns false = not consumed), so normal
//! touch→mouse synthesis and PinchArea zoom continue to work.
//! Exceptions:
//!   - note input mode + stylus active → finger touches consumed
//!   - note input mode + 2nd finger → undo 1st finger's note, consume 2nd press
bool AbstractNotationPaintView::eventFilter(QObject* watched, QEvent* event)
{
    if (watched == window()) {
        QEvent::Type t = event->type();

        //! 触摸事件处理
        if (t == QEvent::TouchBegin || t == QEvent::TouchUpdate || t == QEvent::TouchEnd) {
            auto* te = static_cast<QTouchEvent*>(event);
            const QPointingDevice* dev = te->pointingDevice();

            //! 检测手写笔: Android 上手写笔可能通过 QTouchEvent (设备类型 Stylus)
            //! 或 QTabletEvent 传递。此处检测 QTouchEvent 路径。
            bool isStylus = (dev && (dev->type() == QInputDevice::DeviceType::Stylus
                                     || dev->pointerType() == QPointingDevice::PointerType::Pen));

            if (isStylus) {
                //! 手写笔触摸事件:更新活跃状态,不消费(让事件通过)
                m_stylusHovering = true;
                m_lastStylusHoverMs = QDateTime::currentMSecsSinceEpoch();
                COORD_LOG("[Stylus] QTouchEvent stylus detected, updating hover timestamp");
                //! 手写笔事件不参与 hold+tap 手势检测
                return false;
            }

            //! 手指触摸事件:跟踪活跃触摸点数量
            int prevCount = m_activeFingerTouchCount;
            for (const QEventPoint& pt : te->points()) {
                if (pt.state() == QEventPoint::Pressed) {
                    m_activeFingerTouchCount++;
                } else if (pt.state() == QEventPoint::Released) {
                    m_activeFingerTouchCount = qMax(0, m_activeFingerTouchCount - 1);
                }
            }

            //! 当所有手指释放时,重置多指 undo 标志
            if (m_activeFingerTouchCount == 0) {
                m_multiTouchUndoDone = false;
            }

            //! 在 note input 模式下:
            //! - 手写笔活跃:不消费触摸事件。手指不输入音符(由 inputController
            //!   的 mousePressEvent 跳过 put-note 实现),但仍可单指滑动/双指缩放。
            //! - 无手写笔:双指误触防护,当第二个手指按下时 dispatch undo 撤销
            //!   第一个手指刚输入的音符,让 PinchArea 接管缩放/平移手势。
            if (isInited() && isNoteEnterMode()) {
                qint64 now = QDateTime::currentMSecsSinceEpoch();
                bool stylusActive = m_stylusHovering && (now - m_lastStylusHoverMs < 30000);

                if (stylusActive) {
                    //! 手写笔活跃:不消费触摸事件,让手指可以滑动/缩放。
                    //! 音符输入屏蔽由 inputController 的 mousePressEvent 实现。
                    COORD_LOG("[Stylus] Stylus active, letting finger touch through for pan/zoom");
                } else {
                    //! 无手写笔,双指误触防护:
                    //! 当第二个手指按下时,如果第一个手指刚输入了音符,
                    //! dispatch "undo" 撤销该音符,让 PinchArea 接管手势。
                    if (!m_multiTouchUndoDone
                        && m_activeFingerTouchCount >= 2
                        && prevCount >= 1
                        && m_lastNoteInputMs > 0
                        && (now - m_lastNoteInputMs < 1000)) {
                        COORD_LOG("[MultiTouch] 2nd finger detected, dispatching undo to cancel 1st finger's note");
                        dispatcher()->dispatch("undo");
                        m_multiTouchUndoDone = true;
                        m_lastNoteInputMs = 0;
                    }
                }
            }

            //! Hold+Tap 手势检测 (仅观察,不消费)
            for (const QEventPoint& pt : te->points()) {
                int id = pt.id();
                QEventPoint::State state = pt.state();

                switch (state) {
                case QEventPoint::Pressed:
                    onTouchPointPressed(id, pt.scenePosition());
                    break;
                case QEventPoint::Updated:
                case QEventPoint::Stationary:
                    onTouchPointUpdated(id, pt.scenePosition());
                    break;
                case QEventPoint::Released:
                    onTouchPointReleased(id);
                    break;
                default:
                    break;
                }
            }
        }
        //! 在 note input 模式下,当 >= 2 个手指活跃时,
        //! 消费 MouseButtonPress 防止第二个手指输入音符。
        //! NOTE: Android 上 me->source() 返回 NotSynthesized(0),
        //!       不能用 source 判断是否合成事件,所以直接消费。
        else if (t == QEvent::MouseButtonPress && isInited() && isNoteEnterMode()
                 && m_activeFingerTouchCount >= 2) {
            COORD_LOG("[MultiTouch] Consuming MouseButtonPress (fingerCount=%d)", m_activeFingerTouchCount);
            return true;
        }
    }
    return QQuickPaintedItem::eventFilter(watched, event);
}

void AbstractNotationPaintView::onTouchPointPressed(int id, const QPointF& scenePos)
{
    m_touchTracks[id] = { scenePos, QDateTime::currentMSecsSinceEpoch(), false };
}

void AbstractNotationPaintView::onTouchPointUpdated(int id, const QPointF& scenePos)
{
    auto it = m_touchTracks.find(id);
    if (it == m_touchTracks.end()) {
        return;
    }

    //! NOTE: Mark as moved if the finger drifted more than 24px (Android touch slop).
    //! A "held" finger must stay approximately stationary for the gesture to fire.
    QPointF delta = scenePos - it->scenePos;
    if (delta.manhattanLength() > 24.0 && !it->moved) {
        it->moved = true;
    }
    it->scenePos = scenePos;
}

void AbstractNotationPaintView::onTouchPointReleased(int id)
{
    auto it = m_touchTracks.find(id);
    if (it == m_touchTracks.end()) {
        return;
    }

    qint64 now = QDateTime::currentMSecsSinceEpoch();
    bool isQuickTap = (now - it->pressMs) < 300;

    //! Check "hold + tap" gesture: this finger tapped quickly while another
    //! finger is held (pressed >200ms ago and not moved).
    if (isQuickTap && !m_holdTapTriggered && m_touchTracks.size() >= 2) {
        for (auto otherIt = m_touchTracks.constBegin(); otherIt != m_touchTracks.constEnd(); ++otherIt) {
            if (otherIt.key() == id) {
                continue;
            }

            qint64 heldDuration = now - otherIt.value().pressMs;
            if (heldDuration > 200 && !otherIt.value().moved) {
                //! Gesture detected! Show context menu at the HELD finger's position.
                QPointF heldScenePos = otherIt.value().scenePos;
                QPointF heldItemPos = mapFromScene(heldScenePos);

                if (isInited() && m_inputController) {
                    showContextMenu(m_inputController->selectionType(), heldItemPos);
                    m_holdTapTriggered = true;
                }
                break;
            }
        }
    }

    m_touchTracks.remove(id);

    //! Reset the one-shot trigger when all fingers are released.
    if (m_touchTracks.isEmpty()) {
        m_holdTapTriggered = false;
    }
}
#endif
