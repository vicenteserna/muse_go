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

#include "appearancepreferencesmodel.h"

#include "translation.h"

#include "ui/internal/themeconverter.h"

#include "log.h"

#ifdef Q_OS_ANDROID
#include <QtGui/private/qhighdpiscaling_p.h>
#include <QGuiApplication>
#include <QScreen>
#include <QWindow>
#include <QTimer>
#endif

using namespace mu::appshell;
using namespace mu::notation;
using namespace muse;
using namespace muse::ui;

static constexpr int INVALID_INDEX = -1;

AppearancePreferencesModel::AppearancePreferencesModel(QObject* parent)
    : QObject(parent), muse::Injectable(muse::iocCtxForQmlObject(this))
{
}

void AppearancePreferencesModel::init()
{
    uiConfiguration()->isFollowSystemTheme().notification.onNotify(this, [this]() {
        emit isFollowSystemThemeChanged();
    });

    uiConfiguration()->currentThemeChanged().onNotify(this, [this]() {
        emit themesChanged();
        emit foregroundColorChanged();
    });

    uiConfiguration()->fontChanged().onNotify(this, [this]() {
        emit currentFontIndexChanged();
        emit bodyTextSizeChanged();
    });

    uiConfiguration()->uiScaleFactorChanged().onNotify(this, [this]() {
        emit uiScaleFactorChanged();
    });

    engravingConfiguration()->scoreInversionChanged().onNotify(this, [this]() {
        emit invertScoreColorChanged();
        emit foregroundColorChanged();
    });

    notationConfiguration()->backgroundChanged().onNotify(this, [this]() {
        emit backgroundColorChanged();
        emit backgroundUseColorChanged();
        emit backgroundWallpaperPathChanged();
    });

    notationConfiguration()->foregroundChanged().onNotify(this, [this]() {
        emit foregroundColorChanged();
        emit foregroundUseColorChanged();
        emit foregroundWallpaperPathChanged();
    });
}

bool AppearancePreferencesModel::isFollowSystemThemeAvailable() const
{
    return uiConfiguration()->isFollowSystemThemeAvailable();
}

bool AppearancePreferencesModel::isFollowSystemTheme() const
{
    return uiConfiguration()->isFollowSystemTheme().val;
}

void AppearancePreferencesModel::setFollowSystemTheme(bool enabled)
{
    if (enabled == isFollowSystemTheme()) {
        return;
    }

    uiConfiguration()->setFollowSystemTheme(enabled);
}

bool AppearancePreferencesModel::highContrastEnabled() const
{
    return uiConfiguration()->isHighContrast();
}

QVariantList AppearancePreferencesModel::generalThemes() const
{
    QVariantList result;

    for (const ThemeInfo& theme: allThemes()) {
        if (theme.codeKey == LIGHT_THEME_CODE || theme.codeKey == DARK_THEME_CODE) {
            result << ThemeConverter::toMap(theme);
        }
    }

    return result;
}

QVariantList AppearancePreferencesModel::highContrastThemes() const
{
    QVariantList result;

    for (const ThemeInfo& theme : allThemes()) {
        if (theme.codeKey == HIGH_CONTRAST_WHITE_THEME_CODE || theme.codeKey == HIGH_CONTRAST_BLACK_THEME_CODE) {
            result << ThemeConverter::toMap(theme);
        }
    }

    return result;
}

QStringList AppearancePreferencesModel::accentColors() const
{
    return uiConfiguration()->possibleAccentColors();
}

void AppearancePreferencesModel::resetAppearancePreferencesToDefault()
{
    uiConfiguration()->resetThemes();
    uiConfiguration()->resetFonts();
    notationConfiguration()->resetBackground();
    notationConfiguration()->resetForeground();
}

void AppearancePreferencesModel::setNewColor(const QColor& newColor, ColorType colorType)
{
    switch (colorType) {
    case AccentColor:
        uiConfiguration()->setCurrentThemeStyleValue(ThemeStyleKey::ACCENT_COLOR, Val(newColor));
        break;
    case TextAndIconsColor:
        uiConfiguration()->setCurrentThemeStyleValue(ThemeStyleKey::FONT_PRIMARY_COLOR, Val(newColor));
        break;
    case DisabledColor:
        NOT_IMPLEMENTED;
        return;
    case BorderColor:
        uiConfiguration()->setCurrentThemeStyleValue(ThemeStyleKey::STROKE_COLOR, Val(newColor));
        break;
    }

    emit themesChanged();
}

QStringList AppearancePreferencesModel::allFonts() const
{
    return uiConfiguration()->possibleFontFamilies();
}

QStringList AppearancePreferencesModel::wallpaperPathFilter() const
{
    return { muse::qtrc("appshell/preferences", "Images") + " (*.jpg *.jpeg *.png *.bmp *.tif *.tiff)",
             muse::qtrc("appshell/preferences", "All") + " (*)" };
}

