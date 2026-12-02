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
#ifndef MUSE_EXTENSIONS_EXTENSIONSCONFIGURATIONSTUB_H
#define MUSE_EXTENSIONS_EXTENSIONSCONFIGURATIONSTUB_H

#include "extensions/iextensionsconfiguration.h"

namespace muse::extensions {
class ExtensionsConfigurationStub : public IExtensionsConfiguration
{
public:
    io::path_t defaultPath() const override;
    io::path_t userPath() const override;

    Ret setManifestConfigs(const std::map<Uri, Manifest::Config>& configs) override;
    std::map<Uri, Manifest::Config> manifestConfigs() const override;

    io::path_t pluginsDefaultPath() const override;
    io::path_t pluginsUserPath() const override;
    void setUserPluginsPath(const io::path_t& path) override;
    async::Channel<io::path_t> pluginsUserPathChanged() const override;
};
}

#endif // MUSE_EXTENSIONS_EXTENSIONSCONFIGURATIONSTUB_H
