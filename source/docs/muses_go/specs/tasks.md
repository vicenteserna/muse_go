# Tasks

## Phase 0: 准备与脚手架

- [x] Task 1: 创建 Android Gradle 工程骨架
  - [x] SubTask 1.1: 在 `MuseScore/android/` 下创建 `settings.gradle.kts`、`build.gradle.kts`、`gradle.properties`、`gradle/wrapper/gradle-wrapper.properties`
  - [x] SubTask 1.2: 创建 `app/build.gradle.kts`(Kotlin + Compose + NDK 配置)
  - [x] SubTask 1.3: 创建 `packaging/android/AndroidManifest.xml`(参考 Krita,仅启用 largeScreens/xlargeScreens)
  - [x] SubTask 1.4: 创建 `packaging/android/proguard-rules.pro`
  - [x] SubTask 1.5: 注册 `.mscz/.mscx/.musicxml/.mxl/.mid/.kar` 文件类型的 Intent Filter
- [x] Task 2: 创建 CMake Android 工具链
  - [x] SubTask 2.1: 创建 `MuseScore/buildscripts/cmake/android.toolchain.cmake`(NDK r25+ 骨架)
  - [x] SubTask 2.2: 在 `MuseScore/CMakeLists.txt` 顶层添加 `if(ANDROID)` 分支
  - [x] SubTask 2.3: 修改 `SetupConfigure.cmake`,新增 `MUSESCORE_BUILD_CONFIGURATION=android` 选项
  - [x] SubTask 2.4: Android 平台下关闭所有 Tier C UI 模块(`MUE_BUILD_*_MODULE=OFF`)
  - [x] SubTask 2.5: 用 `if(NOT ANDROID)` 跳过 `macos_integration`/`windesktop`/`linuxaudio`/`print` 等桌面专用模块

## Phase 1: JNI 桥接层

- [x] Task 3: 创建 libengraving_jni C++ 模块
  - [x] SubTask 3.1: 新增 `src/engraving/jni/CMakeLists.txt`
  - [x] SubTask 3.2: 实现 `engraving_jni.cpp` 入口(包含 `JNI_OnLoad`、所有 `JNIEXPORT` 函数)
  - [x] SubTask 3.3: 实现 `openScore(uri: jstring) -> jlong`,封装 `MscReader` + `MasterScore::create()`
  - [x] SubTask 3.4: 实现 `closeScore(handle: jlong)`
  - [x] SubTask 3.5: 实现 `getScoreTitle(handle) -> jstring`、`getMeasureCount(handle) -> jint`
  - [x] SubTask 3.6: 实现 `renderToBitmap(handle, w, h, scale) -> jobject`(返回 Android Bitmap)
  - [x] SubTask 3.7: 实现 `setViewport(handle, scale, tx, ty)`、`setDeviceProfile(dpi, density, ...)`
  - [x] SubTask 3.8: 在顶层 CMakeLists 注册 `add_subdirectory(src/engraving/jni)` 仅在 `ANDROID` 时
- [x] Task 4: 实现 Kotlin EngravingBridge
  - [x] SubTask 4.1: 创建 `android/app/src/main/java/org/musescore/android/EngravingBridge.kt`
  - [x] SubTask 4.2: 加载 `libmusescore_jni.so`(`System.loadLibrary`)
  - [x] SubTask 4.3: 声明所有 `external` JNI 方法,与 C++ 一一对应
  - [x] SubTask 4.4: 提供 `lastError: StateFlow<String?>` 错误状态

## Phase 2: PPI 智能适配四维实现

- [x] Task 5: 维度四 - 运行时动态探测
  - [x] SubTask 5.1: 创建 `DeviceProfile.kt` data class(包含 densityDpi、density、xdpi、ydpi、scaledDensity、smallestWidthDp、isTablet、refreshRate)
  - [x] SubTask 5.2: 创建 `DeviceClassifier.kt` 单例,`detect(context)` 用 `WindowManager.currentWindowMetrics` + `DisplayMetrics` + `Configuration`
  - [x] SubTask 5.3: 实现 `onConfigurationChanged` 时重新探测并广播(`MutableStateFlow<DeviceProfile>`)
  - [x] SubTask 5.4: 创建 `MuseScoreApplication.kt`,在 `onCreate` 调用 `DeviceClassifier.detect` 并通过 `EngravingBridge.setDeviceProfile` 同步到 C++
