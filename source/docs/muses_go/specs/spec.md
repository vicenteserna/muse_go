# MuseScore Android PoC 与工程骨架 Spec

## Why

MuseScore 是 C++/Qt 6 桌面应用,官方无 Android 版本。前序调研(`PORTING_ANALYSIS.md` §1–§11)已论证移植可行性,并对照 Krita 移植实例修正总工时至 9–14 个月。当前需要落地 Phase 0 PoC + Phase 1 工程骨架,在不依赖 Android NDK 真机编译的前提下,先把可独立完成的脚手架、JNI 边界、PPI 适配框架、触控手势库、CI 模板就位,后续真机编译只需"按图填空"。

## What Changes

- 新增 `android/` 顶层目录,作为 MuseScore Android 工程根(参考 Krita `packaging/android/apk/` 模式,但用 Kotlin)
- 新增 `buildscripts/cmake/android.toolchain.cmake` —— Android NDK 工具链文件骨架(参考 `krita-deps-management/tools/android-toolchain-krita.cmake`)
- 修改 `CMakeLists.txt`,新增 `ANDROID` 分支选择性构建 Tier A 模块(`engraving` 子模块)
- 新增 Kotlin/Compose UI 骨架:`MainActivity`、`EngravingBridge`、`DeviceClassifier`、`ScoreViewport`
- 新增 `libengraving_jni` C++ 模块:封装 `engraving/dom` 的 Score 加载与渲染 API
- 新增触控手势库:`ScoreGestureDetector`(Pinch/Pan/LongPress/Tap)
- 新增 PPI 适配四维实现:`DeviceProfile`、`DensityBucket`、`GlyphCache`、`LodStrategy`
- 新增 GitHub Actions Android 构建工作流(参考 Krita `build-tools/ci-scripts/android.yml`)
- 新增 `packaging/android/` 模板:AndroidManifest、build.gradle、proguard-rules
- **BREAKING**: 在 `SetupConfigure.cmake` 中新增 `MUSESCORE_BUILD_CONFIGURATION=android` 选项;Android 平台下强制关闭 Tier C UI 模块

## Impact

- Affected specs: 无(项目首次引入 Android 移植规范)
- Affected code:
  - `MuseScore/CMakeLists.txt`(新增 Android 分支)
  - `MuseScore/SetupConfigure.cmake`(新增 android 配置)
  - `MuseScore/buildscripts/cmake/`(新增 toolchain)
  - `MuseScore/src/engraving/dom/CMakeLists.txt`(确认无 Qt UI 依赖)
  - 新增 `MuseScore/android/` 全目录(Kotlin/Compose + Gradle)
  - 新增 `MuseScore/src/engraving/jni/` C++ JNI 桥接模块

## ADDED Requirements

### Requirement: Android 工程骨架

系统 SHALL 在 `MuseScore/android/` 下提供完整的 Gradle 工程结构,包含 `AndroidManifest.xml`、`build.gradle.kts`、`settings.gradle.kts`、`proguard-rules.pro`,可被 Android Studio 直接打开。

#### Scenario: Android Studio 可识别工程
- **WHEN** 开发者在 Android Studio 中选择 "Open" 并指向 `MuseScore/android/`
- **THEN** Gradle Sync 成功完成,不出现构建脚本错误

#### Scenario: Manifest 注册核心组件
- **WHEN** 解析 `AndroidManifest.xml`
- **THEN** 主 Activity 为 `org.musescore.android.MainActivity`,启动模式 `singleTask`,`resizeableActivity=true`
- **AND** `configChanges` 声明涵盖 `orientation|screenSize|screenLayout|smallestScreenSize|density|fontScale|uiMode`(PPI 与旋转不重启)
- **AND** `supports-screens` 仅启用 `largeScreens=true`、`xlargeScreens=true`(Phase 1 仅平板,借鉴 Krita 策略)
- **AND** 注册 `.mscz`、`.mscx`、`.musicxml`、`.mxl`、`.mid`、`.kar` 文件类型的 `VIEW/EDIT` Intent Filter

### Requirement: CMake Android 工具链

系统 SHALL 提供 `buildscripts/cmake/android.toolchain.cmake`,设置 `CMAKE_SYSTEM_NAME=Android`、目标 `API 28`、ABI 矩阵 `arm64-v8a / armeabi-v7a / x86_64`,并复用 NDK 自带的 Clang。

#### Scenario: 工具链配置正确
- **WHEN** CMake 以 `-DCMAKE_TOOLCHAIN_FILE=.../android.toolchain.cmake` 启动
- **THEN** `CMAKE_SYSTEM_NAME` 等于 `Android`
- **AND** `ANDROID_ABI` 可在命令行覆盖,默认 `arm64-v8a`
- **AND** `ANDROID_PLATFORM` 等于 `android-28`

