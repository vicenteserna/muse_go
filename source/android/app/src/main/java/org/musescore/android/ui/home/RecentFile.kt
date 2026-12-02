/*
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * muses_go - Android port of MuseScore Studio
 * https://github.com/musescore/MuseScore (upstream, GPL-3.0)
 *
 * Copyright (C) 2026 muses_go contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3 as
 * published by the Free Software Foundation.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
/**
 * RecentFile.kt - 最近文件数据模型
 *
 * 用于 [HomeScreen] 中 LazyColumn 列表项展示。每个 [RecentFile] 对应一份用户最近
 * 打开过的谱面文件(.mscz / .mscx / .musicxml 等),包含:
 *  - [uri]:文件 URI(SAF 或 Intent 透传),用于再次打开时传给 [ScoreViewModel.openScore]
 *  - [name]:文件名(含扩展名),用于卡片主标题展示
 *  - [lastModified]:最后修改时间戳(毫秒),用于卡片副标题展示
 *  - [title]:谱面标题(可选,从乐谱元数据读取),为空时回退到 [name]
 *
 * 当前为占位数据模型,后续接入真实文件系统 / 数据库时再扩展字段(如缩略图路径、
 * 总时长、调号、拍号等)。
 *
 * @see HomeScreen
 */
package org.musescore.android.ui.home

/**
 * 最近文件数据类。
 *
 * @property uri           文件 URI 字符串(通常为 `content://` 形式的 SAF URI)
 * @property name          文件名(含扩展名)
 * @property lastModified  最后修改时间(自 1970-01-01 UTC 起的毫秒数)
 * @property title         谱面标题(可选,空字符串表示未读取元数据)
 */
data class RecentFile(
    val uri: String,
    val name: String,
    val lastModified: Long,
    val title: String = "",
)