- [x] Task 6: 维度一 - density-independent 布局
  - [x] SubTask 6.1: 创建 `ui/theme/Density.kt`,提供 `dpToPx`、`spToPx` 扩展函数
  - [x] SubTask 6.2: 创建 `ui/theme/Dimensions.kt`,集中定义工具栏按钮 48dp、间距 8dp、BottomSheet 高度等常量
  - [x] SubTask 6.3: 创建 Compose 主题 `MuseScoreTheme.kt`,应用 Material 3 + 自定义字号缩放策略
- [x] Task 7: 维度二 - 谱面矢量缩放
  - [x] SubTask 7.1: 创建 `ui/score/ScoreViewport.kt`,持有 `scale: Float`、`tx: Float`、`ty: Float`,clamp 到 [0.25, 8.0]
  - [x] SubTask 7.2: 创建 `ui/score/LodStrategy.kt`,按当前 scale 分档(Full/Standard/Minimal/Overview)
  - [x] SubTask 7.3: 创建 `ui/score/GlyphCache.kt`,按 size bucket(32/64/128/256)缓存谱面字体字形
  - [x] SubTask 7.4: 创建 `ui/score/ScoreCanvas.kt` Composable,通过 `Canvas` 调用 `EngravingBridge.renderToBitmap` 并应用 viewport 矩阵变换
- [x] Task 8: 维度三 - 资源多档位
  - [x] SubTask 8.1: 创建 `android/app/src/main/res/drawable-mdpi/` 等 5 档目录
  - [x] SubTask 8.2: 在 `drawable-anydpi/` 放置启动图标 VectorDrawable(自适应图标)
  - [x] SubTask 8.3: 在 `mipmap-anydpi-v26/` 放置 `ic_launcher.xml`(自适应图标 XML)
  - [x] SubTask 8.4: 在 `values/dimens.xml`、`values-sw600dp/dimens.xml`、`values-sw720dp/dimens.xml` 定义平板分档尺寸

## Phase 3: 触控手势库

- [x] Task 9: 实现 ScoreGestureDetector
  - [x] SubTask 9.1: 创建 `ui/score/gesture/ScoreGestureDetector.kt`,组合 `detectTransformGestures` + `combinedClickable`
  - [x] SubTask 9.2: 实现 Pinch 缩放回调 `onScale(factor, focalPoint)`,与 `ScoreViewport.scale` 联动
  - [x] SubTask 9.3: 实现 LongPress(500ms)触发 `HapticFeedback.LongPress` + 弹出 BottomSheet
  - [x] SubTask 9.4: 实现 LongPress 后进入拖拽模式(`isDragging` 状态)
  - [x] SubTask 9.5: 实现双击双击放大(zoom × 2.0)
  - [x] SubTask 9.6: 调用 `setSystemGestureExclusionRects` 排除边缘系统手势

## Phase 4: Activity 与服务

- [x] Task 10: 实现 MainActivity
  - [x] SubTask 10.1: 创建 `MainActivity.kt`,继承 `androidx.activity.ComponentActivity`
  - [x] SubTask 10.2: 在 `onCreate` 调用 `EngravingBridge.nativeInit(DeviceClassifier.current)`
  - [x] SubTask 10.3: 实现 `onNewIntent` 双路径(参考 Krita 模式)
  - [x] SubTask 10.4: 在 `onPause` 启动 `MsczSaverService`(双 try-catch)
  - [x] SubTask 10.5: 在 `onDestroy` 通知 Service `KILL_PROCESS`
  - [x] SubTask 10.6: 实现 `onGenericMotionEvent` 触控板事件手动转发(参考 Krita)
  - [x] SubTask 10.7: 启动时检查 `ApplicationExitInfo`,有崩溃时上报(占位 console log)
