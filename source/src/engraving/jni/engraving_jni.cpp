// SPDX-License-Identifier: GPL-3.0-only
// MuseScore-Studio-CLA-applies
//
// MuseScore Studio
// Music Composition & Notation
//
// Copyright (C) 2026 MuseScore Limited
//
// libengraving_jni.so 的 JNI 入口
// 包名映射:org.musescore.android.EngravingBridge -> Java_org_musescore_android_EngravingBridge_*
//
// 调用链:Kotlin (EngravingBridge.kt)
//         -> JNI 边界(本文件)
//         -> mu::engraving C++ API(MasterScore / MscReader / MscWriter / muse::draw::Painter)
//
// 已核实的上游 API(基于 src/engraving/ 实际源码):
//   - mu::engraving::compat::ScoreAccess::createMasterScoreWithBaseStyle(iocCtx)
//       -> 创建 MasterScore(MasterScore 构造函数为 private,必须走 ScoreAccess)
//   - mu::engraving::compat::loadMsczOrMscx(score, path, ignoreVersionError)
//       -> 读取 .mscz/.mscx 文件,返回 muse::Ret
//   - mu::engraving::MscReader / MscWriter(由 loadMsczOrMscx / MscSaver 内部使用)
//   - mu::engraving::MasterScore::name() -> String(返回文件名,无扩展名)
//   - mu::engraving::Score::metaTag(u"workTitle") -> String(返回谱面标题)
//   - mu::engraving::Score::nmeasures() -> size_t(小节数)
//   - mu::engraving::Score::doLayout()  -> 触发布局
//   - mu::engraving::Score::pages()     -> std::vector<Page*>(布局后的页面)
//   - mu::engraving::Score::print(muse::draw::Painter*, int pageNo)
//       -> 把指定页绘制到 painter(参考 dom/scorefile.cpp::Score::createThumbnail)
//   - mu::engraving::MscSaver(iocCtx).writeMscz(score, writer, onlySelection, createThumbnail)
//       -> 把 MasterScore 写入 MscWriter
//   - muse::draw::Painter(QPaintDevice*, name)
//       -> 用 QImage 等 QPaintDevice 构造 painter(参考 imagesexport/internal/pngwriter.cpp)
//
// 注意:本文件假设 muse 框架的 IoC 容器(muse::modularity::globalCtx())已由
//       上层(QApplication / MuseScoreApplication)初始化。
//       若未初始化,ScoreAccess::createMasterScoreWithBaseStyle(nullptr) 仍可工作
//       (传 nullptr 即使用 globalCtx,与 engraving/tests/utils/scorerw.cpp 一致),
//       但部分 Inject<> 服务(如 imageProvider)在 Android 上可能为 stub。

#include <jni.h>
#include <android/bitmap.h>
#include <android/log.h>

#include <QImage>
#include <QString>
#include <QByteArray>

#include "global/ret.h"
#include "global/types/string.h"
#include "io/file.h"
#include "io/buffer.h"
#include "modularity/ioc.h"

#include "draw/painter.h"

#include "engraving/engravingerrors.h"
#include "engraving/dom/masterscore.h"
#include "engraving/dom/score.h"
#include "engraving/dom/mscore.h"
#include "engraving/compat/scoreaccess.h"
#include "engraving/compat/mscxcompat.h"
#include "engraving/infrastructure/mscreader.h"
#include "engraving/infrastructure/mscwriter.h"
#include "engraving/infrastructure/localfileinfoprovider.h"
#include "engraving/rw/mscsaver.h"

#include "score_handle.h"

#define LOG_TAG "EngravingBridge"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

using namespace mu::engraving;
using namespace mu::engraving::jni;

namespace {
// 设备 profile 缓存(setDeviceProfile 写入,后续 layout/render 读取)
struct DeviceProfileCache {
    std::mutex mutex;
    jint densityDpi = 160;       // 默认 mdpi
    jfloat density = 1.0f;
    jfloat xdpi = 160.0f;
    jfloat ydpi = 160.0f;
    jint widthPx = 0;
    jint heightPx = 0;
    jboolean isTablet = JNI_FALSE;
};

DeviceProfileCache& deviceProfile()
{
    static DeviceProfileCache cache;
    return cache;
}

// 视口状态缓存(setViewport 写入,renderToBitmap 读取)
struct ViewportState {
    std::mutex mutex;
    jfloat scale = 1.0f;
    jfloat tx = 0.0f;
    jfloat ty = 0.0f;
};

ViewportState& viewport()
{
    static ViewportState state;
    return state;
}
} // namespace

