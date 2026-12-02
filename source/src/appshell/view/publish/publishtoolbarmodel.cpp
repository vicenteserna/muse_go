/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * MuseScore Studio
 * Music Composition & Notation
 *
 * Copyright (C) 2021 MuseScore Limited
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3 as
 * published by the Free Software Foundation.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

#include "publishtoolbarmodel.h"

#include "uicomponents/view/toolbaritem.h"

#ifdef Q_OS_ANDROID
#include <android/log.h>
#define ALOGI(...) __android_log_print(ANDROID_LOG_INFO,  "MuseScore", __VA_ARGS__)
#define ALOGE(...) __android_log_print(ANDROID_LOG_ERROR, "MuseScore", __VA_ARGS__)
#else
#define ALOGI(...) (void)0
#define ALOGE(...) (void)0
#endif

using namespace mu::appshell;
using namespace muse::uicomponents;
using namespace muse::actions;

void PublishToolBarModel::load()
{
    ALOGI("PublishToolBarModel::load ENTER");
    AbstractToolBarModel::load();

    muse::actions::ActionCodeList itemsCodes = {
        "print",
        "file-publish",
        "file-share-audio",
        "file-export"
    };

    ToolBarItemList items;
    for (const ActionCode& code : itemsCodes) {
        ToolBarItem* item = makeItem(code);
        if (!item) {
            ALOGE("PublishToolBarModel: makeItem returned null for code='%s', skipping", code.c_str());
            continue;
        }
        ALOGI("PublishToolBarModel: makeItem ok for code='%s'", code.c_str());
        item->setShowTitle(true);

        items << item;
    }

    setItems(items);
    ALOGI("PublishToolBarModel::load EXIT, items count=%d", static_cast<int>(items.size()));
}
