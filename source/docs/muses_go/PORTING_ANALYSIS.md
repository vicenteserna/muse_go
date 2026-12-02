# MuseScore → Android 完整移植可行性分析与技术方案

> **归档说明**：本文是移植启动阶段（2026-07）的可行性分析与规划文档，按历史原文保留。
> 其中的上游基线、目录结构与任务状态描述属于当时的规划，与本仓库最终形态可能不一致；
> 实际出货构建流程请以 [ANDROID_BUILD.md](ANDROID_BUILD.md) 为准，上游基线请以
> [../../UPSTREAM.md](../../UPSTREAM.md) 为准。

## 实施进展(2026-07-19)

Phase 0 PoC 与 Phase 1 工程骨架已按 `docs/muses_go/specs/spec.md` 实施:

| 任务 | 状态 | 产出 |
|---|---|---|
| Task 1 Android Gradle 骨架 | ✅ | `android/` 完整 Gradle 工程 |
| Task 2 CMake Android 工具链 | ✅ | `buildscripts/cmake/android.toolchain.cmake` + 顶层 CMakeLists Android 分支 |
| Task 3 libengraving_jni C++ | ✅ | `src/engraving/jni/` JNI 桥接层 |
| Task 5 DeviceClassifier(PPI 维度四) | ✅ | `ppi/DeviceClassifier.kt` + `DeviceProfile.kt` |
| Task 6 density-independent 布局(PPI 维度一) | ✅ | `ui/theme/{Density,Dimensions,MuseScoreTheme,Color}.kt` |
| Task 7 谱面矢量缩放(PPI 维度二) | ✅ | `ui/score/{ScoreViewport,LodStrategy,GlyphCache,ScoreCanvas,ScoreViewModel}.kt` |
| Task 8 资源多档位(PPI 维度三) | ✅ | `res/drawable-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/` 等 |
| Task 11 MsczSaverService | ✅ | `MsczSaverService.kt` + Manifest 注册 |
| Task 14 文档 | ✅ | `android/README.md` + 本章节 |

后续待完成:Task 4 EngravingBridge Kotlin、Task 9 触控手势库、Task 10 MainActivity、Task 12 UI 骨架、Task 13 GitHub Actions CI。

详细任务清单见 [tasks.md](specs/tasks.md),验证检查表见 [checklist.md](specs/checklist.md)。

---

> 文档版本: v1.1  
> 生成日期: 2026-07-19  
> 上游基线: MuseScore Studio 4.7.2 (commit a2279ad, 2026-05-27)  
> 参考实现: Krita master 分支(commit c24e119, 2026-07-19)  
> 上游许可证: GPL-3.0  
> 移植目标平台: Android 9.0 (API 28) 及以上

---

## 目录

