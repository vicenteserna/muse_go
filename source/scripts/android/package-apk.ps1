# 打包 muses_go APK
#
# 前置：. .\scripts\android\env.ps1  且已执行 build-native.ps1
# 用法：
#   .\scripts\android\package-apk.ps1            # debug APK
#   .\scripts\android\package-apk.ps1 -Release   # release APK（需配置签名环境变量）
#
# 背景（务必阅读）：
#   本流程**绕过 androiddeployqt**。androiddeployqt 在源码树内存在 _install 与 QML 依赖时
#   会跳过全部 Qt QML 模块，产出缺少 Qt 库的 APK。绕过后，以下工作必须手工完成：
#     1) 把 CMake 产出的 mscore 复制成 libmscore_<abi>.so
#     2) 清理不需要的 Qt 模块 .so（缺少 Java 侧实现会导致 JNI_OnLoad 失败）
#     3) libc++_shared.so 必须保持**无 ABI 后缀**（其 SONAME 与 Qt 的 NEEDED 均为无后缀）
#     4) 手工同步 assets / Java 源码 / AndroidManifest.xml / res 到 gradle 工程目录
#     5) 替换 AndroidManifest.xml 与 res/values/libs.xml 中的 %%INSERT_*%% 占位符，
#        否则 QtLoader 会对空字符串 parseInt 抛 NumberFormatException 而启动崩溃

param(
    [switch]$Release,
    [switch]$SkipTranslations
)

$ErrorActionPreference = 'Stop'

function Require-Env([string]$name) {
    $value = [Environment]::GetEnvironmentVariable($name)
    if ([string]::IsNullOrWhiteSpace($value)) {
        throw "环境变量 $name 未设置。请先执行： . .\scripts\android\env.ps1"
    }
    return $value
}

$root  = Require-Env 'MUSES_GO_ROOT'
$build = Require-Env 'MUSES_GO_BUILD'
$abi   = Require-Env 'MUSES_GO_ABI'

$androidBuild = Join-Path $build 'android-build'
$jniLibs      = Join-Path $androidBuild "libs\$abi"
if (-not (Test-Path $androidBuild)) {
    throw "未找到 gradle 工程目录：$androidBuild（请先完整执行一次 CMake 构建）"
}

$buildType = if ($Release) { 'release' } else { 'debug' }
Write-Host "打包类型：$buildType / ABI：$abi" -ForegroundColor Cyan

# ---------------------------------------------------------------------------
# 1. 复制应用主库
# ---------------------------------------------------------------------------
Write-Host '[1/6] 复制 mscore -> libmscore_<abi>.so' -ForegroundColor Cyan
$src = Join-Path $build 'src\app\mscore'
if (-not (Test-Path $src)) { throw "未找到原生库：$src（请先运行 build-native.ps1）" }
New-Item -ItemType Directory -Force -Path $jniLibs | Out-Null
Copy-Item -LiteralPath $src -Destination (Join-Path $jniLibs "libmscore_$abi.so") -Force

# ---------------------------------------------------------------------------
# 2. 处理 .so 文件名与排除模块
# ---------------------------------------------------------------------------
# Qt 的 .so 具有带 ABI 后缀的 SONAME（如 libQt6Core_arm64-v8a.so），彼此之间也以带后缀的
# NEEDED 互相引用，因此**必须保留后缀文件名**。
# 唯一例外是 libc++_shared.so：它的 SONAME 无后缀，Qt 的 NEEDED 也是无后缀，
# 且 QtLoader 的 qt_libs 条目 "c++_shared" 会拼成 libc++_shared.so。
Write-Host '[2/6] 规范 .so 命名并剔除排除模块' -ForegroundColor Cyan