- [x] Task 11: 实现 MsczSaverService
  - [x] SubTask 11.1: 创建 `MsczSaverService.kt`,继承 `Service`,声明 `shortService` 类型
  - [x] SubTask 11.2: 处理 `START_SAVING` action,通过 `EngravingBridge.saveScore(handle, path)` 写盘
  - [x] SubTask 11.3: 处理 `KILL_PROCESS` action,调用 `stopSelf`
  - [x] SubTask 11.4: 在 `AndroidManifest.xml` 注册 Service

## Phase 5: UI 骨架

- [x] Task 12: 实现谱面浏览界面
  - [x] SubTask 12.1: 创建 `ui/home/HomeScreen.kt`(Compose),展示最近文件列表
  - [x] SubTask 12.2: 创建 `ui/score/ScoreViewerScreen.kt`,组合 `ScoreCanvas` + `ScoreGestureDetector` + `PlaybackBar`
  - [x] SubTask 12.3: 创建 `ui/components/MainToolBar.kt`(底部浮动工具栏,48dp 按钮)
  - [x] SubTask 12.4: 创建 `ui/components/InspectorBottomSheet.kt`(替代桌面侧栏)
  - [x] SubTask 12.5: 创建 `ui/components/PaletteBar.kt`(横向滑动调色板)
  - [x] SubTask 12.6: 创建 `ui/playback/PlaybackBar.kt`(播放控制条)

## Phase 6: CI 与文档

- [x] Task 13: 创建 GitHub Actions 工作流
  - [x] SubTask 13.1: 创建 `.github/workflows/android-build.yml`(三 ABI 并行 + AAB 聚合)
  - [x] SubTask 13.2: 各 job 使用 `ubuntu-latest` + Android NDK r25b setup action
  - [x] SubTask 13.3: 编译 `libmusescore_jni.so` + 调用 `./gradlew assemble<abi>Debug`
  - [x] SubTask 13.4: `android-build-appbundle` job 聚合三 ABI 为 `MuseScore.aab`
  - [x] SubTask 13.5: 上传 artifact(`.aab`、`.apk`)
- [x] Task 14: 文档
  - [x] SubTask 14.1: 创建 `android/README.md`,说明构建步骤(NDK/SDK 版本、命令)
  - [x] SubTask 14.2: 在 `PORTING_ANALYSIS.md` 顶部追加 "实施进展" 链接章节

## Phase 7: 首轮验证修复(2026-07-19)

> 首轮验证 91.7% (48/52) 通过,4 个失败检查点 + 2 个非阻塞风险,本 Phase 修复后预期 100% 通过。

- [x] Task 15: 修复 PPI 维度一 Dimensions.DEFAULT_PADDING 取值
  - [x] SubTask 15.1: 将 `MuseScore/android/app/src/main/java/org/musescore/android/ui/theme/Dimensions.kt` 第 35 行 `const val DEFAULT_PADDING = 16` 改为 `const val DEFAULT_PADDING = 8`,使其与 spec "维度一 Scenario" `DEFAULT_PADDING = 8.dp` 一致
  - [x] SubTask 15.2: 同步修订 KDoc 注释(若提到 16dp 需改为 8dp),并在文件头注释中标注 "经 Phase 7 修订"
- [x] Task 16: 修复 PPI 维度一 LocalDensity 一致性检查
  - [x] SubTask 16.1: 在 `MuseScore/android/app/src/main/java/org/musescore/android/MainActivity.kt` 的 `setContent { MuseScoreTheme { ... } }` 之前,新增一段一致性检查逻辑:从 `DeviceClassifier.current` 取 `density`,与 `LocalDensity.current.density`(在 Composable 上下文中取值) 比较,差异超过 0.01 时打印 warning log
  - [x] SubTask 16.2: 检查逻辑封装为私有 `@Composable fun verifyDensityConsistency()` 函数,在 `MuseScoreTheme` 内部首行调用,确保运行期 DeviceProfile 与 Compose 当前 Density 一致