extern "C" {

// ============================================================================
// JNI_OnLoad:库加载时由 Dalvik/ART 调用
// ============================================================================
JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* reserved)
{
    (void)reserved;
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK) {
        return JNI_ERR;
    }
    LOGI("libengraving_jni.so loaded");
    return JNI_VERSION_1_6;
}

// ============================================================================
// nativeInit:占位,后续可在此初始化 Qt offscreen platform 与 muse IoC
// ============================================================================
JNIEXPORT jboolean JNICALL
Java_org_musescore_android_EngravingBridge_nativeInit(JNIEnv* env, jobject thiz)
{
    (void)env;
    (void)thiz;
    // TODO: 后续 Phase 1 在此调用
    //   QCoreApplication::setAttribute(Qt::AA_EnableHighDpiScaling);
    //   QGuiApplication::setApplicationName("MuseScore");
    //   并通过 muse::modularity::ioc()->registerExport(...) 注册 Android 专用 stub。
    LOGI("nativeInit: placeholder (Qt offscreen + IoC init pending Phase 1)");
    return JNI_TRUE;
}

// ============================================================================
// openScore:加载 .mscz/.mscx 文件
//   uri: 文件绝对路径(或 content:// URI,Kotlin 层应先解析为本地缓存路径)
//   返回: 64 位句柄(失败返回 0)
// ============================================================================
JNIEXPORT jlong JNICALL
Java_org_musescore_android_EngravingBridge_openScore(JNIEnv* env, jobject thiz, jstring uri)
{
    (void)thiz;
    if (!uri) {
        LOGE("openScore: uri is null");
        return 0L;
    }

    const char* uriStr = env->GetStringUTFChars(uri, nullptr);
    if (!uriStr) {
        LOGE("openScore: GetStringUTFChars failed");
        return 0L;
    }
    QString path = QString::fromUtf8(uriStr);
    env->ReleaseStringUTFChars(uri, uriStr);

    LOGI("openScore: path=%s", qPrintable(path));

    // 创建 MasterScore(使用 base style,与 engraving/tests/utils/scorerw.cpp 一致)
    // 传 nullptr 表示使用 muse::modularity::globalCtx()
    MasterScore* score = compat::ScoreAccess::createMasterScoreWithBaseStyle(nullptr);
    if (!score) {
        LOGE("openScore: createMasterScoreWithBaseStyle failed");
        return 0L;
    }

    // 设置文件信息提供者(部分读写流程依赖此)
    score->setFileInfoProvider(std::make_shared<LocalFileInfoProvider>(muse::io::path_t(path.toUtf8().constData())));

    // 通过 compat::loadMsczOrMscx 读取文件
    //   - 自动识别 .mscz / .mscx 后缀
    //   - 内部构造 MscReader 并调用 MscLoader::loadMscz
    muse::Ret ret = compat::loadMsczOrMscx(score, muse::io::path_t(path.toUtf8().constData()), false);
    if (!ret) {
        LOGE("openScore: loadMsczOrMscx failed, code=%d, text=%s",
             ret.code(), ret.text().c_str());
        delete score;
        return 0L;
    }

    // 触发布局(渲染前必须先 layout,否则 pages() 为空)
    // 参考 scorerw.cpp:对 scoreList() 中每个 Score 调用 doLayout()
    for (Score* s : score->scoreList()) {
        s->doLayout();
    }

    // 注册并返回句柄
    jlong handle = ScoreHandleRegistry::instance().registerScore(score);
    if (handle == 0) {
        LOGE("openScore: registerScore failed");
        delete score;
        return 0L;
    }

    LOGI("openScore: success, handle=%lld, nmeasures=%zu, title=%s",
         static_cast<long long>(handle),
         score->nmeasures(),
         qPrintable(score->metaTag(u"workTitle").toQString()));
    return handle;
}

