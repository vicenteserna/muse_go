# MuseScore Android PoC 骨架 - 验证检查表

## Phase 0: 准备与脚手架

- [x] Android Gradle 工程可在 Android Studio 中通过 Gradle Sync
  - [x] `MuseScore/android/settings.gradle.kts` 存在且语法正确
  - [x] `MuseScore/android/build.gradle.kts` 定义 `android` plugin 与 Kotlin/Compose 依赖
  - [x] `MuseScore/android/gradle/wrapper/gradle-wrapper.properties` 指向 Gradle 8.7+
  - [x] `MuseScore/android/gradle.properties` 包含 `android.useAndroidX=true`、`kotlin.code.style=official`
  - [x] `app/build.gradle.kts` 配置 `ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }`
- [x] `packaging/android/AndroidManifest.xml` 关键属性正确
  - [x] 主 Activity 为 `org.musescore.android.MainActivity`
  - [x] `android:launchMode="singleTask"`
  - [x] `android:resizeableActivity="true"`
  - [x] `android:configChanges` 包含 `orientation|screenSize|screenLayout|smallestScreenSize|density|fontScale|uiMode`
  - [x] `supports-screens` 仅 `largeScreens=true, xlargeScreens=true`,其余 `false`
  - [x] 注册 `.mscz/.mscx/.musicxml/.mxl/.mid/.kar` 文件 Intent Filter
- [x] `proguard-rules.pro` 保留 JNI 类:`-keep class org.musescore.android.** { *; }`
- [x] CMake Android 工具链正确
  - [x] `buildscripts/cmake/android.toolchain.cmake` 存在
  - [x] 设置 `CMAKE_SYSTEM_NAME=Android`、`CMAKE_SYSTEM_VERSION=28`
  - [x] 默认 `ANDROID_ABI=arm64-v8a`、`ANDROID_PLATFORM=android-28`
  - [x] 引用 `$ENV{ANDROID_NDK_HOME}` 作为 NDK 路径
- [x] 顶层 `CMakeLists.txt` 添加 Android 分支
  - [x] `if(ANDROID)` 块存在
  - [x] `MUSESCORE_BUILD_CONFIGURATION="android"` 设置
  - [x] 13 个 Tier C UI 模块 `MUE_BUILD_*_MODULE=OFF`
  - [x] `add_subdirectory(src/engraving)` 在 Android 下仍执行
  - [x] `add_subdirectory(src/engraving/jni)` 在 Android 下启用
  - [x] `macos_integration`/`windesktop`/`linuxaudio`/`print` 模块被 `if(NOT ANDROID)` 跳过

## Phase 1: JNI 桥接层

- [x] `src/engraving/jni/CMakeLists.txt` 存在
  - [x] 创建 `libmusescore_jni.so` 目标
  - [x] 链接 `engraving_dom`、`engraving_rw`、`engraving_rendering`
  - [x] 链接 Qt 6 Core/Gui(`Qt6::Core Qt6::Gui`)
  - [x] 设置 `ANDROID_STL=c++_shared`
- [x] C++ JNI 实现完整
  - [x] `JNI_OnLoad` 返回 `JNI_VERSION_1_6`
  - [x] `openScore(jstring uri) -> jlong` 实现并通过 `MscReader` 解析
  - [x] `closeScore(jlong handle)` 实现 `delete static_cast<MasterScore*>(handle)`
  - [x] `getScoreTitle(jlong) -> jstring` 实现
  - [x] `getMeasureCount(jlong) -> jint` 实现
  - [x] `renderToBitmap(jlong, jint w, jint h, jfloat scale) -> jobject` 通过 QPainter → QImage → Android Bitmap
  - [x] `setViewport(jlong, jfloat, jfloat, jfloat)` 实现
  - [x] `setDeviceProfile(jint, jfloat, jfloat, jfloat, jint, jint, jboolean)` 实现
- [x] Kotlin `EngravingBridge.kt` 完整
  - [x] `System.loadLibrary("musescore_jni")` 在 `init` 块
  - [x] 所有 `external` 方法签名与 C++ 一致
  - [x] 提供 `lastError: StateFlow<String?>`
  - [x] 提供 `fun openScore(uri: Uri): ScoreHandle`(返回包装类)

## Phase 2: PPI 智能适配

- [x] 维度四 - 运行时动态探测
  - [x] `DeviceProfile.kt` data class 字段完整(8 个核心字段)
  - [x] `DeviceClassifier.detect(context)` 用 `WindowManager.currentWindowMetrics`(Android 11+)
  - [x] 兼容 Android 9/10(回退到 `Display.getMetrics`)
  - [x] `DeviceClassifier.profile: StateFlow<DeviceProfile>` 可订阅
  - [x] `MuseScoreApplication.onCreate` 调用 `DeviceClassifier.detect` 并通过 `EngravingBridge.setDeviceProfile` 同步
- [x] 维度一 - density-independent 布局
  - [x] `ui/theme/Dimensions.kt` 定义 `TOOLBAR_BUTTON_SIZE = 48.dp`、`MIN_TAP_TARGET = 48.dp`、`DEFAULT_PADDING = 8.dp`
  - [x] `MuseScoreTheme.kt` 应用 Material 3 + 自定义 `Typography`(sp 单位)
  - [x] `MainActivity` 中 `LocalDensity.current.density` 与 `DeviceProfile.density` 一致
