/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-Studio-CLA-applies
 *
 * MuseScore
 * Music Composition & Notation
 *
 * Copyright (C) 2021 MuseScore BVBA and others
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
#include "recentfilescontrollerstub.h"

using namespace mu::project;
using namespace muse;

const RecentFilesList& RecentFilesControllerStub::recentFilesList() const
{
    return m_recentFiles;
}

async::Notification RecentFilesControllerStub::recentFilesListChanged() const
{
    return m_recentFilesListChanged;
}

void RecentFilesControllerStub::prependRecentFile(const RecentFile&)
{
}

void RecentFilesControllerStub::moveRecentFile(const io::path_t&, const RecentFile&)
{
}

void RecentFilesControllerStub::clearRecentFiles()
{
}

async::Promise<QPixmap> RecentFilesControllerStub::thumbnail(const io::path_t&) const
{
    return async::Promise<QPixmap>([](auto resolve, auto /*reject*/) {
        (void)resolve(QPixmap());
        return async::Promise<QPixmap>::Result::unchecked();
    }, async::Promise<QPixmap>::AsynchronyType::ProvidedByBody);
}