// ============================================================================
// closeScore:释放句柄对应的 MasterScore
// ============================================================================
JNIEXPORT void JNICALL
Java_org_musescore_android_EngravingBridge_closeScore(JNIEnv* env, jobject thiz, jlong handle)
{
    (void)env;
    (void)thiz;
    if (!ScoreHandleRegistry::instance().removeScore(handle)) {
        LOGW("closeScore: handle %lld not found or already closed", static_cast<long long>(handle));
        return;
    }
    LOGI("closeScore: handle %lld released", static_cast<long long>(handle));
}

// ============================================================================
// getScoreTitle:返回谱面标题(来自 metaTag "workTitle")
// ============================================================================
JNIEXPORT jstring JNICALL
Java_org_musescore_android_EngravingBridge_getScoreTitle(JNIEnv* env, jobject thiz, jlong handle)
{
    (void)thiz;
    MasterScore* score = ScoreHandleRegistry::instance().findScore(handle);
    if (!score) {
        LOGW("getScoreTitle: handle %lld not found", static_cast<long long>(handle));
        return env->NewStringUTF("");
    }

    // 优先使用 workTitle metaTag;缺失时回退到 score->name()(文件名)
    muse::String title = score->metaTag(u"workTitle");
    if (title.empty()) {
        title = score->name();
    }
    // muse::String -> UTF-8 char*(env->NewStringUTF 期望 const char* UTF-8)
    return env->NewStringUTF(title.toUtf8().constChar());
}

// ============================================================================
// getMeasureCount:返回小节数
// ============================================================================
JNIEXPORT jint JNICALL
Java_org_musescore_android_EngravingBridge_getMeasureCount(JNIEnv* env, jobject thiz, jlong handle)
{
    (void)env;
    (void)thiz;
    MasterScore* score = ScoreHandleRegistry::instance().findScore(handle);
    if (!score) {
        LOGW("getMeasureCount: handle %lld not found", static_cast<long long>(handle));
        return 0;
    }
    return static_cast<jint>(score->nmeasures());
}

