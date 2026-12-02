/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * Android JNI bridge: registers a native callback so Android VIEW intents
 * (e.g. opening a .mscz file) are delivered as QFileOpenEvent on the Qt
 * event loop.
 *
 * On non-Android platforms, registerNatives() is a no-op.
 */

#ifndef MUSE_APP_ANDROID_FILEOPEN_BRIDGE_H
#define MUSE_APP_ANDROID_FILEOPEN_BRIDGE_H

class AndroidFileOpenBridge
{
public:
    static void registerNatives();
};

#endif // MUSE_APP_ANDROID_FILEOPEN_BRIDGE_H
