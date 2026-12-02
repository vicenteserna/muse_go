# muses_go Android 构建指南

> Linux 上经过实机验证的 Qt/CMake/Ninja 编译步骤见
> [LINUX_ANDROID_BUILD.md](LINUX_ANDROID_BUILD.md)。

本文描述**出货 APK 的实际构建流程**：Qt for Android + CMake/Ninja 编译 `mscore` 主库，
绕过 `androiddeployqt`，再用 Gradle 打包。

> `android/` 目录下的 Kotlin + Compose 骨架与 `.github/workflows/android-build.yml`
> 属于早期 PoC，**不是**本流程的一部分，见文末「实验性 PoC 骨架」。

## 1. 环境要求

> **已验证组合**：下表的工具链组合已在本仓库上实测通过 —— CMake 配置成功，`ninja mscore`
> 744 个构建步骤全部完成，产出 `<build>/src/app/mscore`（ELF64 / ET_DYN / AArch64，
> Debug 配置约 920 MB，含调试信息；打包时会改名为 `libmscore_arm64-v8a.so`）。
> 参考耗时：8 核机器 `-j4~6` 约 1.5 小时，构建目录约 9 GB。

| 工具 | 版本（已验证） | 说明 |
|---|---|---|
| Windows | 10 / 11 | 脚本为 PowerShell；Linux/macOS 需自行翻译命令 |
| JDK | 17 (LTS) | Gradle 8.x 要求 |
| Android SDK | Platform 34 + Build-Tools 34 | |
| Android NDK | 26.3.11579264 | 需支持 C++20；低于 r25b 会编译失败 |
| CMake | 3.22.1（SDK 自带）及以上 | 与 SDK 内的 ninja 一同使用 |
| Qt for Android | 6.7.3 `android_arm64_v8a` | 与目标 ABI 对应 |
| Qt 宿主版本 | 6.7.3 `mingw_64` | 提供 `moc`/`rcc`/`lrelease` 等宿主工具 |
| Gradle | 8.7（由 gradle wrapper 提供） | |
| 目标设备 | Android 9+ (API 28)，`arm64-v8a` | MIDI 输入需 API 29+（AMidi） |

## 2. 准备环境变量

```powershell
Copy-Item scripts/android/env.example.ps1 scripts/android/env.ps1
# 按本机路径编辑 env.ps1，然后在每个新终端里加载：
. .\scripts\android\env.ps1
```

关键变量：

| 变量 | 含义 |
|---|---|
| `MUSES_GO_ROOT` | 仓库根（脚本自动推导） |
| `MUSES_GO_BUILD` | 构建目录，**必须在源码树之外** |
| `ANDROID_SDK_ROOT` / `ANDROID_NDK_HOME` | Android 工具链 |
| `QT_ANDROID_ROOT` / `QT_HOST_ROOT` | 目标与宿主 Qt |
| `MUSES_GO_ABI` / `MUSES_GO_PLATFORM` | 默认 `arm64-v8a` / `android-29` |
| `MUSES_GO_KEYSTORE` 等 | Release 签名，留空则不签名 |

> **为什么构建目录必须在源码树之外**：`androiddeployqt` 在源码根同时存在 `_install`
> 与 QML 依赖时会跳过所有 Qt QML 模块，产出缺少 Qt 库的 APK。Krita 的 CI 同样把
> workdir 放到源码树外（`KDECI_WORKDIR_PATH`）。

## 3. 编译原生库

```powershell
.\scripts\android\build-native.ps1 -Reconfigure   # 首次或改了 CMake 配置
.\scripts\android\build-native.ps1                # 日常增量编译
```

内部执行的 CMake 配置要点：

- 工具链用 Qt 的 `qt.toolchain.cmake`，并通过 `QT_CHAINLOAD_TOOLCHAIN_FILE`
  串联 NDK 的 `android.toolchain.cmake`；
- `-DANDROID_STL=c++_shared`：Qt 的 `.so` 通过 NEEDED 引用 `libc++_shared.so`；
- `-DMUSESCORE_BUILD_CONFIGURATION=android`：启用 Android 分支与桩模块
  （关闭 VST/audioplugins、云账户、MuseSounds、Learn、打印等）；
- 目标为 `mscore`，产物为 `<build>\src\app\mscore`（ELF 共享库）。

> **配置阶段需要联网**：上游 `src/framework/draw/cmake/SetupHarfBuzz.cmake` 会下载 harfbuzz
> 的构建脚本与源码到 `<build>/_deps/harfbuzz`。离线环境请预先把一份可用的 `_deps/harfbuzz`
> 放进构建目录，或使用系统 harfbuzz（见第 8 节故障排查）。

## 4. 打包 APK

```powershell
.\scripts\android\package-apk.ps1            # debug
.\scripts\android\package-apk.ps1 -Release   # release（需签名变量）
```

该脚本代替 `androiddeployqt` 完成以下 6 步，缺任何一步都会导致启动崩溃或功能缺失：

1. `mscore` → `libs/<abi>/libmscore_<abi>.so`；
2. `.so` 命名规范化并剔除未启用模块（Multimedia / SpatialAudio / Test 等，
   它们缺少 Java 侧实现，`JNI_OnLoad` 会失败）；
3. `libc++_shared.so` 必须**无 ABI 后缀**（SONAME 与 Qt 的 NEEDED 都是无后缀，
   而 QtLoader 的 `c++_shared` 条目也会拼成 `libc++_shared.so`）；
