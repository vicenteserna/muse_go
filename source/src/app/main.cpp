/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * MuseScore Studio
 * Music Composition & Notation
 *
 * Copyright (C) 2021 MuseScore Limited and others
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

#include <csignal>

#include <QApplication>
#include <QStyleHints>
#include <QQuickWindow>
#include <QSslSocket>

#ifdef Q_OS_ANDROID
#include <QtPlugin>
Q_IMPORT_PLUGIN(Muse_UiPlugin)
Q_IMPORT_PLUGIN(Muse_UiComponentsPlugin)
Q_IMPORT_PLUGIN(Muse_CloudPlugin)
Q_IMPORT_PLUGIN(Muse_DockPlugin)
Q_IMPORT_PLUGIN(Muse_DiagnosticsPlugin)
Q_IMPORT_PLUGIN(Muse_ExtensionsPlugin)
Q_IMPORT_PLUGIN(Muse_LearnPlugin)
Q_IMPORT_PLUGIN(Muse_MpePlugin)
Q_IMPORT_PLUGIN(Muse_ShortcutsPlugin)
Q_IMPORT_PLUGIN(Muse_ToastPlugin)
Q_IMPORT_PLUGIN(Muse_ToursPlugin)
Q_IMPORT_PLUGIN(MuseScore_EngravingPlugin)
Q_IMPORT_PLUGIN(MuseScore_InspectorPlugin)
Q_IMPORT_PLUGIN(MuseScore_InstrumentsScenePlugin)
Q_IMPORT_PLUGIN(MuseScore_MuseSoundsPlugin)
Q_IMPORT_PLUGIN(MuseScore_NotationScenePlugin)
Q_IMPORT_PLUGIN(MuseScore_PalettePlugin)
Q_IMPORT_PLUGIN(MuseScore_PlaybackPlugin)
Q_IMPORT_PLUGIN(MuseScore_PreferencesPlugin)
Q_IMPORT_PLUGIN(MuseScore_ProjectPlugin)
Q_IMPORT_PLUGIN(MuseScore_AppShellPlugin)
Q_IMPORT_PLUGIN(Muse_GraphicalEffectsPlugin)
#endif

#include "appfactory.h"
#include "internal/commandlineparser.h"
#include "global/iapplication.h"
#ifdef Q_OS_ANDROID
#include "internal/androidfileopenbridge.h"
#endif

#include "muse_framework_config.h"
#include "app_config.h"

#include "log.h"

#if !defined(MUSE_MODULE_DIAGNOSTICS_CRASHPAD_CLIENT) && !defined(Q_OS_ANDROID)
static void crashCallback(int signum)
{
    const char* signame = "UNKNOWN SIGNAME";
    const char* sigdescript = "";
    switch (signum) {
    case SIGILL:
        signame = "SIGILL";
        sigdescript = "Illegal Instruction";
        break;
    case SIGSEGV:
        signame = "SIGSEGV";
        sigdescript =  "Invalid memory reference";
        break;
    }
    LOGE() << "Oops! Application crashed with signal: [" << signum << "] " << signame << "-" << sigdescript;
    exit(EXIT_FAILURE);
}

#endif