# 被排除的模块：本项目未启用，且缺少对应 Java 源码，加载时 JNI_OnLoad 会失败
$excludeSoPatterns = @(
    'Qt6Multimedia', 'Qt6MultimediaQuick', 'Qt6MultimediaWidgets',
    'Qt6SpatialAudio', 'Qt6Quick3DSpatialAudio', 'Qt6QuickTest', 'Qt6Test'
)
$excludeBundledSoPatterns = @(
    'qml_QtMultimedia', 'qml_QtQuick3D_SpatialAudio',
    'quickmultimediaplugin', 'quick3dspatialaudioplugin',
    'quicktestplugin', 'quickcontrolstestutilsprivateplugin'
)

# 2.1 若上一次运行把文件改成了无后缀，先恢复为带后缀（幂等）
Get-ChildItem -LiteralPath $jniLibs -Filter '*.so' -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch "_$([regex]::Escape($abi))\.so$" -and $_.Name -ne 'libc++_shared.so' } |
    ForEach-Object {
        Move-Item -LiteralPath $_.FullName -Destination (Join-Path $jniLibs "$($_.BaseName)_$abi.so") -Force
    }

# 2.2 删除排除模块
$deleted = 0
foreach ($soFile in Get-ChildItem -LiteralPath $jniLibs -Filter "*_$abi.so" -ErrorAction SilentlyContinue) {
    $baseName = $soFile.BaseName -replace "_$([regex]::Escape($abi))$", '' -replace '^lib', ''
    foreach ($pattern in ($excludeSoPatterns + $excludeBundledSoPatterns)) {
        if ($baseName -match $pattern) {
            Remove-Item -LiteralPath $soFile.FullName -Force
            $deleted++
            break
        }
    }
}
Write-Host "  已删除 $deleted 个排除模块 .so"

# 2.3 libc++_shared.so 改回无后缀（必要），缺失时从 NDK 兜底复制
$cppSharedSuffixed = Join-Path $jniLibs "libc++_shared_$abi.so"
$cppShared         = Join-Path $jniLibs 'libc++_shared.so'
if (Test-Path $cppSharedSuffixed) {
    Move-Item -LiteralPath $cppSharedSuffixed -Destination $cppShared -Force
    Write-Host '  libc++_shared 已改为无后缀'
} elseif (-not (Test-Path $cppShared)) {
    $ndk = Require-Env 'ANDROID_NDK_HOME'
    $arch = switch ($abi) {
        'arm64-v8a'   { 'aarch64-linux-android' }
        'armeabi-v7a' { 'arm-linux-androideabi' }
        'x86_64'      { 'x86_64-linux-android' }
        default       { throw "未知 ABI：$abi" }
    }
    $ndkCppShared = Join-Path $ndk "toolchains\llvm\prebuilt\windows-x86_64\sysroot\usr\lib\$arch\libc++_shared.so"
    if (Test-Path $ndkCppShared) {
        Copy-Item -LiteralPath $ndkCppShared -Destination $cppShared -Force
        Write-Host '  已从 NDK 复制 libc++_shared.so（兜底）'
    } else {
        throw "缺少 libc++_shared.so，且 NDK 中未找到：$ndkCppShared"
    }
}

# ---------------------------------------------------------------------------
# 3. 同步 assets
# ---------------------------------------------------------------------------
# CMake 把资源装配到 <build>/assets/，但 gradle 只打包 <build>/android-build/assets/。
# 不同步的话运行时 assets:/plugins 为空，copyBuiltinPluginsToUserData() 会复制 0 个文件。
Write-Host '[3/6] 同步 assets（plugins / sound / templates / instruments）' -ForegroundColor Cyan
$assetsSrc = Join-Path $build 'assets'
$assetsDst = Join-Path $androidBuild 'assets'
foreach ($dir in @('plugins', 'sound', 'templates', 'instruments')) {
    $from = Join-Path $assetsSrc $dir
    $to   = Join-Path $assetsDst $dir
    if (Test-Path $from) {
        if (Test-Path $to) { Remove-Item -LiteralPath $to -Recurse -Force }
        Copy-Item -LiteralPath $from -Destination $to -Recurse -Force
        Write-Host ("  {0}/ 已同步（{1} 个文件）" -f $dir, (Get-ChildItem -LiteralPath $to -Recurse -File).Count)
    } else {
        Write-Warning "  资源目录缺失：$from"
    }
}

