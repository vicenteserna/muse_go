# 上游基线与同步说明 / Upstream Baseline

## 基线

| 项目 | 值 |
|---|---|
| 上游仓库 | https://github.com/musescore/MuseScore |
| 基线 commit | `ac9d3bc`（`Merge pull request #27818 from musescore/ci/windows_sign_452_dis`） |
| 版本系列 | MuseScore Studio 4.5.2（最近标签 `v4.5.2`） |
| 上游协议 | GPL-3.0 |
| 上游子模块 | 无 |

本仓库是上游源码树的**快照式 fork**：目录结构与上游保持一致（`CMakeLists.txt` 位于仓库根），
在其上叠加 muses_go 的 Android 移植改动。为便于分发，仓库以单个 initial commit 起始，
未携带上游 Git 历史。

## 如何与上游对照

```bash
# 1) 在本仓库中添加上游远端并取回基线
git remote add upstream https://github.com/musescore/MuseScore.git
git fetch upstream ac9d3bc

# 2) 查看 muses_go 相对上游基线的全部改动
git diff ac9d3bc HEAD --stat
git diff ac9d3bc HEAD -- src/            # 只看源码改动
git diff ac9d3bc HEAD -- ':!share/locale' # 排除翻译文件噪音

# 3) 导出补丁集（便于 review 或移植到其他上游版本）
git format-patch ac9d3bc..HEAD -o /tmp/muses_go-patches
```

## 改动分布（相对基线）

### 新增（muses_go 独有）

| 路径 | 用途 |
|---|---|
| `android_qt/` | **出货 APK 的 Android 工程素材**：`AndroidManifest.xml`、`res/`（图标、`libs.xml`、`qtprovider_paths.xml`）、`MuseScoreQtActivity.java`、`MidiDeviceOpener.java` |
| `android/` | 早期 Kotlin + Compose PoC 骨架（**实验性**，非出货路线，Gradle 构建文件不完整） |
| `packaging/android/` | Manifest 与 ProGuard 规则参考 |
| `buildscripts/cmake/android.toolchain.cmake` | Android NDK 工具链封装 |
| `src/engraving/jni/` | JNI 桥接层（PoC 路线使用） |
| `src/app/internal/androidfileopenbridge.{h,cpp}` | 处理 `content://` / `file://` 打开与分享 mscz/mscx |
| `src/framework/audio/internal/platform/android/` | Android 音频输出（OpenSL ES / AAudio 适配） |
| `src/framework/midi/internal/platform/android/` | Android MIDI（AMidi，OTG USB 设备） |
| `src/appshell/qml/platform/android/` | Android 端外壳 QML |
| `src/framework/stubs/**`、`src/stubs/**` 新增桩 | 关闭 VST/audioplugins、云账户、MuseSounds、Learn、打印等桌面端功能 |
| `share/sound/GeneralUser-GS.sf2` | Android 端默认音色库（非 GPL，见 `NOTICE.md`） |
| `.github/workflows/android-build.yml` | 实验性 CI（构建 PoC 骨架，非出货流程） |
| `docs/muses_go/`、`scripts/android/` | 移植文档与构建脚本 |

### 修改（约 300 个上游文件）

| 范围 | 改动主旨 |
|---|---|
| `CMakeLists.txt`、`SetupConfigure.cmake`、`buildscripts/cmake/*` | 新增 `MUSESCORE_BUILD_CONFIGURATION=android` 分支、Qt6/SndFile/平台探测适配 |
| `src/framework/uicomponents/**`（QML + view） | 触控适配核心：弹出层/菜单/下拉/滚动条的坐标换算、命中区域、手指与手写笔事件分离 |
| `src/framework/dockwindow/**` | 面板停靠在移动端的尺寸、拖拽与分隔条行为 |
| `src/framework/ui/**` | 缩放（UI scaling）、字体、对话框宿主、交互提供者 |
| `src/framework/audio/**`、`src/framework/midi/**` | Android 音频线程/缓冲、MIDI 端口、FluidSynth 配置 |
| `src/notation/**` | 谱面视图触控输入控制器、缩放与拖动、钢琴键盘面板、打击乐面板 |
| `src/appshell/**` | 启动流程、菜单栏、关于页（设备信息）、Splash（项目信息）、偏好设置页面 |
| `src/playback/**` | 混音器面板在窄屏下的布局与交互 |
| `share/locale/*.ts`（全语言） | 因新增/改写字符串与桩文案而重新同步（`lupdate`）；中文 `zh_CN` / `zh_TW` / `zh_HK` 另有翻译补全 |

> `share/locale/*.ts` 的大范围变更来自 `lupdate` 全量同步，属机械性改动；审阅移植逻辑时建议用
> `git diff ac9d3bc HEAD -- ':!share/locale'` 过滤。

## 同步上游新版本的建议流程

1. `git fetch upstream --tags`，选定目标标签（如 `v4.6.x`）。
2. 用 `git format-patch` 导出本仓库相对旧基线的补丁集。
3. 在目标标签的分支上按目录顺序重放补丁：先 `buildscripts/` 与 `CMakeLists.txt`，
   再 `src/framework/`（uicomponents → ui → dockwindow → audio/midi），最后 `src/notation/`、
   `src/appshell/`、`src/playback/`。
4. `share/locale/*.ts` 不要重放补丁，改为在新基线上重新执行 `lupdate` 并合并中文翻译。
5. 按 `docs/muses_go/ANDROID_BUILD.md` 重新构建并回归验证触控、手写笔、MIDI、保存、缩放。
