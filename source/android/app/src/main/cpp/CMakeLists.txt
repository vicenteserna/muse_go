# SPDX-License-Identifier: GPL-3.0-only
# MuseScore Android - Skeleton APK 阶段 CMake 配置
#
# 仅编译最小 stub JNI 库 (libmusescore_jni.so):
#  - target 名 "musescore_jni" 对应 Kotlin EngravingBridge 中 System.loadLibrary("musescore_jni")
#  - 不依赖 Qt6 / muse 框架 / 上游 engraving C++ 源码
#  - 完整 native 接入时改用 ../../CMakeLists.txt (顶层)即可

cmake_minimum_required(VERSION 3.22.1)

project(musescore_jni LANGUAGES CXX)

# C++17 标准 (与上游 muse 框架一致,后续接入完整代码时不需调整)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# 位置无关代码 (shared library 必需)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

# Android STL: c++_shared (与上游 Qt for Android 一致)
# 通过 Gradle android.ndk.buildStandaloneLibrary / packaging.jniLibs 自动处理 libc++_shared.so

add_library(musescore_jni SHARED
    engraving_jni_stub.cpp
)

# 链接 Android NDK 提供的库
find_library(log-lib log)
target_link_libraries(musescore_jni
    PRIVATE
        ${log-lib}
        android
)

# 抑制 NDK 警告 (stub 阶段未使用 STL 但 c++_shared 仍需被链接以便后续扩展)
target_compile_options(musescore_jni PRIVATE
    -Wall
    -Wextra
    -Wno-unused-parameter
)