- [x] 维度二 - 谱面矢量缩放
  - [x] `ScoreViewport.kt` 的 `scale` 属性 setter 自动 clamp 到 [0.25, 8.0]
  - [x] `LodStrategy.kt` 返回 4 档(Full/Standard/Minimal/Overview)
  - [x] `GlyphCache.kt` 按 `sizeBuckets = [32, 64, 128, 256]` 索引
  - [x] `ScoreCanvas.kt` 用 `Canvas` + `drawImage` + 矩阵变换渲染
  - [x] 当 `scale < 0.5` 时调用 `LodStrategy.current = Minimal`
- [x] 维度三 - 资源多档位
  - [x] `res/drawable-mdpi/`、`drawable-hdpi/`、`drawable-xhdpi/`、`drawable-xxhdpi/`、`drawable-xxxhdpi/` 5 个目录存在
  - [x] `res/drawable-anydpi/` 包含启动图标 VectorDrawable
  - [x] `res/mipmap-anydpi-v26/ic_launcher.xml` 自适应图标定义
  - [x] `res/values/dimens.xml`、`values-sw600dp/dimens.xml`、`values-sw720dp/dimens.xml` 三档尺寸文件存在

## Phase 3: 触控手势库

- [x] `ScoreGestureDetector.kt` 实现
  - [x] 用 `Modifier.pointerInput { detectTransformGestures { _, pan, zoom, _ -> ... } }`
  - [x] Pinch 缩放调用 `viewport.scale *= zoom` 并 clamp
  - [x] LongPress 检测用 `combinedClickable(onLongClick = { ... })`,阈值 500ms
  - [x] LongPress 时触发 `LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.LongPress)`
  - [x] 双击检测通过 `onDoubleTap`,放大 2.0×
  - [x] LongPress 后 `isDragging = true` 进入拖拽模式
- [x] `setSystemGestureExclusionRects` 调用
  - [x] 在 `ScoreCanvas` 顶部和底部边缘设置排除区(高度约 24dp)
  - [x] 兼容 Android 10+(`Build.VERSION.SDK_INT >= Q`)

## Phase 4: Activity 与服务

- [x] `MainActivity.kt` 实现
  - [x] 继承 `androidx.activity.ComponentActivity`
  - [x] `onCreate` 调用 `EngravingBridge.nativeInit(DeviceClassifier.current)`
  - [x] `onNewIntent` 实现双路径
  - [x] `onPause` 启动 `MsczSaverService`(双 try-catch 处理 `ForegroundServiceStartNotAllowedException`)
  - [x] `onDestroy` 调用 Service `KILL_PROCESS`
  - [x] `onGenericMotionEvent` 手动转发触控板事件到 Compose `Modifier.pointerInput`
  - [x] `getLastApplicationExitInfo` 实现(Android 11+),有崩溃时打印 log
- [x] `MsczSaverService.kt` 实现
  - [x] 继承 `androidx.lifecycle.LifecycleService` 或 `Service`
  - [x] 在 `AndroidManifest.xml` 中声明 `android:foregroundServiceType="shortService"`
  - [x] 处理 `START_SAVING` action:JNI 调用 `EngravingBridge.saveScore(handle, path)`
  - [x] 处理 `KILL_PROCESS` action:`stopSelf()`
  - [x] 处理 Android 12+ 启动限制(双 try-catch)

## Phase 5: UI 骨架

- [x] `HomeScreen.kt` 显示最近文件列表(占位数据)
- [x] `ScoreViewerScreen.kt` 组合 `ScoreCanvas` + `ScoreGestureDetector` + `PlaybackBar`
- [x] `MainToolBar.kt` 底部浮动工具栏,所有按钮 `Modifier.size(48.dp)`
- [x] `InspectorBottomSheet.kt` 使用 `ModalBottomSheet`(Material 3)
- [x] `PaletteBar.kt` 使用 `LazyRow` 横向滑动
- [x] `PlaybackBar.kt` 包含 Play/Pause/Stop/进度滑块

## Phase 6: CI 与文档

- [x] `.github/workflows/android-build.yml` 存在
  - [x] `android-build-arm64-v8a` job
  - [x] `android-build-armeabi-v7a` job
  - [x] `android-build-x86_64` job
  - [x] 三 job 都 setup JDK 17、Android SDK、Android NDK r25b
  - [x] 三 job 都 `cmake -B build -DCMAKE_TOOLCHAIN_FILE=.../android.toolchain.cmake -DANDROID_ABI=<abi>`
  - [x] 三 job 都 `./gradlew assemble<abi>Debug`
  - [x] `android-build-appbundle` job `needs:` 三 ABI job
  - [x] `android-build-appbundle` 调用 `./gradlew bundleRelease`
  - [x] 上传 artifact `.aab` 与 `.apk` 文件
- [x] `android/README.md` 包含:
  - [x] 环境要求(JDK 17、Android Studio Hedgehog+、NDK r25b+、Qt 6.8 for Android)
  - [x] 构建命令序列
  - [x] 故障排查常见问题(androiddeployqt WORKDIR 冲突等)
- [x] `PORTING_ANALYSIS.md` 顶部新增 "实施进展" 链接章节
