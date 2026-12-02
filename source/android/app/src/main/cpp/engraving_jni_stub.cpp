// SPDX-License-Identifier: GPL-3.0-only
/*
 * MuseScore Android - EngravingBridge JNI Stub
 *
 * Skeleton APK 阶段的最小 native 实现:
 *  - 实现 [org.musescore.android.EngravingBridge] 中所有 external 方法签名,
 *    使 `System.loadLibrary("musescore_jni")` 成功、`isLoaded = true`;
 *  - 所有方法返回安全默认值(false / null / 0),不执行实际 engraving 调用;
 *  - 通过 `__android_log_print` 输出 stub 调用日志,便于运行时观测。
 *
 * 后续接入完整 MuseScore C++ engraving 模块时,本文件可被
 * `src/engraving/jni/engraving_jni.cpp` 替代,CMake target 重定向即可。
 */

#include <jni.h>
#include <android/log.h>

#define LOG_TAG "EngravingBridge"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern "C" {

// ============================================================================
// JNI_OnLoad: 库加载时由 ART 调用
// ============================================================================
JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* reserved)
{
    (void)reserved;
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }
    LOGI("libmusescore_jni.so (stub) loaded");
    return JNI_VERSION_1_6;
}

// ============================================================================
// nativeInit(): 占位,返回 true 让 Kotlin 端认为初始化成功
// ============================================================================
JNIEXPORT jboolean JNICALL
Java_org_musescore_android_EngravingBridge_nativeInit(JNIEnv* env, jobject thiz)
{
    (void)env;
    (void)thiz;
    LOGI("nativeInit (stub): placeholder");
    return JNI_TRUE;
}

// ============================================================================
// openScore(): stub 返回 0(无效句柄)
// ============================================================================
JNIEXPORT jlong JNICALL
Java_org_musescore_android_EngravingBridge_openScore(JNIEnv* env, jobject thiz, jstring uri)
{
    (void)thiz;
    const char* uriStr = uri ? env->GetStringUTFChars(uri, nullptr) : nullptr;
    LOGW("openScore (stub): returning 0 for uri=%s", uriStr ? uriStr : "(null)");
    if (uriStr) {
        env->ReleaseStringUTFChars(uri, uriStr);
    }
    return 0L;
}

// ============================================================================
// closeScore(): no-op
// ============================================================================
JNIEXPORT void JNICALL
Java_org_musescore_android_EngravingBridge_closeScore(JNIEnv* env, jobject thiz, jlong handle)
{
    (void)env;
    (void)thiz;
    LOGI("closeScore (stub): handle=%lld (no-op)", static_cast<long long>(handle));
}

// ============================================================================
// getScoreTitle(): 返回空字符串
// ============================================================================
JNIEXPORT jstring JNICALL
Java_org_musescore_android_EngravingBridge_getScoreTitle(JNIEnv* env, jobject thiz, jlong handle)
{
    (void)thiz;
    (void)handle;
    LOGW("getScoreTitle (stub): returning empty string");
    return env->NewStringUTF("");
}

// ============================================================================
// getMeasureCount(): 返回 0
// ============================================================================
JNIEXPORT jint JNICALL
Java_org_musescore_android_EngravingBridge_getMeasureCount(JNIEnv* env, jobject thiz, jlong handle)
{
    (void)env;
    (void)thiz;
    (void)handle;
    LOGW("getMeasureCount (stub): returning 0");
    return 0;
}

// ============================================================================
// renderToBitmap(): 返回 nullptr
// ============================================================================
JNIEXPORT jobject JNICALL
Java_org_musescore_android_EngravingBridge_renderToBitmap(JNIEnv* env, jobject thiz,
                                                            jlong handle, jint width, jint height, jfloat scale)
{
    (void)thiz;
    (void)scale;
    LOGW("renderToBitmap (stub): handle=%lld w=%d h=%d -> null",
         static_cast<long long>(handle), width, height);
    return nullptr;
}

// ============================================================================
// setViewport(): no-op
// ============================================================================
JNIEXPORT void JNICALL
Java_org_musescore_android_EngravingBridge_setViewport(JNIEnv* env, jobject thiz,
                                                         jlong handle, jfloat scale, jfloat tx, jfloat ty)
{
    (void)env;
    (void)thiz;
    (void)handle;
    (void)scale;
    (void)tx;
    (void)ty;
    // 静默 no-op,避免日志噪声
}

// ============================================================================
// setDeviceProfile(): 仅记录日志
// ============================================================================
JNIEXPORT void JNICALL
Java_org_musescore_android_EngravingBridge_setDeviceProfile(JNIEnv* env, jobject thiz,
                                                              jint densityDpi, jfloat density,
                                                              jfloat xdpi, jfloat ydpi,
                                                              jint widthPx, jint heightPx,
                                                              jboolean isTablet)
{
    (void)env;
    (void)thiz;
    LOGI("setDeviceProfile (stub): dpi=%d density=%.2f xdpi=%.2f ydpi=%.2f px=%dx%d tablet=%d",
         densityDpi, density, xdpi, ydpi, widthPx, heightPx, isTablet);
}

// ============================================================================
// saveScore(): 返回 false
// ============================================================================
JNIEXPORT jboolean JNICALL
Java_org_musescore_android_EngravingBridge_saveScore(JNIEnv* env, jobject thiz, jlong handle, jstring path)
{
    (void)thiz;
    const char* pathStr = path ? env->GetStringUTFChars(path, nullptr) : nullptr;
    LOGW("saveScore (stub): handle=%lld path=%s -> false",
         static_cast<long long>(handle), pathStr ? pathStr : "(null)");
    if (pathStr) {
        env->ReleaseStringUTFChars(path, pathStr);
    }
    return JNI_FALSE;
}

} // extern "C"
