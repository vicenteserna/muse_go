// SPDX-License-Identifier: GPL-3.0-only
// MuseScore-Studio-CLA-applies
//
// MuseScore Studio
// Music Composition & Notation
//
// Copyright (C) 2026 MuseScore Limited
//
// 本文件是 Android JNI 桥接层的一部分:
// 管理 Kotlin 句柄(jlong)与 C++ MasterScore* 的映射关系。
// 线程安全:所有公开方法均加锁。

#pragma once

#include <jni.h>

#include <mutex>
#include <unordered_map>

#include "engraving/dom/masterscore.h"

namespace mu::engraving::jni {

// Score 句柄注册表(单例)
// Kotlin 层通过 openScore 拿到一个 64 位句柄,
// 后续 getScoreTitle / renderToBitmap / closeScore 等都用此句柄定位 C++ MasterScore 对象。
class ScoreHandleRegistry
{
public:
    // 获取单例
    static ScoreHandleRegistry& instance();

    // 注册 Score,返回句柄(失败返回 0)
    // 注意:本注册表获得 score 的所有权,removeScore 时会 delete
    jlong registerScore(MasterScore* score);

    // 通过句柄获取 Score(失败返回 nullptr)
    MasterScore* findScore(jlong handle) const;

    // 注销并 delete Score,返回是否成功
    bool removeScore(jlong handle);

    // 清空所有(应用退出时调用)
    void clear();

private:
    ScoreHandleRegistry() = default;
    ScoreHandleRegistry(const ScoreHandleRegistry&) = delete;
    ScoreHandleRegistry& operator=(const ScoreHandleRegistry&) = delete;

    mutable std::mutex m_mutex;
    std::unordered_map<jlong, MasterScore*> m_scores;
    jlong m_nextHandle = 1; // 0 保留为"无效句柄"
};

} // namespace mu::engraving::jni