QString AppearancePreferencesModel::wallpapersDir() const
{
    return notationConfiguration()->wallpapersDefaultDirPath().toQString();
}

void AppearancePreferencesModel::restartApplication()
{
    //! NOTE: Dispatches the "restart" action registered in ApplicationActionController::init().
    //!       On Android, this triggers `application()->restart()` which relaunches
    //!       the same Activity via JNI Intent. Because QT_SCALE_FACTOR is read
    //!       once at QApplication construction, this is the only way to apply
    //!       a UI scale change.
    //!
    //! IMPORTANT: The PreferencesDialog opens a settings transaction via
    //!       configuration()->startEditSettings() (see PreferencesModel::load).
    //!       While the transaction is open, all setLocalValue() calls only
    //!       update the in-memory cache — they are NOT written to disk until
    //!       configuration()->applySettings() (commit) is called.
    //!
    //!       If the user clicks "Restart Now" without first clicking "Apply"
    //!       or "OK" to close the dialog, the transaction is still open and
    //!       the new UI scale factor exists only in memory. The relaunched
    //!       process would read the OLD value from disk, so the scale change
    //!       would silently fail to take effect.
    //!
    //!       Therefore, we MUST commit the transaction here BEFORE dispatching
    //!       "restart". This writes all pending settings changes to disk so
    //!       the new process picks them up. The dialog's own "Apply" handler
    //!       (PreferencesDialog.qml onApplyRequested) also calls applySettings,
    //!       but calling it twice is harmless — the second call is a no-op
    //!       if there are no pending changes.
    configuration()->applySettings();

    dispatcher()->dispatch("restart");
}

void AppearancePreferencesModel::setHighContrastEnabled(bool enabled)
{
    if (highContrastEnabled() == enabled) {
        return;
    }

    uiConfiguration()->setIsHighContrast(enabled);
}

QString AppearancePreferencesModel::currentThemeCode() const
{
    return QString::fromStdString(currentTheme().codeKey);
}

int AppearancePreferencesModel::currentAccentColorIndex() const
{
    QStringList allColors = accentColors();
    QString color = currentTheme().values[ACCENT_COLOR].toString().toLower();

    for (int i = 0; i < static_cast<int>(allColors.size()); ++i) {
        if (allColors[i].toLower() == color) {
            return i;
        }
    }

    return INVALID_INDEX;
}

ThemeInfo AppearancePreferencesModel::currentTheme() const
{
    return uiConfiguration()->currentTheme();
}

ThemeList AppearancePreferencesModel::allThemes() const
{
    return uiConfiguration()->themes();
}

int AppearancePreferencesModel::currentFontIndex() const
{
    QString currentFont = QString::fromStdString(uiConfiguration()->fontFamily());
    return allFonts().indexOf(currentFont);
}

int AppearancePreferencesModel::bodyTextSize() const
{
    return uiConfiguration()->fontSize(FontSizeType::BODY);
}

double AppearancePreferencesModel::uiScaleFactor() const
{
    return uiConfiguration()->uiScaleFactor();
}

bool AppearancePreferencesModel::backgroundUseColor() const
{
    return notationConfiguration()->backgroundUseColor();
}

QColor AppearancePreferencesModel::backgroundColor() const
{
    return notationConfiguration()->backgroundColor();
}

QString AppearancePreferencesModel::backgroundWallpaperPath() const
{
    return notationConfiguration()->backgroundWallpaperPath().toQString();
}

bool AppearancePreferencesModel::foregroundUseColor() const
{
    return notationConfiguration()->foregroundUseColor();
}

QColor AppearancePreferencesModel::foregroundColor() const
{
    return notationConfiguration()->foregroundColor();
}

QString AppearancePreferencesModel::foregroundWallpaperPath() const
{
    return notationConfiguration()->foregroundWallpaperPath().toQString();
}

bool AppearancePreferencesModel::scoreInversionEnabled() const
{
    return engravingConfiguration()->scoreInversionEnabled();
}

void AppearancePreferencesModel::setCurrentThemeCode(const QString& themeCode)
{
    if (themeCode == currentThemeCode() && !isFollowSystemTheme()) {
        return;
    }

    uiConfiguration()->setCurrentTheme(themeCodeFromString(themeCode));
}

void AppearancePreferencesModel::setCurrentAccentColorIndex(int index)
{
    if (index < 0 || index >= accentColors().size()) {
        return;
    }

    if (index == currentAccentColorIndex()) {
        return;
    }

    QColor color = accentColors()[index];
    uiConfiguration()->setCurrentThemeStyleValue(ThemeStyleKey::ACCENT_COLOR, Val(color));
}

void AppearancePreferencesModel::setCurrentFontIndex(int index)
{
    QStringList fonts = allFonts();

    if (index < 0 || index >= fonts.size()) {
        return;
    }

    uiConfiguration()->setFontFamily(fonts[index].toStdString());
    emit currentFontIndexChanged();
}