// ============================================================================
// renderToBitmap:把谱面第 0 页渲染到 Android Bitmap
//   width / height: 目标位图像素尺寸
//   scale:          额外缩放因子(占位,保留接口兼容;实际缩放由 Compose 层的
//                   viewport 矩阵统一处理,避免双重缩放与边界裁剪)
//   返回: android.graphics.Bitmap(失败返回 nullptr)
//
// 设计说明:
//   - 早期实现曾在此处调用 painter.scale(scale, scale) 缩放 painter,但 QImage
//     仍是原始 width/height,导致缩放后超出原始矩形的内容被裁剪。
//   - 同时 Compose 层 ScoreCanvas.kt 通过 withTransform 再次应用 scale,
//     造成"双重缩放 + 边界裁剪"的复合 bug(在 1.5 倍及以上尤其明显)。
//   - 现统一为:JNI 仅按 1.0 缩放光栅化谱面到 width x height 的 QImage,
//     Compose 层根据 viewport.scale 应用 viewport 变换(包含缩放)。
//     这样既能正确表达视口变换,又避免谱面元素被 QImage 边界过早裁剪。
// ============================================================================
JNIEXPORT jobject JNICALL
Java_org_musescore_android_EngravingBridge_renderToBitmap(JNIEnv* env, jobject thiz,
                                                            jlong handle, jint width, jint height, jfloat scale)
{
    (void)thiz;
    (void)scale; // 缩放由 Compose 层统一处理(见函数头注释)
    MasterScore* score = ScoreHandleRegistry::instance().findScore(handle);
    if (!score) {
        LOGW("renderToBitmap: handle %lld not found", static_cast<long long>(handle));
        return nullptr;
    }
    if (width <= 0 || height <= 0) {
        LOGE("renderToBitmap: invalid width=%d height=%d", width, height);
        return nullptr;
    }
    if (score->pages().empty()) {
        LOGE("renderToBitmap: score has no pages (did you call doLayout?)");
        return nullptr;
    }

    // 1) 创建 QImage(参考 imagesexport/internal/pngwriter.cpp)
    QImage image(width, height, QImage::Format_ARGB32_Premultiplied);
    if (image.isNull()) {
        LOGE("renderToBitmap: QImage creation failed (%dx%d)", width, height);
        return nullptr;
    }
    image.fill(Qt::white);

    // 2) 用 muse::draw::Painter 包装 QImage(参考 Score::createThumbnail 与 PngWriter)
    muse::draw::Painter painter(&image, "engraving_jni");
    painter.setAntialiasing(true);

    // 3) 缩放由 Compose 层 viewport 矩阵统一处理(详见函数头注释)。
    //    此处不调用 painter.scale,保持 1:1 渲染到 QImage。

    // 4) 保存 MScore::pixelRatio 全局状态并临时置 1
    //    (参考 Score::createThumbnail 的做法,避免 pixelRatio 影响渲染比例)
    double prevPixelRatio = MScore::pixelRatio;
    MScore::pixelRatio = 1.0;

    // 5) 调用 Score::print 把第 0 页绘制到 painter
    //    Score::print 内部会遍历 page 的可见 EngravingItem 调用 renderer()->drawItem
    score->print(&painter, 0);

    MScore::pixelRatio = prevPixelRatio;
    painter.endDraw();

    // 6) QImage -> Android Bitmap
    //    通过 Bitmap.createBitmap(w, h, ARGB_8888) 创建,然后 lockPixels 拷贝像素
    jclass bitmapCls = env->FindClass("android/graphics/Bitmap");
    if (!bitmapCls) {
        LOGE("renderToBitmap: Bitmap class not found");
        return nullptr;
    }
    jmethodID createBitmap = env->GetStaticMethodID(bitmapCls, "createBitmap",
        "(IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;");
    if (!createBitmap) {
        LOGE("renderToBitmap: Bitmap.createBitmap method not found");
        return nullptr;
    }

    jclass configCls = env->FindClass("android/graphics/Bitmap$Config");
    if (!configCls) {
        LOGE("renderToBitmap: Bitmap$Config class not found");
        return nullptr;
    }
    jfieldID argb8888Field = env->GetStaticFieldID(configCls, "ARGB_8888",
        "Landroid/graphics/Bitmap$Config;");
    if (!argb8888Field) {
        LOGE("renderToBitmap: ARGB_8888 field not found");
        return nullptr;
    }
    jobject config = env->GetStaticObjectField(configCls, argb8888Field);
    if (!config) {
        LOGE("renderToBitmap: ARGB_8888 config object null");
        return nullptr;
    }

    jobject bitmap = env->CallStaticObjectMethod(bitmapCls, createBitmap, width, height, config);
    if (env->ExceptionCheck()) {
        env->ExceptionClear();
        LOGE("renderToBitmap: Bitmap.createBitmap threw");
        return nullptr;
    }
    if (!bitmap) {
        LOGE("renderToBitmap: created bitmap is null");
        return nullptr;
    }

    // 7) 把 QImage 像素拷贝到 Android Bitmap
    //    QImage Format_ARGB32_Premultiplied 与 Bitmap ARGB_8888 内存布局一致(均为 32bpp,premultiplied)
    //    注意:QImage 默认字节对齐为 32 位,行 stride 可能 != width*4,
    //    而 AndroidBitmap 的 stride 也可能 != width*4,因此按行拷贝
    AndroidBitmapInfo info;
    void* pixels = nullptr;
    int rc = AndroidBitmap_lockPixels(env, bitmap, &pixels);
    if (rc < 0) {
        LOGE("renderToBitmap: AndroidBitmap_lockPixels failed, rc=%d", rc);
        return bitmap; // 返回空 bitmap 也比 nullptr 强
    }

    if (AndroidBitmap_getInfo(env, bitmap, &info) >= 0) {
        const uchar* src = image.constBits();
        const int srcStride = image.bytesPerLine();
        const int dstStride = static_cast<int>(info.stride);
        const int rowBytes = std::min(srcStride, dstStride);
        const int copyBytes = std::min(rowBytes, width * 4);
        for (int y = 0; y < height && y < static_cast<int>(info.height); ++y) {
            std::memcpy(static_cast<uchar*>(pixels) + y * dstStride,
                        src + y * srcStride,
                        static_cast<size_t>(copyBytes));
        }
    } else {
        LOGW("renderToBitmap: AndroidBitmap_getInfo failed, pixels not copied");
    }

    AndroidBitmap_unlockPixels(env, bitmap);
    return bitmap;
}

