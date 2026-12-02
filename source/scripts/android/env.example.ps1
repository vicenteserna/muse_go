# muses_go 构建环境变量模板
# 用法：复制为 env.ps1（已被 .gitignore 忽略），按本机实际路径修改，然后在每个新终端中 dot-source：
#   Copy-Item scripts/android/env.example.ps1 scripts/android/env.ps1
#   . .\scripts\android\env.ps1
#
# 注意：env.ps1 可能包含签名口令，切勿提交到仓库。

# ---- 源码与构建目录 ----
# 仓库根目录（本文件位于 <repo>/scripts/android/）
$env:MUSES_GO_ROOT = (Resolve-Path "$PSScriptRoot\..\..").Path

# 构建目录：必须位于源码树之外！
# 原因：androiddeployqt 在源码树内同时存在 _install 与 QML 依赖时会跳过所有 Qt QML 模块，
# 导致生成的 APK 缺少 Qt 库（Krita CI 同样把 workdir 放在源码树外，见 KDECI_WORKDIR_PATH）。
$env:MUSES_GO_BUILD = "C:\ms-build\build.android"

# ---- Android 工具链 ----
$env:ANDROID_SDK_ROOT = "C:\Android\Sdk"
$env:ANDROID_NDK_HOME = "$env:ANDROID_SDK_ROOT\ndk\26.3.11579264"
$env:MUSES_GO_CMAKE  = "$env:ANDROID_SDK_ROOT\cmake\3.22.1\bin\cmake.exe"
$env:MUSES_GO_NINJA  = "$env:ANDROID_SDK_ROOT\cmake\3.22.1\bin\ninja.exe"
$env:MUSES_GO_ADB    = "$env:ANDROID_SDK_ROOT\platform-tools\adb.exe"

# ---- Qt 6 ----
# Android 目标平台的 Qt（与 ABI 对应）与宿主 Qt（提供 moc/rcc/lrelease 等工具）
$env:QT_ANDROID_ROOT = "C:\Qt\6.7.3\android_arm64_v8a"
$env:QT_HOST_ROOT    = "C:\Qt\6.7.3\mingw_64"

# ---- 目标配置 ----
$env:MUSES_GO_ABI      = "arm64-v8a"
$env:MUSES_GO_PLATFORM = "android-29"    # AMidi 需要 API 29+
$env:MUSES_GO_PACKAGE  = "com.hodtech.muses_go"
$env:MUSES_GO_ACTIVITY = "org.musescore.android.MuseScoreQtActivity"

# ---- Release 签名（可选）----
# 密钥库文件与口令绝不入库；CI 中请改用 GitHub Secrets 注入。
$env:MUSES_GO_KEYSTORE      = ""
$env:MUSES_GO_KEY_ALIAS     = ""
$env:MUSES_GO_KEYSTORE_PASS = ""
$env:MUSES_GO_KEY_PASS      = ""

Write-Host "muses_go 环境已加载：" -ForegroundColor Cyan
Write-Host "  ROOT  = $env:MUSES_GO_ROOT"
Write-Host "  BUILD = $env:MUSES_GO_BUILD"
Write-Host "  ABI   = $env:MUSES_GO_ABI"
