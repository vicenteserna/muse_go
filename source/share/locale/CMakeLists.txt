# SPDX-License-Identifier: GPL-3.0-only
# MuseScore-Studio-CLA-applies
#
# MuseScore Studio
# Music Composition & Notation
#
# Copyright (C) 2021 MuseScore Limited and others
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU General Public License version 3
# as published by the Free Software Foundation.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU General Public License for more details.
#
# You should have received a copy of the GNU General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.

file(GLOB TS_FILES CONFIGURE_DEPENDS ${CMAKE_CURRENT_LIST_DIR}/*.ts)

if (MUE_RUN_LRELEASE)
    add_custom_target(translations ALL
        COMMENT "Generating .qm files" VERBATIM
    )

    qt_add_lrelease(translations TS_FILES ${TS_FILES} NO_GLOBAL_TARGET QM_FILES_OUTPUT_VARIABLE QM_FILES)
elseif(ANDROID AND QT_HOST_PATH)
    # Android 交叉编译时,Qt 安装中不包含 LinguistTools CMake API,
    # 但 host Qt 安装通常包含 lrelease 可执行文件。
    # 我们在 build 目录构造一个临时 .pro 项目,让 lrelease 把 .qm 生成在 build 目录(避免污染源码目录)。
    set(_host_lrelease_candidates
        "${QT_HOST_PATH}/bin/lrelease-qt6.exe"
        "${QT_HOST_PATH}/bin/lrelease.exe"
        "${QT_HOST_PATH}/bin/lrelease-qt6"
        "${QT_HOST_PATH}/bin/lrelease"
    )
    set(_host_lrelease "")
    foreach(_c ${_host_lrelease_candidates})
        if(EXISTS "${_c}")
            set(_host_lrelease "${_c}")
            break()
        endif()
    endforeach()

    if(_host_lrelease)
        # build 目录下的 locale 子目录,用于生成 .qm 文件
        # 注意:不要在 qm_build 中放置需要持久化的文件,该目录会在 build 后被删除
        set(_qm_build_dir "${CMAKE_CURRENT_BINARY_DIR}/qm_build")
        file(MAKE_DIRECTORY "${_qm_build_dir}")

        # 复制 .ts 文件到 build 目录,使 .qm 与 .ts 在同目录生成
        set(_copy_ts_commands "")
        set(_ts_files_in_build "")
        foreach(_ts ${TS_FILES})
            get_filename_component(_ts_name ${_ts} NAME)
            list(APPEND _copy_ts_commands
                COMMAND ${CMAKE_COMMAND} -E copy_if_different "${_ts}" "${_qm_build_dir}/${_ts_name}")
            list(APPEND _ts_files_in_build "${_qm_build_dir}/${_ts_name}")
        endforeach()

        # 最终 .qm 输出目录
        set(_qm_output_dir "${CMAKE_CURRENT_BINARY_DIR}/qm")
        file(MAKE_DIRECTORY "${_qm_output_dir}")

        set(QM_FILES "")
        foreach(_ts ${TS_FILES})
            get_filename_component(_ts_name ${_ts} NAME_WLE)
            list(APPEND QM_FILES "${_qm_output_dir}/${_ts_name}.qm")
        endforeach()

        # 直接传 .ts 文件给 lrelease,不再依赖会被删除的 translations.pro
        # .qm 文件会生成在与 .ts 相同的目录(qm_build),随后复制到 qm_output_dir
        add_custom_target(translations ALL
            ${_copy_ts_commands}
            COMMAND "${_host_lrelease}" ${_ts_files_in_build}
            COMMAND ${CMAKE_COMMAND} -E copy_directory "${_qm_build_dir}" "${_qm_output_dir}"
            COMMAND ${CMAKE_COMMAND} -E remove_directory "${_qm_build_dir}"
            COMMENT "Generating .qm files using host lrelease: ${_host_lrelease}"
            VERBATIM
        )
    else()
        message(WARNING "Host lrelease not found under QT_HOST_PATH=${QT_HOST_PATH}, .qm files will not be generated for Android.")
    endif()
endif()

# Android 不使用 install 规则(androiddeployqt 负责 assets 打包)
if(NOT ANDROID)
    install(FILES
        ${CMAKE_CURRENT_LIST_DIR}/languages.json
        ${QM_FILES}
        DESTINATION ${Mscore_SHARE_NAME}${Mscore_INSTALL_NAME}locale
    )

    install(DIRECTORY ${QT_INSTALL_PREFIX}/translations/
        DESTINATION ${Mscore_SHARE_NAME}${Mscore_INSTALL_NAME}locale
        FILES_MATCHING
        REGEX "qt_.*\\.qm"
        REGEX "qt_help_.*\\.qm" EXCLUDE
        REGEX "qtbase_.*\\.qm"
        REGEX "qt*_en\\.qm" EXCLUDE)
endif()
