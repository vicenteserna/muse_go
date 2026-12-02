
include(GetUtilsFunctions) # library of CMake functions ("fn__" namespace)

# Print Qt version or fail the build if Qt (qmake) is not in PATH.
# Android 交叉编译:Android 版 qmake6 是 Linux ELF,不能在 Windows host 运行,
# 改用 QT_HOST_PATH 下的 host qmake6 进行版本检查。
if(ANDROID AND QT_HOST_PATH)
    set(_host_qmake_candidates
        "${QT_HOST_PATH}/bin/qmake6.exe"
        "${QT_HOST_PATH}/bin/qmake.exe"
        "${QT_HOST_PATH}/bin/qmake6"
        "${QT_HOST_PATH}/bin/qmake"
    )
    set(QMAKE "")
    foreach(_c ${_host_qmake_candidates})
        if(EXISTS "${_c}")
            set(QMAKE "${_c}")
            break()
        endif()
    endforeach()
    if(NOT QMAKE)
        message(FATAL_ERROR "Host qmake6 not found under QT_HOST_PATH=${QT_HOST_PATH}")
    endif()
    execute_process(COMMAND "${QMAKE}" --version TIMEOUT 5 RESULT_VARIABLE _ret)
    if(NOT _ret EQUAL 0)
        message(FATAL_ERROR "Host qmake6 (${QMAKE}) --version failed (ret=${_ret})")
    endif()
    message(STATUS "Using host qmake: ${QMAKE}")
    # 让 find_program(QT_QMAKE_EXECUTABLE qmake) 也用 host 版(后续 -query 调用)
    set(QT_QMAKE_EXECUTABLE "${QMAKE}" CACHE PATH "Host qmake for -query calls" FORCE)
else()
    fn__require_program(QMAKE Qt --version "https://musescore.org/en/handbook/developers-handbook/compilation" qmake6 qmake)
endif()

set(CMAKE_AUTOUIC ON)
set(CMAKE_AUTOMOC ON)
set(CMAKE_AUTORCC ON)

set(_components
    Core
    Gui
    Widgets
    Network
    Qml
    Quick
    QuickControls2
    QuickTemplates2
    ShaderTools
    Xml
    Svg
    OpenGL
    LinguistTools

    Core5Compat
)

# PrintSupport 在 Android Qt 不可用(无原生打印)
# QuickWidgets 在 Android Qt 6.7.3 中可用且必需:
#   EditStyle 对话框使用 QQuickWidget (而非 QQuickView + createWindowContainer)
#   将 QML 内容嵌入 QWidget 中渲染,避免 Android 窗口合成器对嵌套原生窗口的
#   渲染失败(黑框)、拖动抖动、符号渲染失败、关闭按钮被遮挡等问题。
if(NOT ANDROID)
    list(APPEND _components
        PrintSupport
    )
endif()

list(APPEND _components NetworkAuth)

list(APPEND _components
    QuickWidgets
)

if (NOT OS_IS_WASM)
    set(_components
        ${_components}
        Concurrent
    )
endif()

if (OS_IS_LIN)
    set(_components
        ${_components}
        DBus
    )
endif()

if (QT_ADD_STATEMACHINE)
    set(_components ${_components}
        # Note: only used in ExampleView class.
        # When that class is removed, don't forget to remove this dependency.
        StateMachine
    )
endif()

if (QT_ADD_WEBSOCKET)
    set(_components ${_components}
        WebSockets
    )
endif()

# LinguistTools 是 host 工具(lupdate/lrelease),Android Qt 安装中不包含
# 在 Android 交叉编译时跳过 LinguistTools 加载,
# 翻译文件(.qm) 由 CI 在 host 构建时预生成并打包到 APK assets
if(ANDROID)
    list(REMOVE_ITEM _components LinguistTools)
    set(MUE_RUN_LRELEASE OFF CACHE BOOL "Disable lrelease on Android (no host tools)" FORCE)
endif()

foreach(_component ${_components})
    find_package(Qt6${_component} REQUIRED)
    list(APPEND QT_LIBRARIES ${Qt6${_component}_LIBRARIES})
    list(APPEND QT_INCLUDES ${Qt6${_component}_INCLUDE_DIRS})
    add_definitions(${Qt6${_component}_DEFINITIONS})
endforeach()

include_directories(${QT_INCLUDES})

find_program(QT_QMAKE_EXECUTABLE qmake)
set(_qmake_vars
    QT_INSTALL_ARCHDATA
    QT_INSTALL_BINS
    QT_INSTALL_CONFIGURATION
    QT_INSTALL_DATA
    QT_INSTALL_DOCS
    QT_INSTALL_EXAMPLES
    QT_INSTALL_HEADERS
    QT_INSTALL_IMPORTS
    QT_INSTALL_LIBEXECS
    QT_INSTALL_LIBS
    QT_INSTALL_PLUGINS
    QT_INSTALL_PREFIX
    QT_INSTALL_QML
    QT_INSTALL_TESTS
    QT_INSTALL_TRANSLATIONS
)
foreach(_var ${_qmake_vars})
    execute_process(COMMAND ${QT_QMAKE_EXECUTABLE} "-query" ${_var}
        RESULT_VARIABLE _return_val
        OUTPUT_VARIABLE _out
        OUTPUT_STRIP_TRAILING_WHITESPACE
    )

    if(_return_val EQUAL 0)
        set(${_var} "${_out}")
    endif(_return_val EQUAL 0)
endforeach(_var)

#add_definitions(-DQT_DISABLE_DEPRECATED_BEFORE=0)
