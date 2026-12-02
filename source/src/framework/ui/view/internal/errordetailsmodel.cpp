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

#include "errordetailsmodel.h"

#include <QApplication>
#include <QClipboard>
#include <QTextDocument>
#include <QJniObject>
#include <QJniEnvironment>
#include <QStandardPaths>
#include <QFile>
#include <QTextStream>
#include <QDir>
#include <QFuture>

#ifdef Q_OS_ANDROID
#include <android/log.h>
#include <QGuiApplication>
#endif

#include "log.h"

using namespace muse::ui;

static const QString ERROR_TEXT_KEY("errorText");
static const QString ERROR_PLAIN_TEXT_KEY("errorPlainText");

static QString toPlainText(const QString& html)
{
    QTextDocument doc;
    doc.setHtml(html);

    return doc.toPlainText();
}

ErrorDetailsModel::ErrorDetailsModel(QObject* parent)
    : QAbstractListModel(parent)
{
}

QVariant ErrorDetailsModel::data(const QModelIndex& index, int role) const
{
    if (!index.isValid() || index.row() >= rowCount()) {
        return QVariant();
    }

    const QVariantMap& item = m_items.at(index.row());
    switch (role) {
    case ErrorText: return item[ERROR_TEXT_KEY];
    case ErrorPlainText: return item[ERROR_PLAIN_TEXT_KEY];
    }

    return QVariant();
}

int ErrorDetailsModel::rowCount(const QModelIndex&) const
{
    return m_items.size();
}

QHash<int, QByteArray> ErrorDetailsModel::roleNames() const
{
    static const QHash<int, QByteArray> roles = {
        { ErrorText, ERROR_TEXT_KEY.toUtf8() },
        { ErrorPlainText, ERROR_PLAIN_TEXT_KEY.toUtf8() },
    };

    return roles;
}

void ErrorDetailsModel::load(const QString& detailedText)
{
    TRACEFUNC;

    beginResetModel();

    QStringList errors = detailedText.split('\n');

    for (const QString& error : errors) {
        QVariantMap item;
        item[ERROR_TEXT_KEY] = error;
        item[ERROR_PLAIN_TEXT_KEY] = toPlainText(error);

        m_items << item;
    }

    endResetModel();
}

bool ErrorDetailsModel::copyDetailsToClipboard()
{
    QClipboard* clipboard = QGuiApplication::clipboard();
    if (!clipboard || m_items.empty()) {
        return false;
    }

    QString text;
    int lastIdx = m_items.size() - 1;

    for (int i = 0; i < m_items.size(); ++i) {
        text += m_items[i][ERROR_PLAIN_TEXT_KEY].toString();

        if (i != lastIdx) {
            text += "\n";
        }
    }

    clipboard->setText(text);

    return true;
}

QString ErrorDetailsModel::fullPlainText() const
{
    QString text;
    int lastIdx = m_items.size() - 1;

    for (int i = 0; i < m_items.size(); ++i) {
        text += m_items[i][ERROR_PLAIN_TEXT_KEY].toString();
        if (i != lastIdx) {
            text += "\n";
        }
    }

    return text;
}

bool ErrorDetailsModel::shareDetails()
{
    if (m_items.empty()) {
        return false;
    }

    QString text = fullPlainText();

#ifdef Q_OS_ANDROID
    //! NOTE: Android 崩溃日志分享 — 通过 Java Activity 方法实现。
    //!
    //!       Qt 应用特殊性:
    //!       必须用 QNativeInterface::QAndroidApplication::runOnAndroidMainThread()
    //!       在 Android UI 线程执行,否则从 Qt 线程调用 startActivity 会导致
    //!       系统 share sheet 行为异常(只显示少数应用)。
    //!
    //!       分享逻辑放在 Java MuseScoreQtActivity.shareCrashLog() 中,因为:
    //!       1. this 保证是 Activity context (FileProvider 和 startActivity 的正确 Context)
    //!       2. 避免 JNI 类型签名陷阱 (putExtra 返回 Intent 等)
    //!       3. Java try-catch 提供清晰的错误日志

    //! 1. 将完整崩溃日志写入 .log 文件
    QString shareDir = QStandardPaths::writableLocation(QStandardPaths::AppLocalDataLocation);
    if (shareDir.isEmpty()) {
        shareDir = "/data/data/com.hodtech.muses_go/files";
    }
    shareDir += "/share";
    QDir().mkpath(shareDir);

    QString shareFile = shareDir + "/crash_report.log";
    {
        QFile f(shareFile);
        if (!f.open(QIODevice::WriteOnly | QIODevice::Truncate | QIODevice::Text)) {
            __android_log_print(ANDROID_LOG_ERROR, "muses_go", "shareDetails: failed to open %s",
                                 shareFile.toUtf8().constData());
            return false;
        }
        QTextStream stream(&f);
        stream << text;
        f.close();
    }

    __android_log_print(ANDROID_LOG_INFO, "muses_go", "shareDetails: wrote %lld bytes to %s",
                        (long long)text.length(), shareFile.toUtf8().constData());

    //! 2. 在 Android UI 线程调用 Java Activity 的 shareCrashLog 方法
    bool success = false;
    auto future = QNativeInterface::QAndroidApplication::runOnAndroidMainThread([&shareFile, &text, &success]() {
        QJniObject activity = QNativeInterface::QAndroidApplication::context();
        if (!activity.isValid()) {
            __android_log_print(ANDROID_LOG_ERROR, "muses_go", "shareDetails: activity invalid");
            return;
        }

        __android_log_print(ANDROID_LOG_INFO, "muses_go",
                            "shareDetails: isActivityContext=%d",
                            QNativeInterface::QAndroidApplication::isActivityContext());

        QJniObject jPath = QJniObject::fromString(shareFile);
        QJniObject jText = QJniObject::fromString(text);
        activity.callMethod<void>(
            "shareCrashLog",
            "(Ljava/lang/String;Ljava/lang/String;)V",
            jPath.object<jstring>(), jText.object<jstring>());

        QJniEnvironment env;
        if (env->ExceptionCheck()) {
            env->ExceptionDescribe();
            env->ExceptionClear();
            __android_log_print(ANDROID_LOG_ERROR, "muses_go", "shareDetails: JNI exception");
            return;
        }

        success = true;
    });

    future.waitForFinished();
    return success;

#else
    //! NOTE: 非 Android 平台回退到剪贴板
    QGuiApplication::clipboard()->setText(text);
    return true;
#endif
}
