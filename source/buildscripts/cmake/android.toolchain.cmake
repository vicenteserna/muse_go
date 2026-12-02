# SPDX-License-Identifier: GPL-3.0-only
# MuseScore-Studio-CLA-applies
#
# MuseScore Studio
# Music Composition & Notation
#
# Copyright (C) 2024 MuseScore Limited
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU General Public License version 3 as
# published by the Free Software Foundation.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU General Public License for more details.
#
# You should have received a copy of the GNU General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.

# the_platform: android
#
# MuseScore Android NDK 工具链文件(参考 Krita android-toolchain-krita.cmake)
#
# 用法:
#   cmake -DCMAKE_TOOLCHAIN_FILE=<此文件路径> \
#         -DANDROID_ABI=arm64-v8a \
#         -DANDROID_PLATFORM=android-29 \
#         -DCMAKE_BUILD_TYPE=Release \
#         <源码目录>
#
# 环境变量:
#   ANDROID_NDK_HOME 或 ANDROID_NDK_ROOT 必须指向 Android NDK r25+ 安装路径
#
# 支持的目标 ABI:
#   - arm64-v8a      (默认)
#   - armeabi-v7a
#   - x86_64
#
# 支持的构建主机:
#   - windows-x86_64
#   - linux-x86_64
#   - darwin-x86_64

# CMake 平台标记 —— 让 CMake 识别为交叉编译到 Android
# NOTE: API 29+ required for AMidi NDK API (MIDI input support)
set(CMAKE_SYSTEM_NAME Android)
set(CMAKE_SYSTEM_VERSION 29)

# 默认 ABI(可在命令行通过 -DANDROID_ABI=xxx 覆盖)
if(NOT DEFINED ANDROID_ABI)
    set(ANDROID_ABI "arm64-v8a" CACHE STRING "Android target ABI" FORCE)
endif()

# 目标平台 API 级别(对应 CMAKE_SYSTEM_VERSION)
if(NOT DEFINED ANDROID_PLATFORM)
    set(ANDROID_PLATFORM "android-${CMAKE_SYSTEM_VERSION}" CACHE STRING "Android target platform" FORCE)
endif()

# C++ STL 类型(c++_shared 兼容较好,且可与 Gradle 自动打包 libcpp_shared.so)
if(NOT DEFINED ANDROID_STL)
    set(ANDROID_STL "c++_shared" CACHE STRING "Android C++ STL" FORCE)
endif()

# 解析 NDK 路径:优先 ANDROID_NDK_HOME,回退 ANDROID_NDK_ROOT
if(DEFINED ENV{ANDROID_NDK_HOME})
    set(ANDROID_NDK_PATH "$ENV{ANDROID_NDK_HOME}")
elseif(DEFINED ENV{ANDROID_NDK_ROOT})
    set(ANDROID_NDK_PATH "$ENV{ANDROID_NDK_ROOT}")
else()
    message(FATAL_ERROR
        "未找到 Android NDK 路径。请设置环境变量 ANDROID_NDK_HOME 或 ANDROID_NDK_ROOT,"
        "指向 Android NDK r25+ 的安装目录。")
endif()

# 规范化路径(去除尾部分隔符)
get_filename_component(ANDROID_NDK_PATH "${ANDROID_NDK_PATH}" ABSOLUTE)

if(NOT EXISTS "${ANDROID_NDK_PATH}")
    message(FATAL_ERROR "Android NDK 路径不存在: ${ANDROID_NDK_PATH}")
endif()

message(STATUS "Android toolchain: ABI=${ANDROID_ABI}, API=${ANDROID_PLATFORM}")
message(STATUS "Android NDK path: ${ANDROID_NDK_PATH}")
message(STATUS "Android STL: ${ANDROID_STL}")

###########################################
# 构建主机(预构建工具链目录后缀)
###########################################
if(CMAKE_HOST_SYSTEM_NAME STREQUAL "Windows")
    set(ANDROID_HOST_TAG "windows-x86_64")
elseif(CMAKE_HOST_SYSTEM_NAME STREQUAL "Linux")
    set(ANDROID_HOST_TAG "linux-x86_64")
elseif(CMAKE_HOST_SYSTEM_NAME STREQUAL "Darwin")
    set(ANDROID_HOST_TAG "darwin-x86_64")
else()
    message(FATAL_ERROR "不支持的构建主机: ${CMAKE_HOST_SYSTEM_NAME}")
endif()

###########################################
# ABI 与 clang 前缀映射
###########################################
# NDK r22+ 起统一使用 llvm 工具链,clang 直接以 <abi-prefix>-clang 命名
if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(ANDROID_TOOLCHAIN_PREFIX "aarch64-linux-android")
elseif(ANDROID_ABI STREQUAL "armeabi-v7a")
    set(ANDROID_TOOLCHAIN_PREFIX "armv7a-linux-androideabi")
elseif(ANDROID_ABI STREQUAL "x86_64")
    set(ANDROID_TOOLCHAIN_PREFIX "x86_64-linux-android")
else()
    message(FATAL_ERROR "不支持的 ANDROID_ABI: ${ANDROID_ABI}"
        " (仅支持 arm64-v8a / armeabi-v7a / x86_64)")
endif()

###########################################
# 设置 C/C++ 编译器路径
###########################################
set(ANDROID_TOOLCHAIN_BIN "${ANDROID_NDK_PATH}/toolchains/llvm/prebuilt/${ANDROID_HOST_TAG}/bin")
set(ANDROID_CLANG_BASENAME "${ANDROID_TOOLCHAIN_PREFIX}${CMAKE_SYSTEM_VERSION}-clang")

set(CMAKE_C_COMPILER "${ANDROID_TOOLCHAIN_BIN}/${ANDROID_CLANG_BASENAME}" CACHE FILEPATH "C compiler" FORCE)
set(CMAKE_CXX_COMPILER "${ANDROID_TOOLCHAIN_BIN}/${ANDROID_CLANG_BASENAME}++" CACHE FILEPATH "C++ compiler" FORCE)

# 让 CMake 在 find_library / find_path 时只搜索 NDK 提供的 sysroot
set(CMAKE_SYSROOT "${ANDROID_NDK_PATH}/toolchains/llvm/prebuilt/${ANDROID_HOST_TAG}/sysroot" CACHE PATH "Android sysroot" FORCE)

# 关闭 CMake 自动探测宿主工具(避免误用宿主 ar/ranlib 等)
set(CMAKE_FIND_ROOT_PATH_MODE_PROGRAM NEVER)
set(CMAKE_FIND_ROOT_PATH_MODE_LIBRARY ONLY)
set(CMAKE_FIND_ROOT_PATH_MODE_INCLUDE ONLY)
set(CMAKE_FIND_ROOT_PATH_MODE_PACKAGE ONLY)

###########################################
# Android 平台通用编译选项
###########################################
# PIC:Android NDK 默认要求位置无关代码(用于 .so)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

# 隐藏未使用的符号(减小 .so 体积)
add_compile_options($<$<COMPILE_LANGUAGE:CXX>:-fvisibility=hidden>)
add_compile_options($<$<COMPILE_LANGUAGE:CXX>:-fvisibility-inlines-hidden>)

# 异常与 RTTI:MuseScore 依赖 RTTI(dynamic_cast),需开启
add_compile_options($<$<COMPILE_LANGUAGE:CXX>:-frtti>)
add_compile_options($<$<COMPILE_LANGUAGE:CXX>:-fexceptions>)

###########################################
# 标记:防止 CMake 重复尝试链接系统库
###########################################
set(ANDROID TRUE)
set(CMAKE_CROSSCOMPILING TRUE)