static void app_init_qrc()
{
    Q_INIT_RESOURCE(app);
    // QML modules are linked statically on Android, so make sure the app-shell
    // module's QML and cached QML resources are registered before loading Main.qml.
    Q_INIT_RESOURCE(appshell_qml_raw_qml_0);
    Q_INIT_RESOURCE(appshell_qml_raw_qml_1);
    Q_INIT_RESOURCE(qmlcache_appshell_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_AppShell);

    // The Android build links QML modules as static archives. Pull their
    // resource initializers into the app so both qmldir files and cached QML
    // components are visible to the engine at runtime.
    Q_INIT_RESOURCE(qmake_Muse_Ui);
    Q_INIT_RESOURCE(muse_ui_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_ui_qml);
    Q_INIT_RESOURCE(qmake_Muse_UiComponents);
    Q_INIT_RESOURCE(muse_uicomponents_qml_raw_qml_0);
    Q_INIT_RESOURCE(muse_uicomponents_qml_raw_qml_1);
    Q_INIT_RESOURCE(qmlcache_muse_uicomponents_qml);
    Q_INIT_RESOURCE(qmake_Muse_Cloud);
    Q_INIT_RESOURCE(muse_cloud_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_cloud_qml);
    Q_INIT_RESOURCE(qmake_Muse_Dock);
    Q_INIT_RESOURCE(muse_dockwindow_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_dockwindow_qml);
    Q_INIT_RESOURCE(qmake_Muse_Diagnostics);
    Q_INIT_RESOURCE(muse_diagnostics_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_diagnostics_qml);
    Q_INIT_RESOURCE(qmake_Muse_Extensions);
    Q_INIT_RESOURCE(muse_extensions_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_extensions_qml);
    Q_INIT_RESOURCE(qmake_Muse_Learn);
    Q_INIT_RESOURCE(muse_learn_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_learn_qml);
    Q_INIT_RESOURCE(qmake_Muse_Mpe);
    Q_INIT_RESOURCE(muse_mpe_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_mpe_qml);
    Q_INIT_RESOURCE(qmake_Muse_Shortcuts);
    Q_INIT_RESOURCE(muse_shortcuts_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_shortcuts_qml);
    Q_INIT_RESOURCE(qmake_Muse_Toast);
    Q_INIT_RESOURCE(muse_toast_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_toast_qml);
    Q_INIT_RESOURCE(qmake_Muse_Tours);
    Q_INIT_RESOURCE(muse_tours_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_tours_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_Engraving);
    Q_INIT_RESOURCE(engraving_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_engraving_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_Inspector);
    Q_INIT_RESOURCE(inspector_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_inspector_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_InstrumentsScene);
    Q_INIT_RESOURCE(instrumentsscene_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_instrumentsscene_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_MuseSounds);
    Q_INIT_RESOURCE(musesounds_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_musesounds_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_NotationScene);
    Q_INIT_RESOURCE(notationscene_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_notationscene_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_Palette);
    Q_INIT_RESOURCE(palette_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_palette_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_Playback);
    Q_INIT_RESOURCE(playback_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_playback_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_Preferences);
    Q_INIT_RESOURCE(preferences_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_preferences_qml);
    Q_INIT_RESOURCE(qmake_MuseScore_Project);
    Q_INIT_RESOURCE(project_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_project_qml);
    Q_INIT_RESOURCE(qmake_Muse_GraphicalEffects);
    Q_INIT_RESOURCE(muse_graphicaleffects_qml_raw_qml_0);
    Q_INIT_RESOURCE(qmlcache_muse_graphicaleffects_qml);

#ifdef Q_OS_WIN
    Q_INIT_RESOURCE(app_win);
#endif
}