### Requirement: 顶层 CMakeLists Android 分支

系统 SHALL 在 `MuseScore/CMakeLists.txt` 中检测 `ANDROID` 变量,仅构建 Tier A 模块(`engraving` 子目录),关闭所有 Tier C UI 模块。

#### Scenario: Android 配置下仅构建核心
- **WHEN** `MUSESCORE_BUILD_CONFIGURATION=android`
- **THEN** `MUE_BUILD_APPSHELL_MODULE`、`MUE_BUILD_NOTATION_MODULE`、`MUE_BUILD_PALETTE_MODULE`、`MUE_BUILD_PLAYBACK_MODULE` 等 Tier C 选项全部为 `OFF`
- **AND** `add_subdirectory(src/engraving)` 仍然执行
- **AND** `add_subdirectory(src/appshell)` 被跳过

### Requirement: libengraving_jni C++ 桥接模块

系统 SHALL 在 `src/engraving/jni/` 下提供 C++ JNI 桥接层,封装 `engraving/dom` 的 Score 加载、布局、渲染 API,供 Kotlin 调用。

#### Scenario: 加载 .mscz 文件
- **WHEN** Kotlin 调用 `EngravingBridge.openScore(uri)`
- **THEN** C++ 端通过 `MscReader` 解析 `.mscz` 文件
- **AND** 返回 64 位 `scoreHandle`(指向 `MasterScore*` 的指针)
- **AND** 文件解析失败时返回 `0L` 并写入 `lastError`

#### Scenario: 渲染谱面到位图
- **WHEN** Kotlin 调用 `renderToBitmap(handle, width, height, scale)`
- **THEN** C++ 端使用 `engraving/rendering` 的 `paint.cpp` 通过 `QPainter` 绘制到 `QImage`
- **AND** 将 `QImage` 转换为 Android `Bitmap` 通过 JNI 返回

#### Scenario: 释放资源
- **WHEN** Kotlin 调用 `closeScore(handle)`
- **THEN** C++ 端 `delete` 对应 `MasterScore*`
- **AND** 句柄从内部注册表中移除

### Requirement: EngravingBridge Kotlin API

系统 SHALL 提供 Kotlin 单例 `EngravingBridge`,封装所有 JNI 调用,提供类型安全的 API。

#### Scenario: API 完整
- **WHEN** 开发者引用 `EngravingBridge`
- **THEN** 可用方法包括:`nativeInit(profile)`、`openScore(uri)`、`closeScore(handle)`、`getScoreTitle(handle)`、`getMeasureCount(handle)`、`renderToBitmap(handle, w, h, scale)`、`setViewport(handle, scale, tx, ty)`、`setDeviceProfile(profile)`

### Requirement: PPI 智能适配 - 维度一(density-independent)

系统 SHALL 提供基于 dp/sp 的 Compose 布局基础,所有 UI 元素物理尺寸恒定。

#### Scenario: 48dp 控件物理尺寸恒定
- **WHEN** 在 mdpi(160 dpi)设备上渲染 48dp 控件
- **THEN** 物理像素为 48px,物理尺寸约 7.62mm
- **WHEN** 在 xxhdpi(480 dpi)设备上渲染 48dp 控件
- **THEN** 物理像素为 144px,物理尺寸仍约 7.62mm

### Requirement: PPI 智能适配 - 维度二(谱面矢量缩放)

系统 SHALL 提供 `ScoreViewport`,以矩阵变换实现谱面缩放,缩放范围 $s \in [0.25, 8.0]$,带 LOD 分档。

#### Scenario: 双指缩放
- **WHEN** 用户在谱面上双指 Pinch
- **THEN** `ScoreViewport.scale` 更新并 clamp 到 $[0.25, 8.0]$
- **AND** 触发重渲染
- **AND** 当前 scale < 0.5 时切换到 LOD "Minimal"

### Requirement: PPI 智能适配 - 维度三(资源多档位)

系统 SHALL 在 `android/app/src/main/res/` 下提供 `drawable-mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi` 五档目录,优先使用 VectorDrawable。

#### Scenario: 启动图标分档
- **WHEN** 系统按设备 density 加载启动图标
- **THEN** 从对应 `drawable-<dpi>` 加载,无对应档位时从 `drawable-xxhdpi` 兜底缩放

### Requirement: PPI 智能适配 - 维度四(运行时动态探测)

系统 SHALL 提供 `DeviceClassifier` 单例,在 Application 启动时一次性探测并贯穿全应用;响应 `onConfigurationChanged` 时重新探测。

