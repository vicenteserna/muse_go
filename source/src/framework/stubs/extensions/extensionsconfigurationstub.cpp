/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-CLA-applies
 *
 * MuseScore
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
#include "extensionsconfigurationstub.h"

using namespace muse;
using namespace muse::extensions;

io::path_t ExtensionsConfigurationStub::defaultPath() const
{
    return io::path_t();
}

io::path_t ExtensionsConfigurationStub::userPath() const
{
    return io::path_t();
}

Ret ExtensionsConfigurationStub::setManifestConfigs(const std::map<Uri, Manifest::Config>&)
{
    return Ret();
}

std::map<Uri, Manifest::Config> ExtensionsConfigurationStub::manifestConfigs() const
{
    return {};
}

io::path_t ExtensionsConfigurationStub::pluginsDefaultPath() const
{
    return io::path_t();
}

io::path_t ExtensionsConfigurationStub::pluginsUserPath() const
{
    return io::path_t();
}

void ExtensionsConfigurationStub::setUserPluginsPath(const io::path_t&)
{
}

async::Channel<io::path_t> ExtensionsConfigurationStub::pluginsUserPathChanged() const
{
    static async::Channel<io::path_t> stub;
    return stub;
}
