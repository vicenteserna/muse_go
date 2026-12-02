# SPDX-License-Identifier: GPL-3.0-only
# MuseScore-Studio-CLA-applies
#
# MuseScore Studio
# Music Composition & Notation
#
# Copyright (C) 2026 MuseScore Limited and others
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU General Public License version 3 as
# published by the Free Software Foundation.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU General Public License for more details.
#
# You should have received a copy of the GNU General Public License
# along with this program. If not, see <https://www.gnu.org/licenses/>.

muse_create_qml_module(appshell_qml FOR appshell)

if (OS_IS_ANDROID)
    set(APPSHELL_DEVTOOLS_PAGE DevTools/DevToolsPageAndroid.qml)
    set_source_files_properties(${APPSHELL_DEVTOOLS_PAGE} PROPERTIES
        QT_QML_SOURCE_TYPENAME DevToolsPage
    )
    set(APPSHELL_WINDOW_CONTENT WindowContentAndroid.qml)
    set_source_files_properties(${APPSHELL_WINDOW_CONTENT} PROPERTIES
        QT_QML_SOURCE_TYPENAME WindowContent
    )
else()
    set(APPSHELL_DEVTOOLS_PAGE DevTools/DevToolsPage.qml)
    set(APPSHELL_WINDOW_CONTENT WindowContent.qml)
endif()

qt_add_qml_module(appshell_qml
    URI MuseScore.AppShell
    VERSION 1.0
    SOURCES
        aboutmodel.cpp
        aboutmodel.h
        appmenumodel.cpp
        appmenumodel.h
        DevTools/Settings/settingslistmodel.cpp
        DevTools/Settings/settingslistmodel.h
        FirstLaunchSetup/firstlaunchsetupmodel.cpp
        FirstLaunchSetup/firstlaunchsetupmodel.h
        FirstLaunchSetup/themespagemodel.cpp
        FirstLaunchSetup/themespagemodel.h
        FirstLaunchSetup/tutorialspagemodel.cpp
        FirstLaunchSetup/tutorialspagemodel.h
        maintoolbarmodel.cpp
        maintoolbarmodel.h
        mainwindowtitleprovider.cpp
        mainwindowtitleprovider.h
        notationpagemodel.cpp
        notationpagemodel.h
        notationstatusbarmodel.cpp
        notationstatusbarmodel.h
        PublishPage/publishtoolbarmodel.cpp
        PublishPage/publishtoolbarmodel.h
        welcomedialogmodel.cpp
        welcomedialogmodel.h
    QML_FILES
        AboutDialog.qml
        AboutMusicXMLDialog.qml
        AppWindow.qml
        DevTools/CorruptScore/CorruptScoreDevTools.qml
        DevTools/CrashHandler/CrashHandlerDevTools.qml
        DevTools/DevToolsMenu.qml
        ${APPSHELL_DEVTOOLS_PAGE}
        DevTools/Extensions/ExtensionsListView.qml
        DevTools/Gallery/GeneralComponentsGallery.qml
        DevTools/Interactive/InteractiveTests.qml
        DevTools/KeyNav/KeyNavExample.qml
        DevTools/KeyNav/KeyNavSection.qml
        DevTools/KeyNav/KeyNavSubSection.qml
        DevTools/MPE/ArticulationsProfileEditorView.qml
        DevTools/Settings/SettingsPage.qml
        FirstLaunchSetup/FirstLaunchSetupDialog.qml
        FirstLaunchSetup/Page.qml
        FirstLaunchSetup/PlaybackPage.qml
        FirstLaunchSetup/ThemesPage.qml
        FirstLaunchSetup/TutorialsPage.qml
        HomePage/HomeMenu.qml
        HomePage/HomePage.qml
        HomePage/PluginsPage.qml
        MainToolBar.qml
        NotationPage/NotationPage.qml
        NotationPage/NotationStatusBar.qml
        NotationReviewPage/NotationReviewPage.qml
        NotationReviewPage/ReviewNotationView.qml
        platform/AppButtonBackground.qml
        platform/AppMenuBar.qml
        platform/PlatformMenuBar.qml
        PublishPage/PublishPage.qml
        PublishPage/PublishToolBar.qml
        WelcomeDialog.qml
        ${APPSHELL_WINDOW_CONTENT}
    RESOURCES
        FirstLaunchSetup/resources/MuseSounds.png
        FirstLaunchSetup/resources/VideoTutorials.png
        resources/mu_logo.svg
        resources/muses_go_logo.jpg
    IMPORTS
        Muse.Ui
        Muse.UiComponents
        Muse.GraphicalEffects
        Muse.Cloud
        Muse.Dock
        Muse.Diagnostics
        Muse.Extensions
        Muse.Learn
        Muse.Mpe
        Muse.Shortcuts
        Muse.Toast
        Muse.Tours
        MuseScore.Engraving
        MuseScore.Inspector
        MuseScore.InstrumentsScene
        MuseScore.MuseSounds
        MuseScore.NotationScene
        MuseScore.Palette
        MuseScore.Playback
        MuseScore.Preferences
        MuseScore.Project
)

if (OS_IS_MAC)
    qt_target_qml_sources(appshell_qml 
        QML_FILES
            platform/mac/Main.qml
    )
elseif(OS_IS_WIN)
    qt_target_qml_sources(appshell_qml 
        QML_FILES
            platform/win/AppSystemButtons.qml
            platform/win/AppTitleBar.qml
            platform/win/Main.qml
    )
elseif(OS_IS_LIN OR OS_IS_FREEBSD)
    qt_target_qml_sources(appshell_qml 
        QML_FILES
            platform/linux/Main.qml
    )
elseif(OS_IS_ANDROID)
    qt_target_qml_sources(appshell_qml
        QML_FILES
            Main.qml
    )
else()
    message(FATAL_ERROR "Unsupported OS")
endif()

if (NOT OS_IS_MAC)
    target_sources(appshell_qml PRIVATE
        navigableappmenumodel.cpp
        navigableappmenumodel.h
    )

    # we use QKeyMapper to fix https://github.com/musescore/MuseScore/issues/10181
    if (NOT TARGET Qt6::GuiPrivate)
        find_package(Qt6 REQUIRED COMPONENTS GuiPrivate)
    endif()
    target_link_libraries(appshell_qml PRIVATE Qt6::GuiPrivate)
endif(NOT OS_IS_MAC)

fixup_qml_module_dependencies(appshell_qml)

# Not adding this to the QML module because it isn't really part of the QML code
qt_add_resources(appshell_qml appshell_qml_resources
    PREFIX
        /
    FILES
        resources/OnlineSoundsPreview.gif
)

# Necessary for the auto-generated sources
target_include_directories(appshell_qml PRIVATE
    DevTools/Settings
    FirstLaunchSetup
    PublishPage
)
