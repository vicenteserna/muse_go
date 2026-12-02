# 安装并启动 muses_go（调试用）
#
# 前置：. .\scripts\android\env.ps1  且已执行 package-apk.ps1
# 用法：
#   .\scripts\android\deploy-debug.ps1
#   .\scripts\android\deploy-debug.ps1 -Release -WaitSeconds 15
#   .\scripts\android\deploy-debug.ps1 -Serial <设备序列号>   # 多设备时指定

param(
    [switch]$Release,
    [string]$Serial,
    [int]$WaitSeconds = 10
)

$ErrorActionPreference = 'Stop'

function Require-Env([string]$name) {
    $value = [Environment]::GetEnvironmentVariable($name)
    if ([string]::IsNullOrWhiteSpace($value)) {
        throw "环境变量 $name 未设置。请先执行： . .\scripts\android\env.ps1"
    }
    return $value
}

$build    = Require-Env 'MUSES_GO_BUILD'
$adb      = Require-Env 'MUSES_GO_ADB'
$package  = Require-Env 'MUSES_GO_PACKAGE'
$activity = Require-Env 'MUSES_GO_ACTIVITY'

$adbArgs = @()
if (-not [string]::IsNullOrWhiteSpace($Serial)) { $adbArgs += @('-s', $Serial) }

$buildType = if ($Release) { 'release' } else { 'debug' }
$apkPath = Join-Path $build "android-build\build\outputs\apk\$buildType\android-build-$buildType.apk"
if (-not (Test-Path $apkPath)) { throw "未找到 APK：$apkPath（请先运行 package-apk.ps1）" }

Write-Host '[1/4] 安装 APK' -ForegroundColor Cyan
& $adb @adbArgs install -r $apkPath
if ($LASTEXITCODE -ne 0) { throw "安装失败（exit $LASTEXITCODE）" }

Write-Host '[2/4] 停止旧进程并清空 logcat' -ForegroundColor Cyan
& $adb @adbArgs shell am force-stop $package
& $adb @adbArgs logcat -c

Write-Host '[3/4] 启动应用' -ForegroundColor Cyan
& $adb @adbArgs shell am start -n "$package/$activity"
if ($LASTEXITCODE -ne 0) { throw "启动失败（exit $LASTEXITCODE）" }

Write-Host "[4/4] 等待 $WaitSeconds 秒后抓取日志" -ForegroundColor Cyan
Start-Sleep -Seconds $WaitSeconds
& $adb @adbArgs logcat -d -s muses_go:V |
    Select-String -Pattern 'FATAL|ANR|Failed|Exception|Copied plugin' |
    Select-Object -First 50

Write-Host '完成。完整日志：adb logcat -d > logcat.txt' -ForegroundColor Green