// ============================================================================
// setViewport:更新视口状态(下次 renderToBitmap 时使用)
//   注意:当前 renderToBitmap 实现仅使用 scale 参数,未使用 tx/ty(占位)
// ============================================================================
JNIEXPORT void JNICALL
Java_org_musescore_android_EngravingBridge_setViewport(JNIEnv* env, jobject thiz,
                                                         jlong handle, jfloat scale, jfloat tx, jfloat ty)
{
    (void)env;
    (void)thiz;
    (void)handle; // 视口当前为全局缓存,未按 handle 区分

    auto& vp = viewport();
    std::lock_guard<std::mutex> lock(vp.mutex);
    vp.scale = scale;
    vp.tx = tx;
    vp.ty = ty;
}

// ============================================================================
// setDeviceProfile:存储设备 profile 供 engraving 内核 spatium 计算使用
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

    auto& dp = deviceProfile();
    std::lock_guard<std::mutex> lock(dp.mutex);
    dp.densityDpi = densityDpi;
    dp.density = density;
    dp.xdpi = xdpi;
    dp.ydpi = ydpi;
    dp.widthPx = widthPx;
    dp.heightPx = heightPx;
    dp.isTablet = isTablet;

    LOGI("setDeviceProfile: dpi=%d density=%.2f xdpi=%.2f ydpi=%.2f px=%dx%d tablet=%d",
         densityDpi, density, xdpi, ydpi, widthPx, heightPx, isTablet);

    // TODO: 后续在此调用 engraving 配置接口更新 spatium
    //   例如:IEngravingConfiguration::setDeviceDpi(...)
    //   当前 engraving 内核通过 Inject<IEngravingConfiguration> 拿到配置,
    //   Android 上需要先注册 Android 版 EngravingConfiguration 实现(Phase 1)。
}

// ============================================================================
// saveScore:把 MasterScore 写入 .mscz 文件
//   path: 目标 .mscz 文件绝对路径
//   返回: JNI_TRUE 成功 / JNI_FALSE 失败
// ============================================================================
JNIEXPORT jboolean JNICALL
Java_org_musescore_android_EngravingBridge_saveScore(JNIEnv* env, jobject thiz, jlong handle, jstring path)
{
    (void)thiz;
    MasterScore* score = ScoreHandleRegistry::instance().findScore(handle);
    if (!score) {
        LOGW("saveScore: handle %lld not found", static_cast<long long>(handle));
        return JNI_FALSE;
    }
    if (!path) {
        LOGE("saveScore: path is null");
        return JNI_FALSE;
    }

    const char* pathStr = env->GetStringUTFChars(path, nullptr);
    if (!pathStr) {
        LOGE("saveScore: GetStringUTFChars failed");
        return JNI_FALSE;
    }
    QString qpath = QString::fromUtf8(pathStr);
    env->ReleaseStringUTFChars(path, pathStr);

    LOGI("saveScore: handle=%lld path=%s", static_cast<long long>(handle), qPrintable(qpath));

    // 构造 MscWriter:用 muse::io::File 作为底层 device
    muse::io::File file(muse::io::path_t(qpath.toUtf8().constData()));
    if (!file.open(muse::io::IODevice::WriteOnly)) {
        LOGE("saveScore: cannot open file for write: %s", qPrintable(qpath));
        return JNI_FALSE;
    }

    MscWriter::Params params;
    params.device = &file;
    params.filePath = muse::io::path_t(qpath.toUtf8().constData());
    params.mode = MscIoMode::Zip;

    MscWriter writer(params);
    muse::Ret openRet = writer.open();
    if (!openRet) {
        LOGE("saveScore: MscWriter open failed, code=%d", openRet.code());
        file.close();
        return JNI_FALSE;
    }

    // 通过 MscSaver 写入(参考 converter/internal/compat/backendapi.cpp:656)
    //   MscSaver 需要 muse::modularity::ContextPtr,这里用 globalCtx()
    MscSaver saver(muse::modularity::globalCtx());
    bool ok = saver.writeMscz(score, writer, /*onlySelection*/ false, /*createThumbnail*/ false);

    writer.close();
    file.close();

    if (!ok || writer.hasError()) {
        LOGE("saveScore: writeMscz failed (ok=%d, writer.hasError=%d)",
             ok ? 1 : 0, writer.hasError() ? 1 : 0);
        return JNI_FALSE;
    }

    LOGI("saveScore: success");
    return JNI_TRUE;
}

} // extern "C"