# ---------------------------------------------------------------------------
# 4. 同步 Java 源码、AndroidManifest.xml、res
# ---------------------------------------------------------------------------
Write-Host '[4/6] 同步 Java 源码 / Manifest / res' -ForegroundColor Cyan

# 4.1 Java：android_qt/src（Qt Activity、MIDI 打开器）与 android/src
foreach ($javaSrcDir in @((Join-Path $root 'android_qt\src'), (Join-Path $root 'android\src'))) {
    if (-not (Test-Path $javaSrcDir)) { continue }
    Get-ChildItem -Path $javaSrcDir -Recurse -Filter *.java | ForEach-Object {
        $rel = $_.FullName.Substring($javaSrcDir.Length)
        $dst = Join-Path (Join-Path $androidBuild 'src') $rel
        New-Item -ItemType Directory -Force -Path (Split-Path $dst -Parent) | Out-Null
        Copy-Item -LiteralPath $_.FullName -Destination $dst -Force
        Write-Host "  Java: $rel"
    }
}

# 4.2 AndroidManifest.xml：替换 androiddeployqt 本应替换的占位符
#     未替换时 QtLoader.useLocalQtLibs 会 parseInt("") 抛 NumberFormatException（启动崩溃）
$manifestSrc = Join-Path $root 'android_qt\AndroidManifest.xml'
$manifestDst = Join-Path $androidBuild 'AndroidManifest.xml'
$manifest = Get-Content -LiteralPath $manifestSrc -Raw -Encoding UTF8
$manifest = $manifest -replace '-- %%INSERT_APP_LIB_NAME%% --', 'mscore'
$manifest = $manifest -replace '-- %%INSERT_APP_ARGUMENTS%% --', ''
# 用 .NET API 写入，避免 Set-Content 引入 BOM 与换行差异
[System.IO.File]::WriteAllText($manifestDst, $manifest, [System.Text.UTF8Encoding]::new($false))
Write-Host '  AndroidManifest.xml 已同步（占位符已替换）'

# 4.3 res/（图标、libs.xml、qtprovider_paths.xml）
$resSrc = Join-Path $root 'android_qt\res'
$resDst = Join-Path $androidBuild 'res'
if (Test-Path $resSrc) {
    Get-ChildItem -Path $resSrc -Recurse -File | ForEach-Object {
        $rel = $_.FullName.Substring($resSrc.Length)
        $dst = Join-Path $resDst $rel
        New-Item -ItemType Directory -Force -Path (Split-Path $dst -Parent) | Out-Null
        Copy-Item -LiteralPath $_.FullName -Destination $dst -Force
    }
    Write-Host '  res/ 已同步'
}

# ---------------------------------------------------------------------------
# 5. 生成 res/values/libs.xml
# ---------------------------------------------------------------------------
# 必须在 res/ 同步之后执行，否则会被占位符版本覆盖回去。
# QtLoader 会为 qt_libs / bundled_libs 的每个条目拼出 lib<name>.so 并加载。
Write-Host '[5/6] 生成 res/values/libs.xml' -ForegroundColor Cyan
$libsXmlPath = Join-Path $resDst 'values\libs.xml'
if (-not (Test-Path $libsXmlPath)) { throw "未找到 libs.xml：$libsXmlPath" }

function Test-Excluded([string]$name, [string[]]$patterns) {
    foreach ($p in $patterns) { if ($name -match $p) { return $true } }
    return $false
}