- [x] Task 17: 应用 systemGestureExclusion 修饰符
  - [x] SubTask 17.1: 在 `MuseScore/android/app/src/main/java/org/musescore/android/ui/score/ScoreCanvas.kt` 的 `BoxWithConstraints(modifier = modifier)` 处,链入 `.systemGestureExclusion()`(由 `org.musescore.android.ui.score.gesture.systemGestureExclusion` 提供)
  - [x] SubTask 17.2: 在 `ScoreViewerScreen.kt` 中 `ScoreCanvas` 调用处,也链入 `.systemGestureExclusion()`(确保即使替换 Canvas 调用方也保留手势排除)
  - [x] SubTask 17.3: import 语句补全(`import org.musescore.android.ui.score.gesture.systemGestureExclusion`)
- [x] Task 18: 在 ScoreViewerScreen 中接入 PlaybackBar
  - [x] SubTask 18.1: 修改 `MuseScore/android/app/src/main/java/org/musescore/android/ui/score/ScoreViewerScreen.kt`,在 `Scaffold` 的 `bottomBar` 中组合 `PlaybackBar`(`org.musescore.android.ui.playback.PlaybackBar`)
  - [x] SubTask 18.2: 保留现有 `MainToolBar` 但迁移到 `Scaffold` 的 `floatingActionButton` 或 `TopAppBar` 的 `actions`(任选一处);或直接将 `MainToolBar` 与 `PlaybackBar` 一起作为 Column 放入 `bottomBar`(推荐做法:Column 容纳 MainToolBar 在上 + PlaybackBar 在下,与 Krita 工具栏布局一致)
  - [x] SubTask 18.3: import 语句补全(`import org.musescore.android.ui.playback.PlaybackBar`),`PlaybackBar` 的回调暂用空 lambda 占位
- [x] Task 19: 修复 AndroidManifest Application 注册与库命名
  - [x] SubTask 19.1: 在 `MuseScore/packaging/android/AndroidManifest.xml` 的 `<application>` 标签添加 `android:name="org.musescore.android.MuseScoreApplication"`,确保 `MuseScoreApplication.onCreate` 被调用(否则 DeviceClassifier 初始化与 ComponentCallbacks2 注册失效)
  - [x] SubTask 19.2: 修复库命名不一致 —— `src/engraving/jni/CMakeLists.txt` 中 `qt_add_library(engraving_jni SHARED ...)` 产出的实际为 `libengraving_jni.so`,但 Manifest `android.app.lib_name` 为 `musescore_jni`、`EngravingBridge.kt` 也调用 `System.loadLibrary("musescore_jni")`;统一为 `musescore_jni`(改 CMake target 名 + 产物名)
  - [x] SubTask 19.3: 修改 CMake `qt_add_library(engraving_jni SHARED ...)` 为 `qt_add_library(musescore_jni SHARED ...)`,并同步 `target_link_libraries(musescore_jni PRIVATE ...)` 与 `set_target_properties(musescore_jni PROPERTIES ...)`;保持 Manifest 与 EngravingBridge.kt 的 `musescore_jni` 命名不变
  - [x] SubTask 19.4: 同步更新 `.github/workflows/android-build.yml` 中所有 `libengraving_jni.so` / `engraving_jni` 引用为 `libmusescore_jni.so` / `musescore_jni`
  - [x] SubTask 19.5: 同步更新 `MuseScore/android/README.md` 中提到的库名

# Task Dependencies

- Task 2 (CMake toolchain) 应先于 Task 3 (libengraving_jni) 完成
- Task 4 (EngravingBridge Kotlin) 依赖 Task 3 (C++ JNI 接口)
- Task 5 (DeviceClassifier) 应先于 Task 7 (ScoreViewport) 完成,因为 viewport 需读取 DPI
- Task 9 (手势库) 依赖 Task 7 (ScoreViewport)
- Task 10 (MainActivity) 依赖 Task 4、Task 5、Task 11
- Task 12 (UI 骨架) 依赖 Task 7、Task 9
- Task 13 (CI) 应在 Task 1、Task 3 完成后才能验证
- **可并行**: Task 1、Task 2、Task 5、Task 8 之间无依赖
- **可并行**: Task 9 与 Task 12.3–12.6(组件部分)无依赖
- **Phase 7 可并行**: Task 15、Task 16、Task 17、Task 18 之间无依赖,Task 19 涉及 CMake/Manifest/Kotlin 三处统一,独立成任务
