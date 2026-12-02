/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * Android JNI bridge: registers native callback for MuseScoreQtActivity
 * so Android VIEW intents (e.g. opening a .mscz file from a file manager)
 * are forwarded into the Qt event loop as QFileOpenEvent.
 *
 * The Java side (MuseScoreQtActivity.java) captures VIEW intents in
 * onCreate() / onNewIntent() and calls nativeOpenUrl(String). If the
 * native method is not yet registered (during very early startup before
 * the C++ side has loaded), Java stashes the URL and C++ later invokes
 * MuseScoreQtActivity.deliverPendingUrlIfAny() to flush it.
 */

#include "androidfileopenbridge.h"

#include <QtGlobal>   // defines Q_OS_ANDROID on Android targets

#ifdef Q_OS_ANDROID

#include <QJniObject>
#include <QJniEnvironment>
#include <QFileOpenEvent>
#include <QCoreApplication>
#include <QUrl>
#include <QtGlobal>

#include <jni.h>
#include <android/log.h>

#ifndef ALOGI
#define ALOGI(...) __android_log_print(ANDROID_LOG_INFO,  "MuseScore", __VA_ARGS__)
#endif
#ifndef ALOGE
#define ALOGE(...) __android_log_print(ANDROID_LOG_ERROR, "MuseScore", __VA_ARGS__)
#endif

namespace {

static void nativeOpenUrl(JNIEnv* env, jclass /*clazz*/, jstring urlStr)
{
    ALOGI("nativeOpenUrl: ENTER");
    if (!env || !urlStr) {
        ALOGE("nativeOpenUrl: null env or urlStr");
        return;
    }
    const char* chars = env->GetStringUTFChars(urlStr, nullptr);
    if (!chars) {
        ALOGE("nativeOpenUrl: GetStringUTFChars returned null");
        return;
    }
    QString urlStrQt = QString::fromUtf8(chars);
    env->ReleaseStringUTFChars(urlStr, chars);

    QUrl url(urlStrQt);
    ALOGI("nativeOpenUrl: received url=%s scheme=%s isLocalFile=%d",
          url.toString().toUtf8().constData(),
          url.scheme().toUtf8().constData(),
          url.isLocalFile());

    // Post a QFileOpenEvent to qApp so ApplicationActionController::eventFilter
    // (which listens for FileOpen events) picks it up on the Qt event loop.
    QFileOpenEvent* ev = new QFileOpenEvent(url);
    QCoreApplication::postEvent(qApp, ev);
    ALOGI("nativeOpenUrl: QFileOpenEvent posted");
}
} // namespace

void AndroidFileOpenBridge::registerNatives()
{
    ALOGI("AndroidFileOpenBridge::registerNatives: ENTER");

    QJniEnvironment env;
    if (!env.jniEnv()) {
        ALOGE("AndroidFileOpenBridge: no JNI environment available");
        return;
    }
    ALOGI("AndroidFileOpenBridge: JNI environment OK");

    jclass cls = env->FindClass("org/musescore/android/MuseScoreQtActivity");
    if (!cls) {
        ALOGE("AndroidFileOpenBridge: MuseScoreQtActivity class not found");
        return;
    }
    ALOGI("AndroidFileOpenBridge: class found");

    JNINativeMethod methods[] = {
        { "nativeOpenUrl", "(Ljava/lang/String;)V", reinterpret_cast<void*>(nativeOpenUrl) },
    };
    int rc = env->RegisterNatives(cls, methods, 1);
    if (rc != 0) {
        ALOGE("AndroidFileOpenBridge: RegisterNatives failed rc=%d", rc);
    } else {
        ALOGI("AndroidFileOpenBridge: RegisterNatives OK");
    }
    env->DeleteLocalRef(cls);

    ALOGI("AndroidFileOpenBridge: calling deliverPendingUrlIfAny");
    // Now that natives are registered, flush any pending VIEW URL that was
    // captured by the Java side before this point (e.g. when the app was
    // launched fresh from a VIEW intent — captureViewIntent in onCreate()
    // would have stashed it because nativeOpenUrl was not yet available).
    QJniObject::callStaticMethod<void>("org/musescore/android/MuseScoreQtActivity",
                                       "deliverPendingUrlIfAny",
                                       "()V");
    ALOGI("AndroidFileOpenBridge::registerNatives: EXIT");
}

#else

void AndroidFileOpenBridge::registerNatives()
{
    // No-op on non-Android platforms.
}

#endif // Q_OS_ANDROID
