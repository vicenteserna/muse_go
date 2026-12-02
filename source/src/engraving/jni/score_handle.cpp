// SPDX-License-Identifier: GPL-3.0-only
// MuseScore-Studio-CLA-applies
//
// MuseScore Studio
// Music Composition & Notation
//
// Copyright (C) 2026 MuseScore Limited
//
// ScoreHandleRegistry 实现:见 score_handle.h

#include "score_handle.h"

using namespace mu::engraving;
using namespace mu::engraving::jni;

ScoreHandleRegistry& ScoreHandleRegistry::instance()
{
    // C++11 magic statics 线程安全
    static ScoreHandleRegistry registry;
    return registry;
}

jlong ScoreHandleRegistry::registerScore(MasterScore* score)
{
    if (!score) {
        return 0;
    }

    std::lock_guard<std::mutex> lock(m_mutex);
    jlong handle = m_nextHandle++;
    m_scores[handle] = score;
    return handle;
}

MasterScore* ScoreHandleRegistry::findScore(jlong handle) const
{
    if (handle == 0) {
        return nullptr;
    }

    std::lock_guard<std::mutex> lock(m_mutex);
    auto it = m_scores.find(handle);
    if (it == m_scores.end()) {
        return nullptr;
    }
    return it->second;
}

bool ScoreHandleRegistry::removeScore(jlong handle)
{
    if (handle == 0) {
        return false;
    }

    MasterScore* score = nullptr;
    {
        std::lock_guard<std::mutex> lock(m_mutex);
        auto it = m_scores.find(handle);
        if (it == m_scores.end()) {
            return false;
        }
        score = it->second;
        m_scores.erase(it);
    }

    // 在锁外 delete 避免析构链路里再次回调注册表造成死锁
    delete score;
    return true;
}

void ScoreHandleRegistry::clear()
{
    std::unordered_map<jlong, MasterScore*> snapshot;
    {
        std::lock_guard<std::mutex> lock(m_mutex);
        snapshot.swap(m_scores);
    }

    for (auto& kv : snapshot) {
        delete kv.second;
    }
}