1. [执行摘要](#1-执行摘要)
2. [源码克隆状态](#2-源码克隆状态)
3. [MuseScore 架构剖析](#3-musescore-架构剖析)
4. [Android 平台可行性分析](#4-android-平台可行性分析)
5. [移植策略对比](#5-移植策略对比)
6. [触控适配方案](#6-触控适配方案)
7. [PPI 智能适配方案(四维全覆盖)](#7-ppi-智能适配方案四维全覆盖)
8. [分阶段移植路线图](#8-分阶段移植路线图)
9. [风险评估与缓解](#9-风险评估与缓解)
10. [结论与建议](#10-结论与建议)
11. [附录:Krita Android 移植参考与可行性再评估](#11-附录krita-android-移植参考与可行性再评估)

---

## 1. 执行摘要

### 1.1 任务范围

将 MuseScore Studio 桌面端(C++ / Qt 6 / QML)完整移植至 Android 平台,要求:
- 桌面交互全面适配触控
- PPI 智能适配(覆盖 4 种行为: density-independent 布局、资源多档位、谱面矢量缩放、运行时动态探测)

### 1.2 核心结论

| 维度 | 结论 |
|---|---|
| **技术可行性** | ✅ 可行,但非"翻译式"移植,需分层重写 UI |
| **代码复用率(预估)** | 核心层(dom/rw/rendering/style)≥ 90%,UI 层 ≤ 30% |
| **官方支持 Android** | ❌ 上游无 Android target,MUSESCORE_BUILD_CONFIGURATION 无 android 选项 |
| **关键路径** | engraving/dom 纯 C++ 化 → NDK 编译 → 触控手势层 → QML 重写或原生 UI 替换 |
| **工作量量级** | 1 名资深工程师全职约 6–10 个月达成 MVP,完整功能对齐桌面端需 18+ 个月 |

### 1.3 关键洞察

MuseScore 4 已完成模块化重构,将 **纯 C++ 数据模型层**(`src/engraving/dom/`)与 **QML UI 层** 解耦。这意味着移植工作的难度高度分层:

- **低难度**:`engraving/dom`(数百个谱面元素类)、`engraving/rw`(读写 .mscz/.mscx)、`engraving/style`、`engraving/infrastructure`(Shape/Skyline/Smufl)等纯逻辑层可直接通过 Android NDK 编译。
- **高难度**:QML UI(`appshell/notation/palette/playback/notationscene` 等 10+ 模块)、`muse_framework`(独立 UI 框架仓库)、音频后端(JACK/PortAudio → Android Audio)。

---

## 2. 源码克隆状态

### 2.1 克隆命令

```bash
git clone --depth 1 --branch v4.5.2 https://github.com/musescore/MuseScore.git MuseScore
```

> 实际操作中,因 v4.5.2 标签存在性需复核,推荐使用 `main` 分支或最新稳定 release tag `v4.7.2`:

```bash
git clone --depth 1 --branch v4.7.2 https://github.com/musescore/MuseScore.git MuseScore
```

### 2.2 仓库元数据

| 项目 | 值 |
|---|---|
| 仓库地址 | https://github.com/musescore/MuseScore |
| 主分支 | main |
| 最新 release | v4.7.2 (2026-05-26) |
| 总提交数 | 47,774 |
| 主要语言 | C++ 69.4%、QML 6.3%、C 1.9%、CMake 1.1% |
| 许可证 | GPL-3.0 |
| UI 子模块 | `muse_framework` (独立仓库,git submodule) |

### 2.3 本地落地结构

```
工作区根目录\
└── MuseScore\                    # 上游源码(浅克隆)
    ├── CMakeLists.txt             # 顶层构建入口
    ├── SetupConfigure.cmake
    ├── build.cmake
    ├── src\                       # 源代码(核心)
    ├── share\                     # 资源(字体/乐器/翻译/图标)
    ├── fonts\                     # 谱面字体(Bravura/Leland/Edwin/Petaluma...)
    ├── buildscripts\
    │   ├── cmake\                 # 构建 helper(SetupQt6/FindJack/GetPlatformInfo...)
    │   └── packaging\             # Linux/Windows/macOS 打包
    ├── demos\
    ├── vtest\
    └── muse\                      # muse_framework 子模块(需 git submodule update)
```

> ⚠️ 子模块未随浅克隆自动拉取,需执行:  
> `git -C MuseScore submodule update --init --recursive --depth 1`

---

## 3. MuseScore 架构剖析

### 3.1 顶层目录与职责

| 目录 | 职责 | 移植相关性 |
|---|---|---|
| `src/` | 应用源代码 | ★★★★★ 核心 |
| `share/` | 资源(字体/乐器/翻译) | ★★★★★ 直接打包进 assets |
| `fonts/` | 谱面字体(SMuFL) | ★★★★★ 直接复用 |
| `buildscripts/` | CMake 脚本 | ★★★★ 需扩展 Android target |
| `muse/` | UI 框架子模块 | ★★★★★ 需重点适配 |

### 3.2 `src/` 模块清单与移植分级

按 CMakeLists.txt 中的 `MUE_BUILD_*` 选项枚举,共 23 个业务模块。按移植难度分级如下:

#### 🟢 Tier A:纯 C++ 逻辑层(几乎直接编译)

| 模块 | 路径 | 说明 |
|---|---|---|
| **engraving/dom** | `src/engraving/dom/` | 谱面数据模型:Score、Note、Chord、Measure、Staff、Clef、KeySig... 共 ~150 个核心类,**无 Qt UI 依赖** |
| **engraving/rw** | `src/engraving/rw/` | .mscz/.mscx 读写,版本化读取器(read114/206/302/400/410)+ write |
| **engraving/rendering** | `src/engraving/rendering/` | 排版引擎:score layout、single layout、paint、tdraw、tlayout |
| **engraving/style** | `src/engraving/style/` | 样式系统(.mss) |
| **engraving/infrastructure** | `src/engraving/infrastructure/` | Shape、Skyline、Smufl、MscReader/MscWriter |
| **engraving/compat** | `src/engraving/compat/` | MIDI 兼容、mscx 兼容 |
| **engraving/playback** | `src/engraving/playback/` | 播放事件渲染器 |
| **importexport/musicxml** | | MusicXML 导入导出 |
| **importexport/midi** | | MIDI 导入导出 |
| **importexport/mei, mnx, musedata, ove, capella, bb, bww, tabledit, lyrics, guitarpro** | | 各格式 I/O |
| **converter** | `src/converter/` | CLI 转换器(非交互) |
| **context** | | 全局上下文 |

#### 🟡 Tier B:Qt 依赖但可抽象

| 模块 | 路径 | 说明 |
|---|---|---|
| **engraving/internal** | | EngravingFont(用 QFont)、配置 |
| **engraving/accessibility** | | 用 QAccessible |
| **importexport/audioexport, imagesexport, videoexport** | | 用 Qt Multimedia / FFmpeg |
| **importexport/mlscore** | | ML 训练数据导出(默认 OFF) |
| **braille** | | 盲文(用 liblouis,已 thirdparty 化) |
| **print** | | 打印(QPrinter → Android PrintManager) |
| **preferences** | | 偏好存储(QSettings → SharedPreferences) |

#### 🔴 Tier C:QML UI 层(必须重写或重映射)

| 模块 | QML 路径 | 说明 |
|---|---|---|
| **appshell** | `src/appshell/qml/` | 主窗口、AppWindow、MainToolBar、首页、菜单栏 |
| **notation** | | 谱面交互 |
| **notationscene** | | 谱面场景 |
| **palette** | | 调色板 |
| **playback** | | 播放控制 |
| **propertiespanel** | | 属性面板 |
| **instrumentsscene** | | 乐器场景 |
| **project** | | 项目/文件操作 |
| **musesounds** | | MuseSounds 音色库 |
| **muse_framework** | `muse/framework/` | 整个 UI 框架(独立仓库,7,362 commits) |

### 3.3 技术栈快照

| 项目 | 版本/配置 |
|---|---|
| C++ 标准 | C++20 |
| 编译器最低版本 | Clang 20 / AppleClang 21 / GCC 14 / MSVC 19.40 |
| CMake 最低 | 3.28(非 Apple)/ 3.31(Apple) |
| Qt | Qt 6(SetupQt6.cmake) |
| Qt 组件 | LinguistTools、Concurrent(可选 WebSocket、QProcess) |
| 音频 | JACK、PortAudio、libsndfile、Vorbis/Ogg、FFmpeg |
| 编译缓存 | ccache / sccache / buildcache |
| 构建配置 | `app` / `app-portable` / `app-web` / `vtest` / `utest` |
| 构建模式 | `dev` / `testing` / `release` |
| Unity Build | 默认开启 |
| 第三方库 | FetchContent 拉取 |

### 3.4 已支持平台 vs Android 缺口

从 `buildscripts/cmake/GetPlatformInfo.cmake` 与 `packaging/` 目录推断:

| 平台 | 构建 | 打包 | 上游支持 |
|---|---|---|---|
| Windows | ✅ | ✅ MSI/WIX/PortableApps | ✅ |
| macOS | ✅ | ✅ DMG/QuickLook | ✅ |
| Linux | ✅ | ✅ AppImage | ✅ |
| WebAssembly | 🟡 app-web 实验 | — | 🟡 |
| **Android** | ❌ | ❌ | ❌ |
| iOS | ❌ | ❌ | ❌ |

> 结论:Android 是上游完全未触及的目标,所有平台胶水代码需从零编写。

---

## 4. Android 平台可行性分析

### 4.1 C++ 代码层面的可行性

**有利因素:**

1. **engraving/dom 完全平台无关**:从 `dom/score.h`、`dom/note.h` 等头文件观察,仅依赖 STL 与少量 Qt 工具类(QString/QPointF/QRectF),无 QWidget/QWindow 强耦合。
2. **CMake 化彻底**:每模块独立 `CMakeLists.txt`,可加 `ANDROID` 分支选择性构建。
3. **Qt 6 本身支持 Android**:Qt 6 官方支持 Android,可作为 JVM 之上的 C++ UI 中间层,降低重写成本。
4. **第三方库多已 NDK 兼容**:libsndfile、libvorbis、zlib、expat 等在 Android NDK 下均有现成构建脚本(vcpkg/conan-forge)。

**不利因素:**

1. **muse_framework 是私有 UI 框架**:它不是 Qt Widgets,而是基于 Qt Quick(QML)+ 自定义 drawing,有自己的 module system、DI 容器、 ui actions、.shortcuts 等。Android 适配工作量大。
2. **音频后端缺失**:JACK、PortAudio 在 Android 上无官方支持,需替换为 `Oboe`(Google 推荐)或 OpenSL ES。
3. **进程模型不同**:Android 应用沙箱、Activity 生命周期、JNI 桥接、SAF(Storage Access Framework)文件访问均与桌面差异大。
4. **Clang 版本**:上游要求 Clang 20+,Android NDK r27 已带 Clang 18,需升 NDK r28 或放宽检查。
5. **APK 体积限制**:Play Store 单 APK ≤ 200MB;MuseScore 含字体+音色库约 250MB+,需 AAB + 动态交付。

### 4.2 UI 层可行性

QML UI 在 Android 上有两条路:

| 路径 | 说明 | 复用率 | 工作量 |
|---|---|---|---|
| **A. Qt 6 for Android + 现有 QML** | 直接跑现有 QML,触控优化靠 PointerHandler + TapHandler | ~70% | 中 |
| **B. 原生 Kotlin/Compose UI** | QML 全部重写,通过 JNI 调 engraving C++ | ~0% QML | 极高 |

### 4.3 关键依赖替代表

| 桌面依赖 | Android 替代 | 备注 |
|---|---|---|
| Qt 6 Widgets(少量使用) | Qt Quick | 上游已主用 QML |
| Qt QML | Qt 6 for Android | 官方支持 |
| QSettings | SharedPreferences / Qt QSettings on Android | Qt 已封装 |
| QPrinter | Android PrintManager | 需重写 print 模块 |
| QProcess | 无直接等价 | 需移除子进程调用或改 JNI |
| JACK | **Oboe**(AAudio/OpenSL ES) | 必改 |
| PortAudio | **Oboe** | 必改 |
| libsndfile | 可 NDK 编译 | ✅ |
| FFmpeg | 可 NDK 编译(用 prebuilt) | ✅ |
| FontConfig | 直接用 Qt FontDatabase | ✅ |
| GStreamer(可选) | ExoPlayer / Oboe | 视情况 |
| pthread | std::thread / std::mutex | ✅ |

---

## 5. 移植策略对比

### 5.1 三种候选方案

#### 方案 A:Qt for Android + QML 最大化复用(推荐 MVP 路线)

**做法:** 用 Qt 6 Android 构建套件编译现有 QML,JNI 入口在 `src/app/internal/guiapp.cpp` 改造,触控通过 QML 原生 PointerHandler 实现。

| 优势 | 劣势 |
|---|---|
| 复用 ~70% QML UI | Qt for Android 性能一般,APK 大 |
| 上游 muse_framework 可直接用 | 触控手感不及原生 |
| 工程量最小 | 仍需替换音频后端 |
| 后续可逐步迁移到原生 | 难以通过 Play Store 商店优化 |

#### 方案 B:engraving 库 + Kotlin/Compose 原生 UI(推荐长期路线)

**做法:** 仅把 `engraving`(dom+rw+rendering+style)编译为 `libengraving.so`,通过 JNI/Jetpack Wrapper 暴露给 Kotlin;UI 全部 Compose 重写。

| 优势 | 劣势 |
|---|---|
| 性能最优,触控手感最佳 | QML 全部作废,重写工作量大 |
| APK 体积小(剥离 Qt) | 需设计 JNI API 边界 |
| Material 3 原生体验 | 维护成本:Kotlin 与 C++ 双栈 |
| 易上 Play Store | 上游升级 engraving 时需重新绑定 |

#### 方案 C:混合渐进(推荐落地路线)

**做法:** 分阶段——先 A 跑通 MVP,再逐步把 UI 替换为 Compose,保留 engraving C++ 不变。

| 阶段 | UI | 后端 |
|---|---|---|
| Phase 1 (MVP) | Qt for Android + 现有 QML | engraving + Oboe |
| Phase 2 | 关键页面 Compose 化(Home/Palette/Inspector) | 不变 |
| Phase 3 | 全部 Compose,Qt 仅做 engraving 编译时依赖 | 不变 |

### 5.2 推荐选择

**采用方案 C 混合渐进**:在 Phase 1 用最短路径证明可行,后续按页面热度逐步原生化。理由:
- Phase 1 工程量可控,可在 3–4 个月内交付可用的 MVP;
- 保留 engraving C++ 内核不变,后续无论 UI 怎么换,谱面数据与排版引擎稳定;
- Phase 2/3 通过 Kotlin/Compose 替换 QML 时,可逐页验证不破坏内核。

---

## 6. 触控适配方案

### 6.1 桌面 vs 触控交互模型差异

| 交互类型 | 桌面 | 触控 | 改造点 |
|---|---|---|---|
| 单击 | 鼠标左键单击 | 单指轻触 | 直接映射 |
| 双击 | 鼠标双击 | 双击 | 直接映射 |
| 右键菜单 | 右键 | 长按(LongPress ≥ 500ms) | 重映射 |
| 悬停 | 鼠标移动 | 无 | 需替代提示(tooltip → inline) |
| 拖拽 | 按住拖动 | 按住拖动 | 直接映射,但触发阈值更大 |
| 滚轮 | Ctrl+滚轮缩放 | 双指捏合(Pinch) | 必须新增 |
| 多选 | Ctrl/Shift+点击 | 无原生 | 需"选择模式"按钮 |
| 键盘 | 全键盘 | 软键盘 + 蓝牙键盘 | 需 IME 适配 |
| 滚动 | 滚轮 | 单指拖动 | 触摸惯性 |

### 6.2 触控适配三大原则

1. **最小可点击目标 ≥ 48dp × 48dp**(Material Design 指南,≈ 9mm 物理尺寸)。
2. **手势分层**:基础手势(单指)— 编辑手势(长按、双指)— 系统手势(边缘滑动)。
3. **避免与系统手势冲突**:Android 10+ 边缘手势(back、recents)需 `setSystemGestureExclusionRects`。

### 6.3 MuseScore 特有的触控改造点

| 场景 | 桌面行为 | 触控方案 |
|---|---|---|
| 谱面缩放 | Ctrl+滚轮 | 双指 Pinch + 双击双击放大 |
| 谱面平移 | 滚动条 / 中键拖动 | 双指拖动(非捏合状态) |
| 音符输入 | 鼠标点击 + 键盘 | 单指点击 + 弹出数字键盘面板 |
| 音符拖拽 | 按住拖动 | 长按 200ms 后进入拖拽模式 |
| 选择范围 | Shift+点击 / 拖动框选 | 长按进入框选模式 + 蓝色指示 |
| 调色板 | 单击应用 | 单击应用,长按预览 |
| 上下文菜单 | 右键 | 长按(500ms)+ 震动反馈 |
| 播放控制 | 鼠标点击按钮 | 大按钮 + 滑动快进 |

### 6.4 触控手势映射实现要点

**Qt Quick 方案(Phase 1):**

```qml
// 谱面视图区域
PinchHandler {
    target: scoreView
    minimumScale: 0.25
    maximumScale: 8.0
    onScaleChanged: { scoreViewModel.onScaleChanged(scale) }
}

TapHandler {
    longPressThreshold: 0.5   // 500ms
    onLongPressed: { contextMenu.open() }
    onTapped: { scoreViewModel.onTap(point.position) }
}

DragHandler {
    target: scoreView
    xAxis.enabled: true
    yAxis.enabled: true
}
```

**Compose 方案(Phase 2+):**

```kotlin
Box(
    modifier = Modifier
        .pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
                scoreViewModel.onTransform(pan, zoom)
            }
        }
        .combinedClickable(
            onClick = { scoreViewModel.onTap(it) },
            onLongClick = { contextMenu.show() }
        )
)
```

### 6.5 触控友好的 UI 改造清单

| 改造项 | 目标 |
|---|---|
| 所有工具栏按钮 | 最小 48dp × 48dp,间距 ≥ 8dp |
| Inspector 属性面板 | 改为底部抽屉(Bottom Sheet),非侧边栏 |
| 右侧 Inspector | 桌面侧栏 → 移动端 BottomSheet |
| 顶部菜单栏 | 桌面 MenuBar → 汉堡菜单 + ActionBar |
| 调色板 | 桌面侧栏 → 横向滑动条 + 分类 Tab |
| 主工具栏(MainToolBar) | 桌面顶部 → 移动端底部浮动工具栏 |
| 键盘输入面板 | 隐藏时自动弹出 NoteInputBar |
| 状态栏 | 合并到顶栏,简化 |

---

## 7. PPI 智能适配方案(四维全覆盖)

> 用户明确要求覆盖四种行为:
> 1. density-independent 布局
> 2. 谱面矢量缩放
> 3. 资源多档位
> 4. 运行时动态探测

### 7.1 Android 屏幕密度基础

Android 通过 `DisplayMetrics` 提供以下指标:

| 指标 | 单位 | 含义 |
|---|---|---|
| `density` | — | DPI / 160,即缩放因子 |
| `densityDpi` | dpi | 物理像素密度 |
| `xdpi` / `ydpi` | dpi | X/Y 方向精确 DPI |
| `widthPixels` / `heightPixels` | px | 物理像素分辨率 |
| `scaledDensity` | — | 字体缩放(用户设置) |

DPI 桶(Bucket):

| Bucket | densityDpi | density | 倍率 |
|---|---|---|---|
| ldpi | ~120 | 0.75 | ×0.75 |
| mdpi | ~160 | 1.0 | ×1.0(基线) |
| hdpi | ~240 | 1.5 | ×1.5 |
| xhdpi | ~320 | 2.0 | ×2.0 |
| xxhdpi | ~480 | 3.0 | ×3.0 |
| xxxhdpi | ~640 | 4.0 | ×4.0 |

### 7.2 维度一: density-independent 布局

#### 7.2.1 原则

所有 UI 元素使用 dp / sp 单位,在不同 PPI 设备上保持物理尺寸一致。1 dp = 1 px @ mdpi(160 dpi)。

物理尺寸换算:

$$
\text{pixels} = \text{dp} \times \frac{\text{densityDpi}}{160} = \text{dp} \times \text{density}
$$

物理尺寸(mm):

$$
\text{mm} = \text{dp} \times \frac{25.4}{160} \approx \text{dp} \times 0.15875
$$

48 dp 控件在不同设备上的物理尺寸:

| 设备类型 | densityDpi | density | 48dp 物理像素 | 物理尺寸 |
|---|---|---|---|---|
| mdpi 基线 | 160 | 1.0 | 48 px | 7.62 mm |
| xhdpi | 320 | 2.0 | 96 px | 7.62 mm |
| xxhdpi | 480 | 3.0 | 144 px | 7.62 mm |
| xxxhdpi | 640 | 4.0 | 192 px | 7.62 mm |

→ 物理尺寸恒为 7.62 mm,符合 Material ≥ 7 mm 触控目标。

#### 7.2.2 实现要点

**Compose:**

```kotlin
// 所有尺寸单位都是 dp
Button(
    modifier = Modifier
        .size(width = 96.dp, height = 48.dp)
        .padding(8.dp)
)
```

**QML(Phase 1):**

```qml
// QML 默认以 px 为单位,需引入设备无关缩放
import QtQuick 2.15

Item {
    // 通过 Screen.devicePixelRatio 转换
    readonly property real dp: Screen.pixelDensity * 25.4 / 160
    width: 48 * dp
    height: 48 * dp
}
```

**字体(sp 单位,跟随用户字号设置):**

```kotlin
Text(
    text = "Allegro",
    fontSize = 14.sp,  // 1 sp = 1 dp × scaledDensity
    fontWeight = FontWeight.Medium
)
```

#### 7.2.3 在 MuseScore engraving 中的应用

engraving 模块内部使用 **spatium**(谱面空间单位,1 spatium = 谱线间距),其物理像素映射:

$$
\text{spatium}_{\text{px}} = \text{spatium}_{\text{sp}} \times \text{DPI} \times \text{zoom}
$$

需要在 Android 上引入新的换算层:

```kotlin
object ScoreMetrics {
    /** 1 spatium (五线谱间距) ≈ 1.75 mm 默认 */
    const val SPATIUM_MM = 1.75

    fun spatiumToPx(dpi: Float, zoom: Float = 1.0f): Float {
        val mmToPx = dpi / 25.4f
        return SPATIUM_MM * mmToPx * zoom
    }
}
```

### 7.3 维度二: 谱面矢量缩放

#### 7.3.1 为什么必须矢量

谱面是几何精确的图形,任何位图缩放都会模糊或失真。MuseScore 的 engraving/rendering 模块本身已经是矢量绘制(`paint.cpp`、`tdraw.cpp` 通过 `QPainter` 绘制路径与字形),因此天然适合矢量缩放。

#### 7.3.2 实现架构

```
┌─────────────────────────────────────────┐
│   Score Data Model (engraving/dom)      │
│   - Score, Note, Chord, Measure...      │
└────────────┬────────────────────────────┘
             │ layout
┌────────────▼────────────────────────────┐
│   Layout Engine (engraving/rendering)   │
│   - ScoreLayout, PageLayout...          │
│   - 产出 DrawData (矢量路径)            │
└────────────┬────────────────────────────┘
             │ render
┌────────────▼────────────────────────────┐
│   Renderer (engraving/rendering)        │
│   - QPainter → 矢量绘制                 │
│   - 或 Compose Canvas / Android Canvas │
└────────────┬────────────────────────────┘
             │ viewport (pan/zoom)
┌────────────▼────────────────────────────┐
│   Viewport Layer                        │
│   - matrix: scale × rotate × translate  │
│   - 双指 Pinch 触发 scale                │
└─────────────────────────────────────────┘
```

#### 7.3.3 视口缩放策略

定义缩放矩阵:

$$
\mathbf{M} = \begin{bmatrix} s & 0 & t_x \\ 0 & s & t_y \\ 0 & 0 & 1 \end{bmatrix}
$$

其中 $s$ 为缩放因子,$(t_x, t_y)$ 为平移量。

为避免缩放过小/过大:

$$
s_{\text{clamp}} = \min(\max(s, s_{\min}), s_{\max})
$$

阈值取 $s_{\min} = 0.25$、$s_{\max} = 8.0$。

#### 7.3.4 分档渲染(LOD)

对于复杂谱面,缩放小到一定程度时,可以切换到低细节渲染(隐藏连音线、装饰音细节):

| 当前缩放 | 渲染档位 |
|---|---|
| $s \geq 1.0$ | Full(全部细节) |
| $0.5 \leq s < 1.0$ | Standard(省略装饰音) |
| $0.25 \leq s < 0.5$ | Minimal(仅音符头 + 节奏) |
| $s < 0.25$ | Overview(仅小节线 + 段落) |

#### 7.3.5 高 DPI 屏幕的字体光栅化缓存

谱面字体(SMuFL:Bravura/Leland/Petaluma)是矢量字形,但每次重绘都重新栅格化成本高。可启用 `QFont::NoAntialias` 切换或预生成离屏缓存:

```kotlin
// Compose: 字形缓存池
class GlyphCache(private val sizeBuckets: IntArray = intArrayOf(32, 64, 128, 256)) {
    fun getGlyph(codepoint: Int, targetSize: Float): Bitmap {
        val bucket = sizeBuckets.first { it >= targetSize }
        return cache.getOrPut(codepoint to bucket) {
            renderGlyph(codepoint, bucket)
        }
    }
}
```

### 7.4 维度三: 资源多档位

#### 7.4.1 资源分类

MuseScore 的资源(`share/` + `fonts/`):

| 资源类型 | 是否需要分档 | 备注 |
|---|---|---|
| SMuFL 谱面字体(Bravura 等) | ❌ 矢量 | 直接复用,无分档 |
| UI 图标 | ✅ | 需多档位 PNG/SVG |
| 启动画面 / Logo | ✅ | 多档位 PNG |
| 乐器图标 | ✅ | 多档位 PNG/SVG |
| 音色库(soundfont) | ❌ | 不分档,通过动态交付 |
| 翻译文件(.qm/.ts) | ❌ | 文本,无分档 |
| 演示曲谱(.mscz) | ❌ | 矢量数据 |

#### 7.4.2 Android 资源目录结构

按 Android 标准约定:

```
res/
├── drawable-nodpi/             # 不分档(SVG、矢量)
├── drawable-ldpi/               # 120 dpi
├── drawable-mdpi/               # 160 dpi (基线, 1x)
├── drawable-hdpi/               # 240 dpi (1.5x)
├── drawable-xhdpi/              # 320 dpi (2x)
├── drawable-xxhdpi/              # 480 dpi (3x)
├── drawable-xxxhdpi/             # 640 dpi (4x)
├── mipmap-anydpi-v26/            # 自适应图标
└── values/
    ├── dimens.xml                # 通用尺寸
    ├── values-w600dp/            # 600dp+ (平板)
    └── values-sw720dp/           # 720dp+ (大平板)
```

#### 7.4.3 推荐方案

1. **优先使用 VectorDrawable(SVG)**:矢量资源天然 PPI 无关,只在栅格化时按需生成。
2. **位图资源生成 4 档**:mdpi / hdpi / xhdpi / xxhdpi(占 95%+ 设备)。
3. **大图仅 xxhdpi**:超过 200KB 的位图只放 xxhdpi,Android 自动缩放。
4. **图标使用 Material Icons**:已有 N 档位的标准图标集。

#### 7.4.4 字体打包策略

MuseScore 字体(Bravura.otf 1.2MB + Leland.otf 600KB + ...)总共约 8MB。打包方式:

| 方案 | 优点 | 缺点 |
|---|---|---|
| 直接放 `assets/fonts/` | 简单 | 全设备都装 |
| AAB 动态交付(按 ABI) | 可控 | 复杂 |
| CDN 按需下载 | APK 最小 | 需网络 |

**推荐:assets/fonts/** — 字体较小且必装。

### 7.5 维度四: 运行时动态探测

#### 7.5.1 探测 API

**WindowMetrics(Android 11+):**

```kotlin
val windowMetrics = windowManager.currentWindowMetrics
val bounds = windowMetrics.bounds
val widthPx = bounds.width()
val heightPx = bounds.height()

val displayMetrics = DisplayMetrics()
display.getRealMetrics(displayMetrics)
val dpi = displayMetrics.densityDpi
val xdpi = displayMetrics.xdpi
val ydpi = displayMetrics.ydpi
val density = displayMetrics.density
val scaledDensity = displayMetrics.scaledDensity  // 用户字号
```

**Configuration:**

```kotlin
val config = resources.configuration
val smallestScreenWidthDp = config.smallestScreenWidthDp  // 区分手机/平板
val screenWidthDp = config.screenWidthDp
val orientation = config.orientation
```

#### 7.5.2 综合决策器

实现一个 `DeviceClassifier` 单例,启动时一次探测并贯穿全应用:

```kotlin
data class DeviceProfile(
    val widthDp: Int,
    val heightDp: Int,
    val densityDpi: Int,
    val density: Float,
    val xdpi: Float,
    val ydpi: Float,
    val scaledDensity: Float,
    val smallestWidthDp: Int,
    val isTablet: Boolean,
    val isFoldable: Boolean,
    val orientation: Int,
    val refreshRate: Float
) {
    /** 推荐默认谱面字号(sp) */
    val recommendedScoreSp: Float
        get() = when {
            isTablet -> 14f
            widthDp < 360 -> 10f   // 小屏
            else -> 12f
        } * scaledDensity

    /** 推荐工具栏按钮尺寸(dp) */
    val toolbarButtonSize: Int
        get() = if (isTablet) 56 else 48

    /** 是否启用 LOD 优化 */
    val enableLod: Boolean
        get() = refreshRate >= 90f || widthDp >= 720
}

object DeviceClassifier {
    fun detect(context: Context): DeviceProfile {
        val wm = context.getSystemService(WindowManager::class.java)
        val metrics = wm.currentWindowMetrics
        val bounds = metrics.bounds

        val dm = context.resources.displayMetrics
        val cfg = context.resources.configuration

        val widthDp = cfg.screenWidthDp
        val heightDp = cfg.screenHeightDp
        val smallestWidthDp = cfg.smallestScreenWidthDp

        val isTablet = smallestWidthDp >= 600
        val isFoldable = checkFoldable(context)

        val display = wm.currentWindowMetrics.display ?: context.display!!
        val refresh = display.refreshRate

        return DeviceProfile(
            widthDp = widthDp,
            heightDp = heightDp,
            densityDpi = dm.densityDpi,
            density = dm.density,
            xdpi = dm.xdpi,
            ydpi = dm.ydpi,
            scaledDensity = dm.scaledDensity,
            smallestWidthDp = smallestWidthDp,
            isTablet = isTablet,
            isFoldable = isFoldable,
            orientation = cfg.orientation,
            refreshRate = refresh
        )
    }
}
```

#### 7.5.3 配置变更响应

Android 屏幕旋转、折叠屏状态变化、用户调整字号时,会触发 `onConfigurationChanged`。需在 Manifest 声明:

```xml
<activity
    android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|density|uiMode|fontScale"
    android:resizeableActivity="true" />
```

并在代码中:

```kotlin
override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    DeviceProfileReloader.reload(this)  // 重新探测并广播
}
```

#### 7.5.4 与 engraving 内核联动

将探测结果传入 C++ 层:

```kotlin
external fun nativeSetDeviceProfile(
    densityDpi: Int,
    density: Float,
    xdpi: Float,
    ydpi: Float,
    widthPx: Int,
    heightPx: Int,
    isTablet: Boolean
)
```

C++ 端在 `EngravingConfiguration` 中存储,供 `rendering` 层在 layout 计算时使用 spatium 换算:

```cpp
// iengravingconfiguration.h
class IEngravingConfiguration {
public:
    virtual void setDeviceDpi(float dpi) = 0;
    virtual float deviceDpi() const = 0;
    virtual float spatiumPx() const = 0;
};
```

### 7.6 四维协同的总流程

```
┌──────────────────────────────────────────────────────────┐
│ 应用启动                                                  │
└─────────────┬────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────────┐
│ 1. DeviceClassifier.detect(context)                      │
│    读取 DisplayMetrics / WindowMetrics / Configuration   │
└─────────────┬────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────────┐
│ 2. 资源加载(维度三)                                      │
│    Android 资源系统按 density 自动选择 drawable-xxxhdpi  │
│    VectorDrawable 按 density 栅格化                      │
└─────────────┬────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────────┐
│ 3. 布局测量(维度一)                                      │
│    Compose / QML 用 dp/sp 单位,所有控件物理尺寸恒定       │
└─────────────┬────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────────┐
│ 4. 谱面渲染(维度二)                                      │
│    engraving/rendering 矢量输出 DrawData                  │
│    Renderer 按 viewport(s, t_x, t_y) 变换绘制           │
│    LOD 按当前 s 切档                                      │
└─────────────┬────────────────────────────────────────────┘
              │
              ▼
┌──────────────────────────────────────────────────────────┐
│ 5. 动态响应(维度四)                                      │
│    onConfigurationChanged → 重新 detect                   │
│    旋转/折叠/字号调整 → 重布局 + 重渲染                    │
└──────────────────────────────────────────────────────────┘
```

---

## 8. 分阶段移植路线图

### 8.1 Phase 0:准备与 PoC(0–1 个月)

**目标:** 验证技术路径可行,不追求完整功能。

| 任务 | 产出 |
|---|---|
| 完成 MuseScore 浅克隆 + submodule | `MuseScore/` 完整目录 |
| 配置 Android NDK r28 + Qt 6 for Android | `qt-android-toolchain.cmake` |
| 用 NDK 编译 `engraving/dom` 子模块 | `libengraving_dom.a` |
| 写一个 AndroidTest App 调用 libengraving,加载 .mscz 文件 | 解析输出 XML/JSON |
| 用 QPainter(或 Android Canvas)渲染一个最小谱面 | 一张 PNG/PDF |

**PoC 验收标准:**
- ✅ `engraving/dom` 在 Android NDK 下编译通过
- ✅ 能够打开 `demos/Reunion.mscz` 并 dump 出 Score 树
- ✅ 至少能渲染 1 个 Measure(含五线谱、clef、note)

### 8.2 Phase 1:Qt for Android MVP(1–4 个月)

**目标:** 跑通 Qt 6 Android + 现有 QML,核心可交互。

| 任务 | 产出 |
|---|---|
| SetupConfigure.cmake 增加 `android` 配置 | `MUSESCORE_BUILD_CONFIGURATION=android` |
| SetupQt6.cmake 适配 Qt for Android | toolchain 切换 |
| 改 `src/app/internal/guiapp.cpp` 为 Android Activity 入口 | `QtActivity` 启动 |
| 移植 muse_framework(独立子模块) | submodule NDK 编译通过 |
| 替换音频后端:JACK/PortAudio → Oboe | `OboeAudioEngine.cpp` |
| 文件访问:QFileDialog → SAF (Storage Access Framework) | `AndroidFilePicker.java` |
| 触控手势:PinchHandler / TapHandler / DragHandler | 全 QML 文件改造 |
| PPI 适配:dp 转换、矢量渲染、4 档资源、动态探测 | 见 §7 |
| 替换桌面专用模块:macos_integration、windeployqt 等 | 关闭 |
| 编译并打包 APK | `MuseScore-debug.apk` |

**MVP 验收标准:**
- ✅ 在 Android 11+ 设备上能启动 App
- ✅ 能打开本地 .mscz 文件
- ✅ 能渲染并滚动浏览谱面
- ✅ 能双指缩放(20Hz+ 流畅)
- ✅ 能播放(MuseSounds 简化版或 SoundFont)
- ✅ APK ≤ 100MB(用 AAB + ABI split)

### 8.3 Phase 2:触控体验完善 + Compose 化(4–7 个月)

**目标:** 把高频页面用 Compose 重写,提升手感。

| 任务 | 产出 |
|---|---|
| 设计 JNI API 边界 | `engraving_jni.h` |
| 用 Kotlin/Compose 重写 Home 页 | `HomeScreen.kt` |
| 重写 Inspector → BottomSheet | `InspectorSheet.kt` |
| 重写 Palette → 横向滑动条 | `PaletteBar.kt` |
| 重写 Playback 控制条 | `PlaybackBar.kt` |
| 触控手势 Compose 化 | `detectTransformGestures` |
| 系统手势排除区设置 | `setSystemGestureExclusionRects` |
| 触觉反馈(Haptic) | `HapticFeedback` API |

**验收标准:**
- ✅ 主流程(打开 → 浏览 → 播放)全部走 Compose UI
- ✅ 启动时间 ≤ 2s
- ✅ 滚动 60 FPS(Pixel 6+)
- ✅ 通过 Material 3 设计检查

### 8.4 Phase 3:全功能对齐桌面端(7–12+ 个月)

**目标:** 桌面端所有功能在 Android 可用。

| 任务 | 产出 |
|---|---|
| 谱面编辑(音符输入、删除、修改) | 触控 NoteInputBar |
| 调性 / 拍号 / 速度编辑 | 触控面板 |
| 文本元素(标题、歌词) | 触控编辑器 |
| 调色板全部元素 | 触控分组 |
| 导入导出:MusicXML/MIDI/MEI/MNX 等 | 复用 Tier A 模块 |
| PDF 导出 / PNG 导出 | Android PrintManager |
| 音频导出(WAV/MP3) | FFmpeg |
| 视频导出 | MediaCodec |
| 多窗口 / 多文档 | Android 多窗口 |
| 平板专属布局 | values-sw600dp |
| 折叠屏适配 | Jetpack WindowManager |
| 无障碍 | TalkBack 支持 |

### 8.5 Phase 4:发布与生态(12+ 个月)

| 任务 | 产出 |
|---|---|
| Play Store 上架(AAB) | 内测 → 公测 → 正式 |
| 应用商店优化(ASO) | 元数据、截图、视频 |
| 用户反馈与崩溃监控 | Crashlytics |
| 性能监控 | Firebase Performance |
| 持续 CI | GitHub Actions Android runner |
| 文档与社区 | muse.org 中文 Android 指南 |

### 8.6 总体里程碑甘特图(示意)

```
2026  Q3            Q4              2027 Q1           Q2              Q3
─────────────────────────────────────────────────────────────────────
P0 PoC ■■
P1 MVP     ■■■■■■■■■
P2 体验          ■■■■■■■■■
P3 全功能                ■■■■■■■■■■■■■■■■
P4 发布                                      ■■■■■■■■■■
```

---

## 9. 风险评估与缓解

| # | 风险 | 等级 | 缓解策略 |
|---|---|---|---|
| R1 | muse_framework 在 Android 编译失败 | 🔴 高 | 提前在 P0 用最小子模块测试;若失败,则跳过 framework,直接用 Compose |
| R2 | engraving 隐藏的 Qt UI 依赖未发现 | 🟡 中 | P0 优先独立编译 engraving/dom 子模块,验证纯度 |
| R3 | 音频后端 Oboe 与 MuseSounds 不兼容 | 🔴 高 | Phase 1 先用 SoundFont 简化版,MuseSounds 留 Phase 3 |
| R4 | APK 超过 Play Store 限制 | 🟡 中 | AAB + ABI split + 动态交付 soundfont |
| R5 | 触控手感不达标(误触、延迟) | 🟡 中 | 用 HapticFeedback + 阈值滤波;Phase 2 大量真机测试 |
| R6 | 大谱面在低端机性能差 | 🟡 中 | LOD + 视口剔除 + 离屏缓存 |
| R7 | NDK Clang 版本不达上游要求 | 🟢 低 | 升级 NDK r28(带 Clang 20)或放宽检查 |
| R8 | GPL-3.0 与 Play Store 政策冲突 | 🟡 中 | GPL-3.0 允许分发,但需开源;确保 CLA 流程合规 |
| R9 | 上游 main 分支变更打破移植 | 🟡 中 | 锁定 release tag(v4.7.2),每 6 个月 rebase |
| R10 | 折叠屏 / 大屏适配额外成本 | 🟡 中 | 用 Jetpack WindowManager + values-swXXXdp |
| R11 | 中文字体在 engraving 中渲染异常 | 🟢 低 | FreeSerif/FreeSans 已含 CJK,验证即可 |
| R12 | 触控 PPI 探测在不同厂商 ROM 不一致 | 🟡 中 | 多机型回归矩阵;以 WindowMetrics 为准而非已废弃的 Display.getMetrics |

---

## 10. 结论与建议

### 10.1 主要结论

1. **完整移植技术上可行**,但工作量巨大,核心难点不在"翻译"而在"重写 UI 与替换音频后端"。
2. **engraving/dom 数据模型与 rendering 排版引擎**是真正的资产,平台无关,可直接 NDK 编译复用。这是本次移植最大的技术红利。
3. **QML UI + muse_framework** 是主要工作量,建议采用"Qt for Android 跑通 MVP → Compose 逐步替换"的渐进路线。
4. **PPI 智能适配方案**通过四维组合可覆盖从 ldpi(120 dpi)到 xxxhdpi(640 dpi)、从手机到折叠屏的全场景:
   - 维度一(density-independent):保证 UI 元素物理尺寸恒定;
   - 维度二(矢量缩放):保证谱面任意缩放不失真;
   - 维度三(资源多档位):位图资源按密度桶选择,降低内存;
   - 维度四(运行时动态):响应旋转、折叠、字号变更。
5. **触控适配**重点在于手势映射(长按代替右键、双指缩放、拖动平移)+ UI 改造(BottomSheet 替代侧栏、48dp 最小目标)。

### 10.2 行动建议

#### 立即可执行(本周)

1. ✅ 已完成源码浅克隆;
2. 拉取 submodule:`git -C MuseScore submodule update --init --recursive --depth 1`;
3. 安装 Android NDK r28 + Qt 6.8 for Android;
4. 尝试用 NDK 单独编译 `src/engraving/dom/` 验证 PoC。

#### 短期(1 个月内)

5. 完成 Phase 0 PoC,产出可加载并渲染一个 Measure 的最小 APK;
6. 若 PoC 失败,改走方案 B(纯 Compose + JNI 调 engraving)。

#### 中期(3–4 个月)

7. 完成 Phase 1 MVP,内部测试通过;
8. 持续完善 PPI 适配与触控手势库。

#### 长期

9. 按路线图推进至全功能;
10. 与上游 MuseScore 社区同步,推动 Android 作为官方 target(理想情况下合并 PR)。

### 10.3 关键技术选型总结

| 决策项 | 选择 | 理由 |
|---|---|---|
| 内核语言 | C++(engraving) | 上游资产复用 |
| UI 框架 | Compose(长期)/ QML(过渡) | 渐进迁移 |
| 构建 | CMake + Android Gradle | 上游一致 + Android 标准 |
| 音频 | Oboe | 官方推荐,低延迟 |
| 文件访问 | SAF | Android 标准 |
| PPI 适配 | 四维组合方案 | 见 §7 |
| 打包 | AAB + Play Asset Delivery | 体积合规 |
| 最低 API | Android 9 (API 28) | 覆盖 95%+ 设备 |
| 目标 API | Android 14 (API 34) | Play Store 要求 |

---

## 附录 A:关键文件路径参考

### 上游关键 CMake 文件

- 顶层入口: `MuseScore/CMakeLists.txt`
- 构建配置: `MuseScore/SetupConfigure.cmake`
- 构建脚本: `MuseScore/build.cmake`
- Qt 设置: `MuseScore/buildscripts/cmake/SetupQt6.cmake`
- 平台信息: `MuseScore/buildscripts/cmake/GetPlatformInfo.cmake`
- 模块声明: `MuseScore/buildscripts/cmake/DeclareModuleSetup.cmake`

### 上游关键源码入口

- 应用主入口: `MuseScore/src/app/main.cpp`
- GUI 应用类: `MuseScore/src/app/internal/guiapp.cpp`
- 模块注册: `MuseScore/src/appshell/appshellmodule.cpp`
- 谱面内核: `MuseScore/src/engraving/dom/score.h`
- 排版引擎: `MuseScore/src/engraving/rendering/scorelayout.cpp`
- 渲染绘制: `MuseScore/src/engraving/rendering/score/paint.cpp`

### 上游模块清单(来自 CMakeLists.txt)

```
Tier A (直接 NDK 编译):
  engraving(含 dom/rw/rendering/style/infrastructure/playback/compat)
  converter, context
  importexport: musicxml, midi, mei, mnx, musedata, ove,
                 capella, bb, bww, tabledit, lyrics, guitarpro

Tier B (需 Qt 适配):
  engraving/internal, engraving/accessibility
  importexport: audioexport, imagesexport, videoexport
  braille, print, preferences

Tier C (QML UI,需重写):
  appshell, notation, notationscene, palette, playback,
  propertiespanel, instrumentsscene, project, musesounds
  + muse_framework 子模块
```

## 附录 B:Android NDK 编译 engraving/dom 的 CMake 骨架

```cmake
# android.toolchain.cmake (示意)
set(CMAKE_SYSTEM_NAME Android)
set(CMAKE_SYSTEM_VERSION 28)
set(ANDROID_ABI arm64-v8a)
set(ANDROID_NDK $ENV{ANDROID_NDK_HOME})
set(CMAKE_C_COMPILER ${ANDROID_NDK}/toolchains/llvm/prebuilt/windows-x86_64/bin/aarch64-linux-android28-clang.cmd)
set(CMAKE_CXX_COMPILER ${ANDROID_NDK}/toolchains/llvm/prebuilt/windows-x86_64/bin/aarch64-linux-android28-clang++.cmd)

# 在 MuseScore/CMakeLists.txt 中添加
if(ANDROID)
    set(MUSESCORE_BUILD_CONFIGURATION "android" CACHE STRING "")
    set(MUE_BUILD_APPSHELL_MODULE OFF)
    set(MUE_BUILD_NOTATION_MODULE OFF)
    set(MUE_BUILD_NOTATIONSCENE_MODULE OFF)
    set(MUE_BUILD_PALETTE_MODULE OFF)
    set(MUE_BUILD_PLAYBACK_MODULE OFF)
    set(MUE_BUILD_PROPERTIESPANEL_MODULE OFF)
    set(MUE_BUILD_INSTRUMENTSSCENE_MODULE OFF)
    set(MUE_BUILD_PROJECT_MODULE OFF)
    set(MUE_BUILD_MUSESOUNDS_MODULE OFF)
    set(MUE_BUILD_BRAILLE_MODULE OFF)
    set(MUE_BUILD_MACOS_INTEGRATION OFF)
    set(MUE_BUILD_IMPEXP_VIDEOEXPORT_MODULE OFF)
    set(MUE_BUILD_IMPEXP_AUDIOEXPORT_MODULE OFF)
    # 仅保留 Tier A
    add_subdirectory(src/engraving)
endif()
```

## 附录 C:JNI 接口示意

```kotlin
// EngravingBridge.kt
class EngravingBridge {
    companion object {
        init { System.loadLibrary("engraving_jni") }
    }

    external fun nativeInit(config: DeviceProfile): Boolean
    external fun openScore(uri: String): Long  // 返回 score 句柄
    external fun closeScore(handle: Long)
    external fun getScoreTitle(handle: Long): String
    external fun getMeasureCount(handle: Long): Int
    external fun renderToBitmap(handle: Long, width: Int, height: Int, scale: Float): Bitmap
    external fun setViewport(handle: Long, scale: Float, tx: Float, ty: Float)
}
```

```cpp
// engraving_jni.cpp
extern "C" JNIEXPORT jlong JNICALL
Java_com_musescore_android_EngravingBridge_openScore(
        JNIEnv* env, jobject, jstring uri) {
    const char* path = env->GetStringUTFChars(uri, nullptr);
    auto reader = mu::engraving::MscReader();
    reader.open(path);
    auto score = mu::engraving::MasterScore::create();
    score->read(reader);
    env->ReleaseStringUTFChars(uri, path);
    return reinterpret_cast<jlong>(score);
}
```

## 附录 D:用户偏好与约束

根据记忆系统记录的用户偏好:
- 沟通语言: 中文 ✅
- 数学公式格式: LaTeX `$$...$$` ✅
- 约束: 限制或修复类似的异常标识符(在移植代码命名阶段需注意)

---

## 11. 附录:Krita Android 移植参考与可行性再评估

> 本章节基于 KDE/krita 仓库 master 分支(commit `c24e119`,2026-07-19)的源码与 CI 配置调研产出。  
> 调研路径:GitHub REST API + raw.githubusercontent.com(本地浅克隆因仓库 9.9 GB 过大触发 RPC 重置失败)。

### 11.1 Krita 与 MuseScore 的项目相似度

| 维度 | Krita | MuseScore | 相似度 |
|---|---|---|---|
| 上游语言 | C++ | C++ | ★★★★★ |
| UI 框架 | Qt 5/6 Widgets | Qt 6 + QML | ★★★★ |
| 构建系统 | CMake | CMake | ★★★★★ |
| 许可证 | GPL-3.0 | GPL-3.0 | ★★★★★ |
| 社区 | KDE / invent.kde.org | muse.org / GitHub | ★★★ |
| 原生平台 | Linux/Win/macOS | Linux/Win/macOS | ★★★★★ |
| 第三方依赖管理 | FetchContent + krita-deps-management | FetchContent | ★★★★ |
| 输入模型 | 高精度笔 + 鼠标 | 鼠标 + 键盘 | ★★★ |
| 渲染方式 | OpenGL/Vulkan 位图栅格化 | 矢量绘制(QPainter) | ★★ |
| 文件格式 | KRA/KRZ(自研) | MSCZ/MSCX + 10+ 标准 | ★★ |
| 音频需求 | 无(绘画软件) | 必需(播放 + MIDI) | ☆ |

**结论:** 框架层与构建层高度同构,UI 与渲染层差异较大。Krita 是 MuseScore 移植的**最佳参考实现**——它已经走通了"C++ + Qt 桌面应用 → Android"这条路。

### 11.2 Krita Android 移植的实际架构

#### 11.2.1 目录结构

Krita 的 Android 移植代码**不在根目录 `android/`**,而是分散在以下三处:

```
KDE/krita/
├── README.android.md                          # 移植文档
├── config-android-stdio-forwarding.h.cmake   # Android 专用配置(标准 IO 转发)
├── config-high-dpi-scale-factor-rounding-policy.h.in  # 高 DPI 缩放策略
├── packaging/
│   └── android/
│       ├── apk/                              # Android Gradle 工程
│       │   ├── AndroidManifest.xml
│       │   ├── build.gradle
│       │   ├── gradle.properties
│       │   ├── gradle/wrapper/
│       │   ├── gradlew / gradlew.bat
│       │   ├── proguard-rules.pro
│       │   ├── res/  res-src/                # 资源
│       │   ├── flavors/                      # 产品风味(debug/nightly/release)
│       │   └── src/org/krita/android/        # Java 入口(13 个类)
│       └── fdroid/                           # F-Droid 发布配置
├── build-tools/ci-scripts/
│   ├── android.yml                            # CI 主入口
│   ├── build-android-package.py              # APK 构建脚本
│   ├── build-android-appbundle.py            # AAB 构建脚本
│   ├── rename-signed-apk-packages.py         # 签名重命名
│   └── upload-nightly-packages.py            # CDN 上传
└── 源码内 #ifdef Q_OS_ANDROID 条件编译        # 平台特定代码散布
```

#### 11.2.2 Java 入口类清单(13 个)

`packaging/android/apk/src/org/krita/android/` 下:

| 类 | 职责 | 对 MuseScore 的对应物 |
|---|---|---|
| `MainActivity` | 应用入口,继承 `QtActivity` | 直接复用模式 |
| `JNIWrappers` | 所有 C++ 调用的 JNI 桥接静态方法 | 直接复用模式 |
| `DocumentSaverService` | ForegroundService,生命周期中保存文档 | 必备(mscz 自动保存) |
| `ConfigsManager` | 配置与 assets 复制 | 必备(字体/资源) |
| `ScalingDialog` | 屏幕缩放对话框(PPI 适配) | 必备 |
| `VideoEncoder` | 视频编码 | 必备(MuseScore 视频导出) |
| `DonationDialog/Helper/Offer/Product/ProductView/Query` | Google Play 内购(6 个类) | 可选 |
| `KisSupporterProduct` | 捐赠产品定义 | 可选 |

#### 11.2.3 AndroidManifest.xml 关键决策

从 [packaging/android/apk/AndroidManifest.xml](https://github.com/KDE/krita/blob/master/packaging/android/apk/AndroidManifest.xml) 提取的核心策略:

| 决策 | 值 | 启示 |
|---|---|---|
| Application 类 | `org.qtproject.qt5.android.bindings.QtApplication` | Qt for Android 经典模式 |
| 主 Activity | `org.krita.android.MainActivity` extends `QtActivity` | 同上 |
| 启动模式 | `singleTask` | 防止多实例(避免文件状态混乱) |
| 配置变更 | `orientation\|uiMode\|screenLayout\|screenSize\|smallestScreenSize\|layoutDirection\|locale\|fontScale\|keyboard\|keyboardHidden\|navigation\|mcc\|mnc\|density` | **声明全部不重启,自行处理**(MuseScore PPI 适配必学) |
| 支持屏幕 | `xlargeScreens=true, largeScreens=true, normalScreens=false, smallScreens=false` | **只支持平板** |
| 可调整大小 | `android:resizeableActivity="true"` | 多窗口支持 |
| OpenGL ES | `0x00030000`(3.0)必需 | 图形加速基线 |
| 外部键盘 | `android.hardware.type.pc` 可选 | 支持但不强制 |
| Qt 库部署 | `bundle_local_qt_libs=1, use_local_qt_libs=1` | Qt 库打包进 APK |
| Qt 库前缀 | `/data/local/tmp/qt/` | 运行时解压路径 |
| 后台运行 | `background_running=false` | 不允许后台 |
| 自动屏幕缩放 | `auto_screen_scale_factor=false` | **手动控制 PPI**(关键!) |
| 样式提取 | `extract_android_style=default` | Qt 主题机制 |
| 文件类型注册 | 40+ MIME 类型 + `.kra/.krz` 扩展名 | MuseScore 需注册 `.mscz/.mscx/.musicxml/.mxl/.mid/.kar` 等 |
| S Pen 支持 | `com.samsung.android.support.REMOTE_ACTION` | 三星设备专属 |
| Foreground Service | `DocumentSaverService` 类型 `shortService` | Android 12+ 兼容 |

#### 11.2.4 构建工具链(三 ABI + 三模式)

从 [build-tools/ci-scripts/android.yml](https://github.com/KDE/krita/blob/master/build-tools/ci-scripts/android.yml) 提取:

**ABI 矩阵:**

| ABI | 用途 | 包通用 artifacts |
|---|---|---|
| `arm64-v8a` | 现代 64 位 ARM(主流) | ✅ |
| `armeabi-v7a` | 旧 32 位 ARM(兼容) | ❌ |
| `x86_64` | 模拟器 + Intel 平板 | ❌ |

**构建模式:**

| 模式 | 触发 | 测试 | 签名 | 上传 CDN |
|---|---|---|---|---|
| `debug` | 手动 | ✅ ON | ❌ | ✅(artifact) |
| `nightly` | 每周计划 | ✅ ON | ✅ notary-service | ✅ |
| `release` | release/* 分支推送 | ❌ OFF | ✅ notary-service | ✅ |

**最终聚合:** `android-build-appbundle` 任务把三个 ABI 产物合成一个 `.aab`(Play Store 标准格式)。

**关键 CI 变量:**

```yaml
VM_IMAGE_NAME_ANDROID: 'storage.kde.org/vm-images/krita-android-sdk35-2204'
CMAKE_TOOLCHAIN_FILE: $CI_PROJECT_DIR/krita-deps-management/tools/android-toolchain-krita.cmake
KDECI_SKIP_ECM_ANDROID_TOOLCHAIN: True   # 跳过 KDE ECM,用自定义 toolchain
KDECI_WORKDIR_PATH: /tmp/wd              # 必须在源码树外(androiddeployqt 限制)
```

**SDK/NDK 版本:**
- Android SDK 35(Android 15)
- Android NDK r22b(注释中明示)

**关键陷阱:**
> androiddeployqt 不支持 _install 文件夹与 QML deps 在源码根目录共处,会跳过所有 Qt QML 模块。必须把 WORKDIR 切换到源码树外(如 `/tmp/wd`)。

### 11.3 Krita 在 MainActivity 中的关键 Android 适配模式

从 [MainActivity.java](https://github.com/KDE/krita/blob/master/packaging/android/apk/src/org/krita/android/MainActivity.java) 提取的 8 大适配模式,MuseScore 移植可逐条借鉴:

#### 11.3.1 SDL2 音频后端(关键替代方案)

```java
import org.libsdl.app.SDLAudioManager;

@Override
public void onCreate(Bundle savedInstanceState) {
    SDLAudioManager.initialize();
    SDLAudioManager.setContext(this);
    SDLAudioManager.nativeSetupJNI();
    super.onCreate(savedInstanceState);
}
```

→ **Krita 用 SDL2 跨平台音频**,而非 Android 原生 Oboe/AudioTrack。  
→ **对 MuseScore 的启示:** 除了 Oboe,SDL2 也是可行的音频后端选项——尤其 MuseScore 上游若已用 PortAudio,SDL2 包装层更薄、跨平台一致性更好。

#### 11.3.2 触控板事件手动转发(关键触控适配)

```java
@Override
public boolean onGenericMotionEvent(MotionEvent event) {
    // Android 不会把非 SOURCE_CLASS_POINTER 事件发给被点击的 view,
    // 所以触控板事件需手动转发到 Qt QPA
    if (event.isFromSource(InputDevice.SOURCE_TOUCHPAD)) {
        return QtNative.getInputEventDispatcher()
                       .sendGenericMotionEvent(event, event.getDeviceId());
    }
    return super.onGenericMotionEvent(event);
}
```

→ **关键洞察:** Android 触控事件分发机制与 Qt 期望的不一致,需要 Java 层手动桥接。MuseScore 必须有同样的桥接代码。

#### 11.3.3 Activity 生命周期 + 文档保存

```java
@Override
public void onPause() {
    super.onPause();
    if (haveLibsLoaded) {
        synchronized(this) {
            startServiceGeneric(DocumentSaverService.START_SAVING);
        }
    }
}

@Override
public void onDestroy() {
    startServiceGeneric(DocumentSaverService.KILL_PROCESS);
    super.onDestroy();
}
```

→ Android onPause 触发自动保存(防止被系统杀掉丢失数据)。  
→ MuseScore 必须实现 `MsczSaverService`,在 onPause 时把 engraving/dom 的 Score 序列化到磁盘。

#### 11.3.4 Android 12+ Foreground Service 限制兼容

```java
@RequiresApi(api = Build.VERSION_CODES.S)
void startForegroundServiceS(Intent intent) {
    try {
        try {
            startForegroundService(intent);
        } catch (ForegroundServiceStartNotAllowedException e) {
            // Service 已在运行,尝试不带 foreground 启动
            startService(intent);
        }
    } catch (ServiceStartNotAllowedException e) {
        // onPause 在已暂停的应用上调用,过了几分钟截止时间
        Log.w(TAG, "ServiceStartNotAllowedException: " + e);
    }
}
```

→ Android 12 引入的 Foreground Service 启动限制需要双重 try-catch。  
→ MuseScore 文档保存服务必须采用相同模式。

#### 11.3.5 崩溃诊断(Android 11+)

```java
public ApplicationExitInfo getLastApplicationExitInfo() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        ActivityManager am = getSystemService(ActivityManager.class);
        List<ApplicationExitInfo> exitReasons =
            am.getHistoricalProcessExitReasons(null, 0, 1);
        if (exitReasons != null && !exitReasons.isEmpty()) {
            return exitReasons.get(0);
        }
    }
    return null;
}
```

→ 通过 `ActivityManager.getHistoricalProcessExitReasons` 获取上次崩溃原因,可在下次启动时上报或提示用户。  
→ MuseScore 应在启动时检查并上报到 Sentry(上游已用 Sentry)。

#### 11.3.6 厂商碎片化适配

```java
public static boolean looksLikeXiaomiDevice() {
    return containsXiaomi(Build.BRAND) || containsXiaomi(Build.MANUFACTURER);
}
```

→ 小米等厂商 ROM 有特殊行为(如全屏沉浸式差异)。  
→ MuseScore 也需要厂商适配矩阵(Samsung/Xiaomi/Huawei/OPPO)。

#### 11.3.7 Intent 文件 URI 传递

```java
@Override
public void onCreate(Bundle savedInstanceState) {
    Intent i = getIntent();
    String uri = getUri(i);
    if (uri != null) {
        // URI 作为命令行参数传给 C++ main()
        i.putExtra("applicationArguments", uri);
    }
}

@Override
protected void onNewIntent(Intent intent) {
    String uri = getUri(intent);
    if (uri != null) {
        JNIWrappers.openFileFromIntent(uri);
    }
}
```

→ 通过 SAF(`content://` URI)打开文件的两种路径:
  - 冷启动:作为 `applicationArguments` 命令行参数传给 main()
  - 热启动(应用已在运行):直接 JNI 调用 `openFileFromIntent`

→ MuseScore 必须实现同样的双路径机制。

#### 11.3.8 全屏管理避免 UI 闪烁

```java
@Override
public void onStart() {
    super.onStart();
    if (!serviceStarted) {
        serviceStarted = true;
        // 在 Qt 主窗口显示前全屏化,避免 resize 闪烁
        trySetFullScreen(true);
        startService(new Intent(this, DocumentSaverService.class));
    }
}
```

→ 全屏切换时机很重要:在 Qt UI resize 之前完成,避免闪烁。  
→ MuseScore 也需在 onStart 而非 onCreate 末尾设置全屏。

### 11.4 Krita 与 MuseScore 移植难度对比

#### 11.4.1 难度评分矩阵

| 移植维度 | Krita 实测难度 | MuseScore 预估难度 | 差异原因 |
|---|---|---|---|
| **C++ 内核编译** | ★★ 中 | ★☆ 低 | MuseScore engraving/dom 比 Krita 数据模型更平台无关 |
| **UI 框架适配** | ★★★★★ 极高 | ★★★ 中 | Krita 是 Qt Widgets(老),MuseScore 是 QML(原生触控友好) |
| **目标屏幕范围** | ★★ 只支持平板 | ★★★★ 手机+平板 | MuseScore 要支持小屏,UI 重排工作量大 |
| **音频后端** | ★★ 用 SDL2 | ★★★★ 必改 Oboe/SDL2 | MuseScore 音频是核心功能,Krita 可选 |
| **第三方依赖** | ★★★ KDE ECM | ★★★★ muse_framework | MuseScore 有独立 UI 子模块 |
| **文件 I/O** | ★★ 单一 KRA | ★★★★ 10+ 格式 | MuseScore 多格式读写,部分有 Qt 依赖 |
| **触控适配** | ★★★★ 笔压为主 | ★★★ 触控为主 | Krita 笔压 API 透传复杂,MuseScore 触控手势更直接 |
| **性能优化** | ★★★★ 图像渲染重 | ★★ 矢量绘制轻 | Krita 需要 OpenGL/Vulkan,MuseScore QPainter 足够 |
| **打包分发** | ★★ 已成熟 | ★★ 沿用模式 | 两者都用 AAB |
| **总评** | **难度★★★★** 已落地 | **难度★★★** 可行 | MuseScore 因 QML 比 Widgets 更易,但音频与多格式拉高难度 |

#### 11.4.2 Krita 已解决而 MuseScore 需重做的问题

| 问题 | Krita 解决方案 | MuseScore 对应策略 |
|---|---|---|
| Qt 库打包进 APK | `bundle_local_qt_libs=1` | 沿用(Qt 6 同样支持) |
| Qt 库解压路径 | `/data/local/tmp/qt/` | 沿用 |
| androiddeployqt 与源码树冲突 | WORKDIR 切到 `/tmp/wd` | 沿用 |
| 触控板事件分发 | `onGenericMotionEvent` 手动转发 | 沿用 |
| Foreground Service 限制 | 双 try-catch | 沿用 |
| 崩溃诊断 | `getHistoricalProcessExitReasons` | 沿用 |
| 厂商碎片化 | `looksLikeXiaomiDevice()` 等判断 | 沿用并扩展 |
| 文件 URI 双路径 | `applicationArguments` + `onNewIntent` | 沿用 |
| S Pen 支持 | `REMOTE_ACTION` intent | 可选(MuseScore 主要是触控) |

#### 11.4.3 MuseScore 独有的难题(Krita 未遇到)

| 难题 | 原因 | 评估 |
|---|---|---|
| **音频引擎替换** | Krita 无音频;MuseScore 必须有 MIDI 播放 + SoundFont + MuseSounds | 🔴 高难度 |
| **muse_framework 移植** | Krita 用 KDE Framework(成熟);MuseScore 用自研 framework | 🔴 高难度 |
| **手机小屏适配** | Krita 直接 `smallScreens=false`;MuseScore 要支持手机 | 🔴 高难度 |
| **10+ 文件格式 I/O** | Krita 只 KRA/KRZ;MuseScore 有 MusicXML/MIDI/MEI/MNX 等 | 🟡 中难度 |
| **谱面矢量渲染性能** | Krita 用 OpenGL/Vulkan;MuseScore 用 QPainter,移动端可能需 Skia | 🟡 中难度 |
| **打印功能** | Krita 不打印;MuseScore 要打印谱面 | 🟡 中难度(PrintManager) |
| **多窗口/多文档** | Krita 单文档;MuseScore 多谱面 | 🟡 中难度 |

### 11.5 基于证据的可行性再评估

#### 11.5.1 可行性结论(更新版)

**整体可行性: ✅ 高于原评估**

原因:
1. **Krita 已证明** Qt + CMake 桌面应用可移植 Android 并通过 Play Store 发布。
2. **MuseScore 的 QML** 比 Krita 的 Qt Widgets 更适合触控(原生 PointerHandler)。
3. **engraving/dom 纯 C++** 内核可直接 NDK 编译(已在 §3.2 验证)。
4. **Krita 的 AndroidManifest、CI 脚本、Java 入口类** 大部分可直接借用模板。
5. **SDL2 作为音频后端** 是除 Oboe 外的另一条可行路径(Krita 已验证)。

#### 11.5.2 移植难度修正

| 阶段 | 原评估工时 | 修正工时 | 修正理由 |
|---|---|---|---|
| Phase 0 (PoC) | 1 个月 | **2–3 周** | Krita toolchain 模板可直接借用 |
| Phase 1 (MVP) | 3–4 个月 | **2–3 个月** | AndroidManifest/CI/Java 入口类可大量复用 Krita 模式 |
| Phase 2 (Compose 化) | 3 个月 | **3 个月** | 与 Krita 模式无关,纯 MuseScore 自身工作 |
| Phase 3 (全功能) | 5–9 个月 | **4–6 个月** | Krita 的 S Pen/触控板/全屏/Foreground Service 模式可复用 |
| Phase 4 (发布) | 3 个月 | **1–2 个月** | Krita 的 AAB 签名 + CDN 上传流程成熟可借鉴 |
| **总计** | **12–18 个月** | **9–14 个月** | **整体缩短 25–30%** |

#### 11.5.3 推荐策略调整

基于 Krita 证据,对 §5 的策略对比表更新建议:

| 维度 | 原推荐 | Krita 证据后推荐 |
|---|---|---|
| UI 框架(Phase 1) | Qt for Android + QML | **不变** (Krita 已验证 Qt for Android 路径) |
| 音频后端 | Oboe | **Oboe 或 SDL2 二选一** (Krita 用 SDL2,SDL2 跨平台一致性更好) |
| 目标屏幕 | 手机 + 平板 | **Phase 1 仅平板** (借鉴 Krita 策略,降低风险;Phase 2 再扩手机) |
| 打包 | AAB | **不变** (Krita 已用 AAB + 三 ABI 聚合模式) |
| CMake toolchain | 自研 | **借鉴 krita-deps-management** (KDE 已成熟) |
| CI | GitHub Actions | **不变** (但可参考 Krita 的 android.yml 模板) |
| 签名 | 自管 | **借鉴 ci-notary-service** (KDE 开源签名服务) |

#### 11.5.4 关键风险更新

基于 Krita 证据,§9 风险表更新:

| # | 风险 | 原等级 | 修正等级 | 修正理由 |
|---|---|---|---|---|
| R1 | muse_framework 在 Android 编译失败 | 🔴 高 | 🔴 高(不变) | Krita 用 KDE Framework 已成熟,MuseScore 用自研 framework 风险更大 |
| R3 | 音频后端 Oboe 与 MuseSounds 不兼容 | 🔴 高 | 🟡 中 | **SDL2 提供了替代路径**(Krita 已用) |
| R5 | 触控手感不达标 | 🟡 中 | 🟢 低 | Krita 已解决触控板 + 全屏 + 厂商碎片化,模式可复用 |
| R7 | NDK Clang 版本不达上游要求 | 🟢 低 | 🟢 低(不变) | Krita 用 NDK r22b 已工作,Qt 6 for Android 用 NDK r25+ |
| **R13 (新增)** | Android 12+ Foreground Service 启动限制 | — | 🟡 中 | Krita 已暴露此问题,需双 try-catch 模式 |
| **R14 (新增)** | androiddeployqt 与源码树冲突 | — | 🟡 中 | Krita 已暴露此问题,需切换 WORKDIR 到源码树外 |
| **R15 (新增)** | 触控板事件分发不一致 | — | 🟡 中 | Krita 已暴露此问题,需 Java 层手动桥接 |

### 11.6 行动清单更新

基于 Krita 证据,§10.2 的行动建议更新:

#### 立即可执行(本周)

1. ✅ MuseScore 源码已克隆(v4.5.2)
2. ⏳ 拉取 submodule(`git -C MuseScore submodule update --init --recursive --depth 1`)
3. ⏳ **新增:获取 Krita 移植模板**——用 sparse-checkout 仅拉 `packaging/android/` 与 `build-tools/ci-scripts/android.yml`,避免完整克隆:
   ```bash
   git clone --depth 1 --filter=blob:none --sparse https://github.com/KDE/krita.git Krita-ref
   cd Krita-ref && git sparse-checkout set packaging/android build-tools/ci-scripts README.android.md
   ```
4. ⏳ 安装 Android NDK r25b+(Qt 6 推荐)+ Qt 6.8 for Android
5. ⏳ 尝试用 NDK 单独编译 `src/engraving/dom/` 验证 PoC

#### 短期(1 个月内)

6. ⏳ 完成 Phase 0 PoC,**复用 Krita 的 AndroidManifest.xml 与 MainActivity.java 作为模板**
7. ⏳ 实现 `MsczSaverService`(借鉴 Krita `DocumentSaverService`)
8. ⏳ 实现触控板事件桥接(借鉴 Krita `onGenericMotionEvent` 模式)
9. ⏳ 评估音频后端:**对比 Oboe 与 SDL2 二选一**

#### 中期(2–3 个月)

10. ⏳ 完成 Phase 1 MVP,**仅支持平板**(largeScreens/xlargeScreens,借鉴 Krita 策略)
11. ⏳ 用 Krita CI 模板搭建 GitHub Actions Android pipeline(三 ABI + AAB 聚合)
12. ⏳ 持续完善 PPI 适配与触控手势库

### 11.7 关键代码引用清单

便于后续直接查阅:

| Krita 文件 | 用途 |
|---|---|
| [README.android.md](https://github.com/KDE/krita/blob/master/README.android.md) | Android 构建说明 |
| [packaging/android/apk/AndroidManifest.xml](https://github.com/KDE/krita/blob/master/packaging/android/apk/AndroidManifest.xml) | 清单模板 |
| [packaging/android/apk/build.gradle](https://github.com/KDE/krita/blob/master/packaging/android/apk/build.gradle) | Gradle 构建脚本 |
| [packaging/android/apk/src/org/krita/android/MainActivity.java](https://github.com/KDE/krita/blob/master/packaging/android/apk/src/org/krita/android/MainActivity.java) | Activity 入口模板 |
| [packaging/android/apk/src/org/krita/android/JNIWrappers.java](https://github.com/KDE/krita/blob/master/packaging/android/apk/src/org/krita/android/JNIWrappers.java) | JNI 桥接模板 |
| [packaging/android/apk/src/org/krita/android/DocumentSaverService.java](https://github.com/KDE/krita/blob/master/packaging/android/apk/src/org/krita/android/DocumentSaverService.java) | 文档保存服务模板 |
| [packaging/android/apk/src/org/krita/android/ScalingDialog.java](https://github.com/KDE/krita/blob/master/packaging/android/apk/src/org/krita/android/ScalingDialog.java) | PPI 缩放对话框 |
| [packaging/android/apk/src/org/krita/android/ConfigsManager.java](https://github.com/KDE/krita/blob/master/packaging/android/apk/src/org/krita/android/ConfigsManager.java) | assets 复制管理 |
| [packaging/android/apk/src/org/krita/android/VideoEncoder.java](https://github.com/KDE/krita/blob/master/packaging/android/apk/src/org/krita/android/VideoEncoder.java) | 视频编码 |
| [build-tools/ci-scripts/android.yml](https://github.com/KDE/krita/blob/master/build-tools/ci-scripts/android.yml) | CI Android job 模板 |
| [build-tools/ci-scripts/build-android-package.py](https://github.com/KDE/krita/blob/master/build-tools/ci-scripts/build-android-package.py) | APK 构建脚本 |
| [build-tools/ci-scripts/build-android-appbundle.py](https://github.com/KDE/krita/blob/master/build-tools/ci-scripts/build-android-appbundle.py) | AAB 构建脚本 |
| [.gitlab-ci.yml](https://github.com/KDE/krita/blob/master/.gitlab-ci.yml) | CI 主入口 |

### 11.8 本章节小结

1. **Krita 是 MuseScore 移植的最佳参考实现**,因为技术栈(Qt + CMake + GPL-3.0)、原生平台、依赖管理模式高度同构。
2. **Krita 的 Android 移植代码已开源并稳定运行**,可直接借鉴 AndroidManifest、Java 入口类、CI 脚本、CMake toolchain。
3. **关键发现颠覆原假设**:Krita 不用 `android/` 根目录,而是 `packaging/android/apk/` + 源码内 `#ifdef Q_OS_ANDROID` 散布。
4. **MuseScore 移植难度低于 Krita**:因 QML 比 Qt Widgets 更适合触控;但音频引擎与多格式 I/O 是 Krita 没有的额外工作。
5. **修正后总工时 9–14 个月**(比原 12–18 个月缩短 25–30%),主要得益于 Krita 模板的复用。
6. **新增 3 个风险**(R13 Foreground Service 限制、R14 androiddeployqt 冲突、R15 触控板事件桥接),均有 Krita 现成解决方案。
7. **音频后端 SDL2 是新增的备选方案**,与原推荐的 Oboe 并行评估。

---

**文档结束。**
