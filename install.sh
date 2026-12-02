#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ADB="${ADB:-$ROOT/toolchain/Android/Sdk/platform-tools/adb}"
APK="$ROOT/dist/muses_go-4.7.7-debug.apk"
WAIT_FOR_DEVICE_SECONDS="${MUSES_GO_ADB_TIMEOUT:-60}"

if [[ ! -x "$ADB" ]]; then
    echo "No se encuentra ADB dentro de toolchain/Android/Sdk/platform-tools." >&2
    exit 1
fi
if [[ ! -s "$APK" ]]; then
    echo "No se encuentra el APK. Ejecuta primero ./build.sh --clean." >&2
    exit 1
fi

"$ADB" start-server
if ! timeout "$WAIT_FOR_DEVICE_SECONDS" "$ADB" wait-for-device; then
    echo "No hay un dispositivo ADB disponible/autorizado. Conecta el dispositivo, autoriza la depuración USB y vuelve a ejecutar." >&2
    exit 1
fi
"$ADB" install -r "$APK"
"$ADB" shell am force-stop com.hodtech.muses_go
"$ADB" shell monkey -p com.hodtech.muses_go 1
