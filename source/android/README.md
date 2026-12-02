# MuseScore for Android

> **⚠️ 实验性 PoC 骨架，非出货路线**
>
> 本目录是项目早期尝试的「原生 Android UI（Kotlin + Compose）+ engraving JNI」方案骨架，
> **未完成**，且其 Gradle 构建脚本（`build.gradle.kts`）不完整，无法直接构建。保留它是为了
> 记录设计探索过程。
>
> muses_go 出货 APK 采用 Qt 全量移植路线，实际构建流程见
> [`docs/muses_go/ANDROID_BUILD.md`](../docs/muses_go/ANDROID_BUILD.md)；
> 出货使用的 Manifest / 资源 / Java 源位于 [`android_qt/`](../android_qt/)。
>
> 下文为 PoC 阶段的原始说明，其中的目录结构与构建步骤仅对该实验路线有效。

基于上游 MuseScore 4.x 桌面端移植到 Android 平台的工程骨架。本目录包含 Kotlin/Compose UI 与 Gradle 构建配置。

## 环境要求

| 工具 | 版本 |
|---|---|
| JDK | 17 LTS |
| Android Studio | Hedgehog (2023.1.1) 及以上 |
| Android SDK | API 34 (Android 14) |
| Android NDK | r25b+ |
| CMake | 3.22.1+ |
| Qt | 6.8 for Android |
| Gradle | 8.7 |

## 目录结构

```
MuseScore/
├── android/                    # Android Gradle 工程
│   ├── app/
│   │   ├── build.gradle.kts    # App 模块构建脚本
│   │   └── src/main/
│   │       ├── java/org/musescore/android/
│   │       │   ├── EngravingBridge.kt        # JNI 桥接
│   │       │   ├── MainActivity.kt           # 入口 Activity
│   │       │   ├── MuseScoreApplication.kt   # Application
│   │       │   ├── MsczSaverService.kt       # 自动保存 Service
│   │       │   ├── ppi/                      # PPI 适配
│   │       │   └── ui/                        # Compose UI
│   │       └── res/                          # 资源(5 档 drawable)
│   ├── build.gradle.kts        # 顶层构建脚本
│   ├── settings.gradle.kts
│   └── gradle.properties
├── packaging/android/
│   ├── AndroidManifest.xml     # Manifest(参考 Krita)
│   └── proguard-rules.pro      # 混淆规则
├── src/engraving/jni/          # libmusescore_jni C++ 桥接
└── buildscripts/cmake/
    └── android.toolchain.cmake # Android NDK 工具链
```

## 构建步骤

### 1. 安装依赖

```bash
# 安装 JDK 17
# 安装 Android Studio(包含 SDK)
# 通过 SDK Manager 安装:
#   - Android SDK Platform 34
#   - Android SDK Build-Tools 34.0.0
#   - NDK Side by side 25.2.x
#   - CMake 3.22.1

# 设置环境变量
export ANDROID_HOME=$HOME/Android/Sdk
export ANDROID_NDK_HOME=$ANDROID_HOME/ndk/25.2.9519653
```

### 2. 配置 Qt 6 for Android

```bash
# 安装 Qt 6.8 with Android 组件(Qt Online Installer)
# Android_arm64_v8a / Android_armeabi_v7a / Android_x86_64
```

### 3. 构建原生库

```bash
cd MuseScore
mkdir build-android-arm64 && cd build-android-arm64

cmake \
  -DCMAKE_TOOLCHAIN_FILE=$MUSESCORE_SRC/buildscripts/cmake/android.toolchain.cmake \
  -DANDROID_ABI=arm64-v8a \
  -DANDROID_PLATFORM=android-28 \
  -DQT_HOST_PATH=$QT_HOST \
  -DCMAKE_PREFIX_PATH=$QT_ANDROID_ARM64 \
  -DMUSESCORE_BUILD_CONFIGURATION=android \
  ..

cmake --build . --target musescore_jni -j
```

### 4. 构建 APK

```bash
cd android
./gradlew assembleDebug
# 输出:app/build/outputs/apk/debug/app-debug.apk
```

### 5. 构建 AAB(发布)

```bash
./gradlew bundleRelease
# 输出:app/build/outputs/bundle/release/app-release.aab
```

## 故障排查

### androiddeployqt 与源码树冲突

**症状**: `androiddeployqt` 跳过所有 Qt QML 模块,生成的 APK 缺少 Qt 库。

**原因**: `_install` 文件夹与 QML deps 不能在源码根目录共处。

**解决**: 把构建目录放到源码树外,如 `/tmp/wd`:
```bash
cmake -B /tmp/wd/build -S .
```

参考:Krita CI 配置 `KDECI_WORKDIR_PATH: /tmp/wd`。

### Android 12+ Foreground Service 启动失败

**症状**: `ForegroundServiceStartNotAllowedException`

**解决**: 已在 `startMsczSaverServiceCompat()` 中用双 try-catch 处理,会回退到 `startService`。

### NDK Clang 版本不匹配

**症状**: 编译错误 `unknown option '-std=c++20'`

**解决**: 升级 NDK 到 r25b 或以上。MuseScore 上游要求 C++20。

### Qt 6 for Android 找不到

**症状**: CMake 报 `Qt6 not found`

**解决**: 设置 `CMAKE_PREFIX_PATH` 指向 Qt 6 Android 安装路径(如 `~/Qt/6.8.0/android_arm64_v8a`)。

### Engraving 模块有 Qt UI 依赖

**症状**: 链接 `musescore_jni` 时报未定义符号(如 QAccessible)

**解决**: 检查 `engraving/dom/CMakeLists.txt` 中是否有意外 Qt UI 依赖。如有,临时关闭相关源文件。

## CI

GitHub Actions 工作流位于 `.github/workflows/android-build.yml`,实现:
- 三 ABI 并行构建(arm64-v8a / armeabi-v7a / x86_64)
- 最终聚合为 AAB

## 相关文档

- [移植可行性分析](../PORTING_ANALYSIS.md)
- [规范文档](../.trae/specs/musescore-android-poc-skeleton/spec.md)