void AppearancePreferencesModel::setBodyTextSize(int size)
{
    if (size == bodyTextSize() || size <= 0) {
        return;
    }

    uiConfiguration()->setBodyFontSize(size);
    emit bodyTextSizeChanged();
}

void AppearancePreferencesModel::setUiScaleFactor(double factor)
{
    if (factor == uiScaleFactor()) {
        return;
    }

    uiConfiguration()->setUiScaleFactor(factor);
    emit uiScaleFactorChanged();

#ifdef Q_OS_ANDROID
    //! NOTE: Apply the new UI scale factor immediately at runtime using Qt's
    //!       private QHighDpiScaling API. QT_SCALE_FACTOR (env var) is only
    //!       read once at QApplication construction, so without this call the
    //!       scale change would have no visible effect until the app restarts.
    //!
    //!       QHighDpiScaling::setGlobalFactor() updates the global scale and
    //!       notifies all screens, which triggers window geometry updates and
    //!       QML re-layout. This gives the user immediate visual feedback.
    //!
    //!       We still show "Restart required" because some cached resources
    //!       (font metrics, texture atlases, etc.) may not update perfectly
    //!       at runtime; a restart guarantees a clean re-init.
    QHighDpiScaling::setGlobalFactor(factor);

    //! NOTE: After QHighDpiScaling::setGlobalFactor(), Qt updates the screen's
    //!       logical DPI but does NOT automatically resize/relayout existing
    //!       windows. We must force each top-level window to re-read its screen
    //!       geometry and recompute its layout.
    //!
    //!       The most reliable way is:
    //!       (1) For maximized windows (the Android main window): toggle to
    //!           Windowed then back to Maximized. This forces Qt to re-read
    //!           the new logical screen size (which is now smaller/larger due
    //!           to the scale change) and resize the window accordingly.
    //!       (2) Then call requestUpdate() to trigger a full QML re-layout.
    //!       (3) Also emit a screen change signal so QML bindings that depend
    //!           on Screen.width/height re-evaluate.
    //!
    //!       Using QTimer::singleShot(0, ...) defers the window manipulation
    //!       to the next event loop iteration, allowing the scale factor
    //!       change to fully propagate through Qt's internal state before
    //!       we touch window geometry.
    QTimer::singleShot(0, this, [this]() {
        for (QWindow* window : QGuiApplication::topLevelWindows()) {
            if (!window) {
                continue;
            }

            if (window->visibility() == QWindow::Maximized
                || window->visibility() == QWindow::FullScreen) {
                //! Toggle visibility to force geometry recompute
                QWindow::Visibility savedVisibility = window->visibility();
                window->setVisibility(QWindow::Windowed);
                window->requestUpdate();
                //! Restore maximized/fullscreen on next frame
                QTimer::singleShot(0, this, [window, savedVisibility]() {
                    if (window) {
                        window->setVisibility(savedVisibility);
                        window->requestUpdate();
                    }
                });
            } else {
                window->requestUpdate();
            }
        }

        //! Also update QT_SCALE_FACTOR env var so any code that reads it
        //! directly (e.g. for QSettings persistence on restart) gets the
        //! new value. This does NOT affect already-created Qt objects.
        qputenv("QT_SCALE_FACTOR", QString::number(uiScaleFactor(), 'f', 2).toUtf8());
    });
#endif
}

void AppearancePreferencesModel::setBackgroundUseColor(bool value)
{
    if (value == backgroundUseColor()) {
        return;
    }

    notationConfiguration()->setBackgroundUseColor(value);
    emit backgroundUseColorChanged();
}

void AppearancePreferencesModel::setBackgroundColor(const QColor& color)
{
    if (color == backgroundColor()) {
        return;
    }

    notationConfiguration()->setBackgroundColor(color);
    emit backgroundColorChanged();
}

void AppearancePreferencesModel::setBackgroundWallpaperPath(const QString& path)
{
    if (path == backgroundWallpaperPath()) {
        return;
    }

    notationConfiguration()->setBackgroundWallpaperPath(path);
    emit backgroundWallpaperPathChanged();
}

void AppearancePreferencesModel::setForegroundUseColor(bool value)
{
    if (value == foregroundUseColor()) {
        return;
    }

    notationConfiguration()->setForegroundUseColor(value);
    emit foregroundUseColorChanged();
}

void AppearancePreferencesModel::setForegroundColor(const QColor& color)
{
    if (color == foregroundColor()) {
        return;
    }

    notationConfiguration()->setForegroundColor(color);
    emit foregroundColorChanged();
}

void AppearancePreferencesModel::setForegroundWallpaperPath(const QString& path)
{
    if (path == foregroundWallpaperPath()) {
        return;
    }

    notationConfiguration()->setForegroundWallpaperPath(path);
    emit foregroundWallpaperPathChanged();
}

void AppearancePreferencesModel::setScoreInversionEnabled(bool value)
{
    if (value == scoreInversionEnabled()) {
        return;
    }

    engravingConfiguration()->setScoreInversionEnabled(value);
    emit invertScoreColorChanged();
}