$qtLibs = @()
$extraLibs = @()
foreach ($soPath in [System.IO.Directory]::GetFiles($jniLibs, '*.so')) {
    $libName = [System.IO.Path]::GetFileNameWithoutExtension($soPath) -replace '^lib', ''
    if ($libName -match '^Qt6' -or $libName -match '^c\+\+_shared') {
        if (-not (Test-Excluded $libName $excludeSoPatterns)) { $qtLibs += $libName }
    } elseif ($libName -match '^mscore') {
        # 应用主库，由 android.app.lib_name 加载，不放进 qt_libs
    } elseif (-not (Test-Excluded $libName ($excludeSoPatterns + $excludeBundledSoPatterns))) {
        $extraLibs += $libName
    }
}

$indent = "`n        "
$qtLibsXml    = ($qtLibs    | ForEach-Object { "<item>$abi;$_</item>" }) -join $indent
$extraLibsXml = ($extraLibs | ForEach-Object { "<item>$abi;$_</item>" }) -join $indent
# load_local_libs 使用带后缀名称，以匹配磁盘上的实际文件名
$localLibsXml = @(
    "<item>$abi;plugins_platforms_qtforandroid_$abi</item>",
    "<item>$abi;plugins_imageformats_qjpeg_$abi</item>",
    "<item>$abi;Qt6Quick_$abi</item>",
    "<item>$abi;Qt6Qml_$abi</item>",
    "<item>$abi;Qt6Network_$abi</item>"
) -join $indent

$libsXml = [System.IO.File]::ReadAllText($libsXmlPath)
$libsXml = $libsXml.Replace('<!-- %%INSERT_EXTRA_LIBS%% -->', $extraLibsXml)
$libsXml = $libsXml.Replace('<!-- %%INSERT_QT_LIBS%% -->', $qtLibsXml)
$libsXml = $libsXml.Replace('<!-- %%INSERT_LOCAL_LIBS%% -->', $localLibsXml)
$libsXml = $libsXml.Replace('<!-- %%INSERT_INIT_CLASSES%% -->', '')
$libsXml = $libsXml.Replace('<!-- %%USE_LOCAL_QT_LIBS%% -->', '1')
$libsXml = $libsXml.Replace('<!-- %%BUNDLE_LOCAL_QT_LIBS%% -->', '1')
$libsXml = $libsXml.Replace('<!-- %%SYSTEM_LIBS_PREFIX%% -->', '')
[System.IO.File]::WriteAllText($libsXmlPath, $libsXml, [System.Text.UTF8Encoding]::new($false))
Write-Host ("  libs.xml 已生成（qt_libs {0} 项，extra_libs {1} 项）" -f $qtLibs.Count, $extraLibs.Count)

# 翻译文件（.qm）
if (-not $SkipTranslations) {
    & (Join-Path $PSScriptRoot 'build-translations.ps1')
}

# ---------------------------------------------------------------------------
# 6. Gradle 打包
# ---------------------------------------------------------------------------
Write-Host '[6/6] Gradle 打包' -ForegroundColor Cyan
$gradleTask = if ($Release) { 'assembleRelease' } else { 'assembleDebug' }
Push-Location $androidBuild
try {
    & .\gradlew.bat $gradleTask
    if ($LASTEXITCODE -ne 0) { throw "Gradle 打包失败（exit $LASTEXITCODE）" }
} finally {
    Pop-Location
}

$apkName = "android-build-$buildType.apk"
$apkPath = Join-Path $androidBuild "build\outputs\apk\$buildType\$apkName"
if (-not (Test-Path $apkPath)) { throw "未找到 APK：$apkPath" }
$apk = Get-Item $apkPath
Write-Host ("完成：{0}（{1:N1} MB）" -f $apkPath, ($apk.Length / 1MB)) -ForegroundColor Green

if ($Release -and [string]::IsNullOrWhiteSpace($env:MUSES_GO_KEYSTORE)) {
    Write-Warning 'MUSES_GO_KEYSTORE 未设置：release APK 未签名，无法安装。请配置签名后重新打包，或使用 apksigner 手动签名。'
}