int main(int argc, char** argv)
{
#if !defined(MUSE_MODULE_DIAGNOSTICS_CRASHPAD_CLIENT) && !defined(Q_OS_ANDROID)
    signal(SIGSEGV, crashCallback);
    signal(SIGILL, crashCallback);
    signal(SIGFPE, crashCallback);
#endif

    // ====================================================
    // Setup global Qt application variables
    // ====================================================

    app_init_qrc();

    qputenv("QT_STYLE_OVERRIDE", "Fusion");
    qputenv("QML_DISABLE_DISK_CACHE", "true");

    // HACK: Workaround for crash #28840. This disables the incremental GC
    if (!qEnvironmentVariableIsSet("MU_QV4_GC_TIMELIMIT")) {
        qputenv("QV4_GC_TIMELIMIT", "0");
    }

    if (!qEnvironmentVariableIsSet("QT_QUICK_FLICKABLE_WHEEL_DECELERATION")) {
        qputenv("QT_QUICK_FLICKABLE_WHEEL_DECELERATION", "5000");
    }

#if defined(Q_OS_LINUX) && !defined(Q_OS_ANDROID)
    if (qEnvironmentVariable("MU_QT_QPA_PLATFORM") != "offscreen") {
        qputenv("QT_QPA_PLATFORMTHEME", "gtk3");
    }

    //! NOTE Forced X11, with Wayland there are a number of problems now
    if (qEnvironmentVariable("MU_QT_QPA_PLATFORM") == "") {
        qputenv("QT_QPA_PLATFORM", "xcb");
    }
#endif

#ifdef Q_OS_ANDROID
    qputenv("QT_QPA_PLATFORM", "android");
#endif

#ifdef Q_OS_WIN
    // NOTE: There are some problems with rendering the application window on some integrated graphics processors
    //       see https://github.com/musescore/MuseScore/issues/8270
    if (!qEnvironmentVariableIsSet("QT_OPENGL_BUGLIST")) {
        qputenv("QT_OPENGL_BUGLIST", ":/resources/win_opengl_buglist.json");
    }
#endif

    QGuiApplication::styleHints()->setMousePressAndHoldInterval(250);

// Can't use MUSE_APP_TITLE until next major release, because this "application name" is used to determine
// where user settings are stored. Changing it would result in all user settings being lost.
#ifdef MUSE_APP_UNSTABLE
    QCoreApplication::setApplicationName("MuseScore4Development");
#else
    QCoreApplication::setApplicationName("MuseScore4");
#endif
    QCoreApplication::setOrganizationName("MuseScore");
    QCoreApplication::setOrganizationDomain("musescore.org");
    QCoreApplication::setApplicationVersion(MUSE_APP_VERSION);

#if !defined(Q_OS_WIN) && !defined(Q_OS_DARWIN) && !defined(Q_OS_WASM)
    // Any OS that uses Freedesktop.org Desktop Entry Specification (e.g. Linux, BSD)
#ifndef MUSE_APP_INSTALL_SUFFIX
#define MUSE_APP_INSTALL_SUFFIX ""
#endif
    QGuiApplication::setDesktopFileName("org.musescore.MuseScore" MUSE_APP_INSTALL_SUFFIX);
#endif

    using namespace muse;
    using namespace mu::app;

    auto fixSslBackend = []() {
#ifdef Q_OS_WIN
        // NOTE: Force schannel backend. Qt prefers OpenSSL when qopensslbackend.dll
        //       is present, which can crash on ABI mismatch with bundled OpenSSL.
        //       see https://github.com/musescore/MuseScore/issues/33401
        QSslSocket::setActiveBackend("schannel");
#endif
    };

    // ====================================================
    // Parse command line options
    // ====================================================
#ifdef MUE_ENABLE_CONSOLEAPP
    CommandLineParser commandLineParser;
    commandLineParser.init();
    commandLineParser.parse(argc, argv);

    IApplication::RunMode runMode = commandLineParser.runMode();
    QCoreApplication* qapp = nullptr;

    if (runMode == IApplication::RunMode::AudioPluginRegistration) {
        qapp = new QCoreApplication(argc, argv);
    } else {
        qapp = new QApplication(argc, argv);
    }

    fixSslBackend();

    commandLineParser.processBuiltinArgs(*qapp);
    CmdOptions opt = commandLineParser.options();

#else
    QCoreApplication* qapp = new QApplication(argc, argv);

    fixSslBackend();

    CmdOptions opt;
    opt.runMode = IApplication::RunMode::GuiApp;
#endif

#ifdef Q_OS_ANDROID
    AndroidFileOpenBridge::registerNatives();
#endif

    AppFactory f;
    std::shared_ptr<muse::IApplication> app = f.newApp(opt);

    app->setup();

    app->setupNewContext();

    LOGI() << QString("SSL Info: supported: %1, build: %2, runtime: %3, active backend: %4, available backends: %5")
        .arg(QSslSocket::supportsSsl())
        .arg(QSslSocket::sslLibraryBuildVersionString())
        .arg(QSslSocket::sslLibraryVersionString())
        .arg(QSslSocket::activeBackend())
        .arg(QSslSocket::availableBackends().join(", "));

    // ====================================================
    // Run main loop
    // ====================================================
    int code = qapp->exec();

    // ====================================================
    // Quit
    // ====================================================

    app->finish();

    delete qapp;

    LOGI() << "Goodbye!! code: " << code;
    return code;
}
