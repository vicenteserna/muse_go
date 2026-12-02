/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * MuseScore Studio
 * Music Composition & Notation
 *
 * Copyright (C) 2023 MuseScore Limited and others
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
#include "notationstubmodule.h"

#include <QFile>
#include <QDir>
#include <QQmlEngine>
#include <QDebug>

#ifdef Q_OS_ANDROID
#include <android/log.h>
#endif

#include "modularity/ioc.h"
#include "ui/iuiengine.h"
#include "iapplication.h"
#include "log.h"

#include "notationconfigurationstub.h"
#include "instrumentsrepositorystub.h"

using namespace mu::notation;
using namespace muse;
using namespace muse::modularity;

static void notation_init_qrc()
{
    Q_INIT_RESOURCE(notation);
}

NotationModule::NotationModule()
{
    qDebug() << "MUSESCORE_DEBUG: notation stub CONSTRUCTOR CALLED";
#ifdef Q_OS_ANDROID
    __android_log_print(ANDROID_LOG_INFO, "MuseScore", "notation stub: CONSTRUCTOR CALLED");
#endif
}

std::string NotationModule::moduleName() const
{
    qDebug() << "MUSESCORE_DEBUG: notation stub moduleName() CALLED";
#ifdef Q_OS_ANDROID
    __android_log_print(ANDROID_LOG_INFO, "MuseScore", "notation stub: moduleName() CALLED");
#endif
    return "notation_stub";
}

void NotationModule::registerExports()
{
    qDebug() << "MUSESCORE_DEBUG: notation stub registerExports CALLED";
#ifdef Q_OS_ANDROID
    __android_log_print(ANDROID_LOG_INFO, "MuseScore", "notation stub: registerExports CALLED");
#endif
    ioc()->registerExport<INotationConfiguration>(moduleName(), new NotationConfigurationStub());
    ioc()->registerExport<IInstrumentsRepository>(moduleName(), new InstrumentsRepositoryStub());
}

void NotationModule::registerResources()
{
    qDebug() << "MUSESCORE_DEBUG: notation stub registerResources CALLED";
#ifdef Q_OS_ANDROID
    __android_log_print(ANDROID_LOG_INFO, "MuseScore", "notation stub: registerResources CALLED");
#endif
    notation_init_qrc();
    qDebug() << "MUSESCORE_DEBUG: notation stub Q_INIT_RESOURCE done";
#ifdef Q_OS_ANDROID
    __android_log_print(ANDROID_LOG_INFO, "MuseScore", "notation stub: Q_INIT_RESOURCE(notation) done");
#endif
}

void NotationModule::registerUiTypes()
{
    qDebug() << "MUSESCORE_DEBUG: notation stub registerUiTypes CALLED";
#ifdef Q_OS_ANDROID
    __android_log_print(ANDROID_LOG_INFO, "MuseScore", "notation stub: registerUiTypes CALLED");
#endif
    std::shared_ptr<muse::ui::IUiEngine> ui = ioc()->resolve<muse::ui::IUiEngine>(moduleName());
    if (ui) {
        qDebug() << "MUSESCORE_DEBUG: notation stub IUiEngine resolved";
#ifdef Q_OS_ANDROID
        __android_log_print(ANDROID_LOG_INFO, "MuseScore", "notation stub: IUiEngine resolved, addSourceImportPath: %s", notation_QML_IMPORT);
#endif
        ui->addSourceImportPath(notation_QML_IMPORT);
    } else {
        qDebug() << "MUSESCORE_DEBUG: notation stub IUiEngine could NOT be resolved";
#ifdef Q_OS_ANDROID
        __android_log_print(ANDROID_LOG_WARN, "MuseScore", "notation stub: IUiEngine could NOT be resolved");
#endif
    }
}

void NotationModule::onInit(const IApplication::RunMode& mode)
{
    (void)mode;

#ifdef Q_OS_ANDROID
    __android_log_print(ANDROID_LOG_INFO, "MuseScore", "notation stub: onInit CALLED - verifying QRC resources");
#endif

    LOGI() << "notation stub: onInit - verifying QRC resources";

    //! 1. Verify QRC file existence
    QString qmldirPath = ":/qml/MuseScore/NotationScene/qmldir";
    bool qmldirExists = QFile::exists(qmldirPath);
    LOGI() << "notation stub: qmldir path: " << qmldirPath << " exists: " << qmldirExists;

    if (qmldirExists) {
        //! 2. Read qmldir content
        QFile f(qmldirPath);
        if (f.open(QIODevice::ReadOnly | QIODevice::Text)) {
            QString content = QString::fromUtf8(f.readAll());
            LOGI() << "notation stub: qmldir content:\n" << content;
            f.close();
        } else {
            LOGW() << "notation stub: failed to open qmldir";
        }
    }

    //! 3. List all files in :/qml/MuseScore/NotationScene/
    QDir dir(":/qml/MuseScore/NotationScene");
    if (dir.exists()) {
        QStringList entries = dir.entryList(QDir::Files);
        LOGI() << "notation stub: directory listing for :/qml/MuseScore/NotationScene:";
        for (const QString& e : entries) {
            LOGI() << "  - " << e;
        }
    } else {
        LOGW() << "notation stub: directory :/qml/MuseScore/NotationScene does NOT exist";

        //! Try parent directory to see what's available
        QDir parent(":/qml/MuseScore");
        if (parent.exists()) {
            LOGI() << "notation stub: parent :/qml/MuseScore exists, entries:";
            for (const QString& e : parent.entryList(QDir::Dirs | QDir::Files)) {
                LOGI() << "  - " << e;
            }
        } else {
            LOGW() << "notation stub: parent :/qml/MuseScore does NOT exist";

            QDir root(":/qml");
            if (root.exists()) {
                LOGI() << "notation stub: :/qml exists, top-level entries:";
                for (const QString& e : root.entryList(QDir::Dirs | QDir::Files)) {
                    LOGI() << "  - " << e;
                }
            } else {
                LOGE() << "notation stub: :/qml does NOT exist at all!";
            }
        }
    }

    //! 4. Check QML engine import paths
    std::shared_ptr<muse::ui::IUiEngine> ui = ioc()->resolve<muse::ui::IUiEngine>(moduleName());
    if (ui) {
        QQmlEngine* engine = ui->qmlEngine();
        if (engine) {
            LOGI() << "notation stub: QML engine import paths:";
            for (const QString& p : engine->importPathList()) {
                LOGI() << "  - " << p;
            }
        } else {
            LOGW() << "notation stub: QML engine is null";
        }
    } else {
        LOGW() << "notation stub: IUiEngine could not be resolved in onInit";
    }
}
