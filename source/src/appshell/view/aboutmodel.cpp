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
#include "aboutmodel.h"

#include "translation.h"

#include <QApplication>
#include <QClipboard>
#include <QUrl>
#include <QSysInfo>
#include <QScreen>
#include <QGuiApplication>
#include <cstring>

//! 从 main.cpp 获取签名校验状态
extern "C" const char* muses_goSignatureStatus();

using namespace mu::appshell;

AboutModel::AboutModel(QObject* parent)
    : QObject(parent), muse::Injectable(muse::iocCtxForQmlObject(this))
{
}

QString AboutModel::museScoreVersion() const
{
    QString version = QString::fromStdString(configuration()->museScoreVersion());
    return application()->unstable()
           ? muse::qtrc("appshell/about", "Unstable prerelease for %1").arg(version)
           : version;
}

QString AboutModel::museScoreRevision() const
{
    return QString::fromStdString(configuration()->museScoreRevision());
}

QVariantMap AboutModel::museScoreUrl() const
{
    QUrl museScoreUrl(QString::fromStdString(configuration()->museScoreUrl()));
    return makeUrl(museScoreUrl, false);
}

QVariantMap AboutModel::museScoreForumUrl() const
{
    QUrl museScoreForumUrl(QString::fromStdString(configuration()->museScoreForumUrl()));
    return makeUrl(museScoreForumUrl);
}

QVariantMap AboutModel::museScoreContributionUrl() const
{
    QUrl museScoreContributionUrl(QString::fromStdString(configuration()->museScoreContributionUrl()));
    return makeUrl(museScoreContributionUrl);
}

QVariantMap AboutModel::museScorePrivacyPolicyUrl() const
{
    QUrl museScorePrivacyPolicyUrl(QString::fromStdString(updateConfiguration()->museScorePrivacyPolicyUrl()));
    return makeUrl(museScorePrivacyPolicyUrl);
}

QVariantMap AboutModel::musicXMLLicenseUrl() const
{
    QUrl musicXMLLicenseUrl(QString::fromStdString(configuration()->musicXMLLicenseUrl()));
    return makeUrl(musicXMLLicenseUrl);
}

QVariantMap AboutModel::musicXMLLicenseDeedUrl() const
{
    QUrl musicXMLLicenseDeedUrl(QString::fromStdString(configuration()->musicXMLLicenseDeedUrl()));
    return makeUrl(musicXMLLicenseDeedUrl);
}

QString AboutModel::muses_goProjectName() const
{
    return "muses_go";
}

QString AboutModel::muses_goPorter() const
{
    return muse::qtrc("appshell/about", "\u4e91\u4e91");
}

QString AboutModel::muses_goSupportGroup() const
{
    return "347973837";
}

QString AboutModel::muses_goAndroidVersion() const
{
    return "Android " + QSysInfo::productVersion();
}

QString AboutModel::muses_goAbi() const
{
    return QSysInfo::buildAbi();
}

QString AboutModel::muses_goPortVersion() const
{
    //! NOTE: Keep in sync with the constant in loadingscreenview.cpp
    return "1.0.2";
}

QString AboutModel::systemInfoString() const
{
    QStringList info;
    info << muse::qtrc("appshell/about", "OS: %1").arg(QSysInfo::prettyProductName());
    info << muse::qtrc("appshell/about", "Kernel: %1 %2").arg(QSysInfo::kernelType(), QSysInfo::kernelVersion());
    info << muse::qtrc("appshell/about", "CPU Architecture: %1").arg(QSysInfo::currentCpuArchitecture());
    info << muse::qtrc("appshell/about", "Build ABI: %1").arg(QSysInfo::buildAbi());
    info << muse::qtrc("appshell/about", "Word Size: %1-bit").arg(QString::number(QSysInfo::WordSize));

    QScreen* screen = QGuiApplication::primaryScreen();
    if (screen) {
        info << muse::qtrc("appshell/about", "Screen: %1x%2, DPI: %3")
             .arg(QString::number(screen->size().width()),
                  QString::number(screen->size().height()),
                  QString::number(static_cast<int>(screen->physicalDotsPerInch())));
    }

    return info.join("\n");
}

QString AboutModel::deviceInfoString() const
{
    QStringList info;
    info << muse::qtrc("appshell/about", "Machine: %1").arg(QSysInfo::machineHostName());
    info << muse::qtrc("appshell/about", "Product: %1 %2").arg(QSysInfo::productType(), QSysInfo::productVersion());
    return info.join("\n");
}

bool AboutModel::isOfficialBuild() const
{
    const char* status = muses_goSignatureStatus();
    return strcmp(status, "OFFICIAL") == 0;
}

QString AboutModel::buildSignatureStatus() const
{
    return QString::fromLatin1(muses_goSignatureStatus());
}

void AboutModel::copyRevisionToClipboard() const
{
    QApplication::clipboard()->setText(
        QString("OS: %1, Arch.: %2, MuseScore Studio version (%3-bit): %4-%5, revision: github-musescore-musescore-%6")
        .arg(QSysInfo::prettyProductName()
             + ((QSysInfo::productType() == "windows" && (QSysInfo::productVersion() == "10" || QSysInfo::productVersion() == "11"))
                ? " or later" : ""))
        .arg(QSysInfo::currentCpuArchitecture())
        .arg(QSysInfo::WordSize)
        .arg(application()->version().toString())
        .arg(application()->build())
        .arg(application()->revision()));
}

void AboutModel::copyInfoToClipboard() const
{
    QString info = "muses_go\n";
    info += "Version: " + museScoreVersion() + "\n";
    info += "Revision: " + museScoreRevision() + "\n";
    info += muse::qtrc("appshell/about", "Ported by: %1").arg(muses_goPorter()) + "\n";
    info += muse::qtrc("appshell/about", "Tech Support: QQ Group %1").arg(muses_goSupportGroup()) + "\n";
    info += muses_goAndroidVersion() + "\n";
    info += "ABI: " + muses_goAbi() + "\n";
    info += muse::qtrc("appshell/about", "muses_go Porting Solution Version: %1").arg(muses_goPortVersion()) + "\n";
    info += "Build Signature: " + buildSignatureStatus() + "\n";
    if (!isOfficialBuild()) {
        info += "*** UNOFFICIAL BUILD - NOT FROM HOCLOUDTECHNOLOGYSTUDIO ***\n";
    }
    info += "\n";
    info += systemInfoString() + "\n";
    info += deviceInfoString();

    QApplication::clipboard()->setText(info);
}

void AboutModel::toggleDevMode()
{
    globalConfiguration()->setDevModeEnabled(!globalConfiguration()->devModeEnabled());
}

QVariantMap AboutModel::makeUrl(const QUrl& url, bool showPath) const
{
    QVariantMap urlMap;
    urlMap["url"] = url.toString();
    urlMap["displayName"] = showPath ? url.host() + url.path() : url.host();

    return urlMap;
}