#### Scenario: 探测设备 profile
- **WHEN** 应用启动
- **THEN** `DeviceClassifier.detect(context)` 返回 `DeviceProfile`,包含 `densityDpi`、`density`、`xdpi`、`ydpi`、`scaledDensity`、`smallestWidthDp`、`isTablet`、`refreshRate`
- **AND** 调用 `nativeSetDeviceProfile` 同步到 C++ 层

#### Scenario: 旋转屏幕
- **WHEN** 用户旋转设备触发 `onConfigurationChanged`
- **THEN** `DeviceClassifier` 重新探测并广播 `DeviceProfileChanged` 事件
- **AND** `ScoreViewport` 重布局

### Requirement: 触控手势库

系统 SHALL 提供 `ScoreGestureDetector`,封装谱面专属手势:Pinch 缩放、双指 Pan、单指 Tap、Long Press 上下文菜单、Long Press Drag 进入拖拽模式。

#### Scenario: 长按触发上下文菜单
- **WHEN** 用户在谱面元素上长按 ≥ 500ms
- **THEN** 触发 `HapticFeedback.LongPress`
- **AND** 弹出上下文菜单(BottomSheet)

#### Scenario: 双指 Pinch 与 Pan 互不冲突
- **WHEN** 用户双指捏合时
- **THEN** 仅触发 `onScale`,不触发 `onScroll`
- **WHEN** 双指间距不变平移时
- **THEN** 仅触发 `onScroll`,不触发 `onScale`

### Requirement: Android 自动保存服务

系统 SHALL 提供 `MsczSaverService`(Foreground Service,类型 `shortService),在 Activity `onPause` 时序列化当前 Score 到磁盘,参考 Krita `DocumentSaverService`。

#### Scenario: onPause 自动保存
- **WHEN** Activity 进入 `onPause`
- **THEN** 启动 `MsczSaverService` 并发送 `START_SAVING` action
- **AND** Service 通过 JNI 调用 `EngravingBridge.saveScore(handle, path)` 写入 `.mscz`
- **AND** Android 12+ 上需双 try-catch 处理 `ForegroundServiceStartNotAllowedException`

### Requirement: 文件 URI 双路径处理

系统 SHALL 支持通过 SAF URI 打开文件,提供冷启动 + 热启动双路径。

#### Scenario: 冷启动打开文件
- **WHEN** 应用未运行,用户在文件管理器点击 `.mscz` 文件
- **THEN** MainActivity 启动,Intent 中的 `data` URI 作为 `applicationArguments` 命令行参数传给 C++ `main()`

#### Scenario: 热启动打开文件
- **WHEN** 应用已在后台运行,用户点击 `.mscz` 文件
- **THEN** 走 `onNewIntent`,直接通过 `JNIWrappers.openFileFromIntent(uri)` 加载

### Requirement: GitHub Actions Android CI

系统 SHALL 提供 `.github/workflows/android-build.yml`,基于 Krita `android.yml` 模板,三 ABI 并行构建 + AAB 聚合。

#### Scenario: 三 ABI 并行
- **WHEN** 触发 Android build workflow
- **THEN** `arm64-v8a`、`armeabi-v7a`、`x86_64` 三个 job 并行执行
- **AND** 各 job 产出 `libmusescore-<abi>.so` 与对应 APK
- **AND** 最终 `android-build-appbundle` job 聚合为 `MuseScore.aab`

## MODIFIED Requirements

### Requirement: MuseScore 顶层 CMake 构建

修改 `MuseScore/CMakeLists.txt`,新增 Android 平台检测:

```cmake
if(ANDROID)
    set(MUSESCORE_BUILD_CONFIGURATION "android" CACHE STRING "")
    # 关闭 Tier C UI 模块
    set(MUE_BUILD_APPSHELL_MODULE OFF CACHE BOOL "" FORCE)
    set(MUE_BUILD_NOTATION_MODULE OFF CACHE BOOL "" FORCE)
    # ... 其他 Tier C 关闭
    # 启用 JNI 桥接
    set(MUE_BUILD_ENGRAVING_JNI ON CACHE BOOL "" FORCE)
endif()
```

## REMOVED Requirements

### Requirement: 桌面专用模块在 Android 下编译

**Reason**: `macos_integration`、`windesktop`、`linuxaudio`、`print`(QPrinter)等桌面专用模块在 Android 平台无意义且会编译失败。
**Migration**: 通过 `if(NOT ANDROID)` 条件跳过 `add_subdirectory`;打印功能后续用 Android `PrintManager` 重写。
