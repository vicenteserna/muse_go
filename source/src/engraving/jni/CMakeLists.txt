# SPDX-License-Identifier: GPL-3.0-only
# MuseScore-Studio-CLA-applies
#
# MuseScore Studio
# Music Composition & Notation
#
# Copyright (C) 2026 MuseScore Limited
#
# libmusescore_jni.so - Android JNI 桥接层
# 封装 engraving 模块的 Score 加载、布局、渲染 API 供 Kotlin 调用
# 仅在 Android 平台构建(由 src/CMakeLists.txt 中的 if(ANDROID) 控制)

# 注意:上游 engraving 模块经 declare_module(engraving) + setup_module() 注册为单一 target "engraving"
# 内部 dom/rw/rendering/style/compat/infrastructure 子目录均编译进同一静态/共享库,
# 因此这里只需链接 "engraving" 一个 target 即可获得全部 engraving API
qt_add_library(musescore_jni SHARED
    engraving_jni.cpp
    score_handle.cpp
    score_handle.h
)

target_link_libraries(musescore_jni PRIVATE
    engraving            # 上游 engraving 模块(dom+rw+rendering+style+compat+infrastructure)
    muse_global          # 框架基础(muse::modularity::globalCtx、muse::io、muse::draw 等)
    muse_draw            # muse::draw::Painter / IPaintProvider
    Qt6::Core
    Qt6::Gui
    android              # Android NDK: AndroidBitmap_* / JNI
    log                  # Android NDK: __android_log_print
)

# Android STL 配置(c++_shared 是 Qt for Android 默认 STL)
set_target_properties(musescore_jni PROPERTIES
    ANDROID_STL "c++_shared"
    POSITION_INDEPENDENT_CODE ON
)

# 头文件搜索路径(engraving 模块自身已 PUBLIC 暴露 ${PROJECT_SOURCE_DIR}/src,
# 这里显式声明仅为可读性,实际可省略)
target_include_directories(musescore_jni PRIVATE
    ${CMAKE_SOURCE_DIR}/src
    ${CMAKE_SOURCE_DIR}/src/engraving
)