4. 同步 `assets/`（plugins、sound、templates、instruments）——CMake 装配到
   `<build>/assets/`，而 Gradle 只打包 `<build>/android-build/assets/`；
5. 同步 Java 源码（`android_qt/src`、`android/src`）、`AndroidManifest.xml`、`res/`，
   并替换 `%%INSERT_APP_LIB_NAME%%`、`%%INSERT_QT_LIBS%%`、`%%USE_LOCAL_QT_LIBS%%`
   等占位符；
6. `gradlew assembleDebug` / `assembleRelease`。

产物：`<build>\android-build\build\outputs\apk\<type>\android-build-<type>.apk`

## 5. 安装与验证

```powershell
.\scripts\android\deploy-debug.ps1
```

冒烟检查项：启动无崩溃 → 新建乐谱 → 音符输入（手指与手写笔）→ 双指缩放 →
菜单与弹窗点击命中 → 混音器与钢琴键盘 → 保存/另存 → 从文件管理器打开 `.mscz` →
OTG MIDI 键盘输入。

## 6. 翻译

```powershell
.\scripts\android\build-translations.ps1        # 中文（默认）
.\scripts\android\build-translations.ps1 -All   # 全部语言
```

`.qm` 输出到 `<build>\android-build\assets\locale\`。修改 `share/locale/*.ts`
后需重新执行（`package-apk.ps1` 默认会自动调用）。

## 7. Release 签名

签名材料**永不入库**。本地通过环境变量提供：

```powershell
$env:MUSES_GO_KEYSTORE      = "C:\keys\muses_go.jks"
$env:MUSES_GO_KEY_ALIAS     = "muses_go"
$env:MUSES_GO_KEYSTORE_PASS = "..."
$env:MUSES_GO_KEY_PASS      = "..."
```

CI 中改用仓库 Secrets（keystore 以 base64 形式存放，运行时解码到临时目录，任务结束即删除）。
未配置签名时 `-Release` 产出的 APK 未签名，需用 `apksigner` 手动签名后才能安装。

## 8. 故障排查

| 症状 | 原因与解决 |
|---|---|
| 配置阶段报 `Unknown CMake command "harfbuzz_Populate"`（`SetupHarfBuzz.cmake:53`） | 上游在配置阶段用 `file(DOWNLOAD)` 从 `raw.githubusercontent.com/musescore/muse_deps` 拉取 `harfbuzz.cmake`，且**未检查下载状态**。网络不可达或该 URL 返回 404 时会写出 0 字节文件，导致此错误。解决：把可用的 `_deps/harfbuzz`（含 `harfbuzz.cmake` 与源码，约 100 MB）拷入构建目录的 `_deps/` 下再重新配置；或改用系统 harfbuzz（`-DMUE_COMPILE_USE_SYSTEM_HARFBUZZ=ON`） |
| ninja 报 `loading 'build.ninja': 系统找不到指定的文件` | 上一次配置中途失败：`CMakeCache.txt` 已生成而 `build.ninja` 未生成。`build-native.ps1` 已对此判断并自动重新配置；手工构建时请加 `-Reconfigure` 或删除构建目录 |
| `AutoMoc subprocess error`：`The moc process failed to compile ...`，且 Output 为空 | 宿主 `moc.exe` 进程被意外终止（高并行下的资源争用/杀软干扰）。这是偶发问题，非源码错误：降低并行度（`-Jobs 4`）后重跑即可，ninja 会增量续做 |
| APK 缺少 Qt 库、QML 模块被跳过 | 构建目录位于源码树内 → 改到源码树之外 |
| 启动即崩溃，`NumberFormatException`（`QtLoader.useLocalQtLibs`） | `libs.xml` / Manifest 占位符未替换 → 重新执行 `package-apk.ps1`（步骤 4-5） |
| `JNI_OnLoad` 失败、找不到 Java 类 | 加载了缺少 Java 实现的 Qt 模块 → 确认排除列表生效 |
| `dlopen libc++_shared.so` 失败 | 该文件被加了 ABI 后缀 → 必须保持无后缀 |
| 运行时 `assets:/plugins` 为空、插件复制 0 个文件 | assets 未同步到 `android-build/assets/` |
| 编译报 `unknown option '-std=c++20'` | NDK 过旧 → 升级到 r25b 以上（推荐 26.3.x） |
| CMake 报 `Qt6 not found` | `QT_ANDROID_ROOT` 指向错误，或与 ABI 不匹配 |
| Android 12+ `ForegroundServiceStartNotAllowedException` | 已在启动服务处降级为 `startService`，若自行改动需保留该回退 |
| Windows 上 ninja 卡住、clang 进程僵死 | 已知 Windows 环境问题：降低并行度（`-Jobs 2`）后重试；必要时结束僵死的 `clang` 进程再继续增量编译 |

## 9. 实验性 PoC 骨架（非出货路线）

`android/` 下的 Kotlin + Compose 工程与 `src/engraving/jni/`、
`.github/workflows/android-build.yml` 来自项目早期的 PoC 阶段：目标是用原生 Android UI
承载 engraving 引擎。该路线**未完成**，且其 Gradle 构建脚本（`build.gradle.kts`）不完整，
CI 工作流当前无法成功构建。保留这些代码仅为记录设计探索过程，请勿据此期待可运行结果。

出货版本采用的是 Qt 全量移植路线，即本文第 3-5 节所述流程。
