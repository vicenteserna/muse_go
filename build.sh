#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRC="$ROOT/source"
BUILD="${MUSES_GO_BUILD_DIR:-$ROOT/build/linux-android-arm64}"
QT="$ROOT/toolchain/Qt/6.7.3"
QT_ANDROID="$QT/android_arm64_v8a"
QT_HOST="$QT/gcc_64"
SDK="$ROOT/toolchain/Android/Sdk"
NDK="$SDK/ndk/26.3.11579264"
OPENSSL="$ROOT/toolchain/android_openssl"
JAVA_HOME="$ROOT/toolchain/jdk"
CMAKE="$ROOT/toolchain/CMake/bin/cmake"
NINJA="$SDK/cmake/3.22.1/bin/ninja"
JOBS="${MUSES_GO_BUILD_JOBS:-4}"

if [[ "${1:-}" == "--clean" ]]; then
    rm -rf "$BUILD"
elif [[ $# -gt 0 ]]; then
    echo "Uso: $0 [--clean]" >&2
    exit 2
fi

for path in "$SRC/CMakeLists.txt" "$QT_ANDROID/lib/cmake/Qt6/qt.toolchain.cmake" \
            "$QT_HOST/bin" "$NDK/build/cmake/android.toolchain.cmake" \
            "$SDK/platforms/android-34" "$JAVA_HOME/bin/java" "$CMAKE" "$NINJA" \
            "$OPENSSL/ssl_3/arm64-v8a"; do
    if [[ ! -e "$path" ]]; then
        echo "Falta un componente del paquete: $path" >&2
        exit 1
    fi
done

export JAVA_HOME
export ANDROID_SDK_ROOT="$SDK"
export ANDROID_HOME="$SDK"
export ANDROID_NDK_ROOT="$NDK"
CMAKE_DIR="$(dirname "$CMAKE")"
export PATH="$JAVA_HOME/bin:$SDK/platform-tools:$CMAKE_DIR:$PATH"
export GRADLE_USER_HOME="$ROOT/.gradle-user-home"

# Evita descargar HarfBuzz al configurar; MNX usa la copia versionada incluida aquí.
mkdir -p "$BUILD/_deps"
rsync -a "$ROOT/dependency-cache/_deps/harfbuzz/" "$BUILD/_deps/harfbuzz/"

"$CMAKE" -S "$SRC" -B "$BUILD" -G Ninja \
    -DCMAKE_MAKE_PROGRAM="$NINJA" \
    -DCMAKE_TOOLCHAIN_FILE="$QT_ANDROID/lib/cmake/Qt6/qt.toolchain.cmake" \
    -DQT_CHAINLOAD_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
    -DQT_HOST_PATH="$QT_HOST" \
    -DQt6QmlImportScanner_DIR="$QT_HOST/lib/cmake/Qt6QmlImportScanner" \
    -DANDROID_SDK_ROOT="$SDK" \
    -DANDROID_NDK_ROOT="$NDK" \
    -DANDROID_ABI=arm64-v8a \
    -DANDROID_PLATFORM=android-29 \
    -DANDROID_STL=c++_shared \
    -DQT_ANDROID_ABIS=arm64-v8a \
    -DMUSES_GO_ANDROID_OPENSSL_ROOT="$OPENSSL" \
    -DMUSESCORE_BUILD_CONFIGURATION=android \
    -DCMAKE_BUILD_TYPE=Debug \
    -DBUILD_TESTING=OFF \
    -DSKIP_INSTALL_LIBRARIES=ON \
    -DCMAKE_AUTORCC_OPTIONS=--no-zstd \
    -DFETCHCONTENT_SOURCE_DIR_MNXDOM="$ROOT/dependency-cache/_deps/mnxdom-src" \
    -DFETCHCONTENT_SOURCE_DIR_NLOHMANN_JSON="$ROOT/dependency-cache/_deps/nlohmann_json-src" \
    -DFETCHCONTENT_SOURCE_DIR_JSON_SCHEMA_VALIDATOR="$ROOT/dependency-cache/_deps/json_schema_validator-src"

"$CMAKE" --build "$BUILD" --target apk --parallel "$JOBS"

APK="$BUILD/src/app/android-build/build/outputs/apk/debug/android-build-debug.apk"
if [[ ! -s "$APK" ]]; then
    echo "La compilación terminó sin producir el APK esperado: $APK" >&2
    exit 1
fi
mkdir -p "$ROOT/dist"
cp "$APK" "$ROOT/dist/muses_go-4.7.7-debug.apk"
echo "APK generado: $ROOT/dist/muses_go-4.7.7-debug.apk"
