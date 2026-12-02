/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-CLA-applies
 *
 * MuseScore
 *
 * Copyright (C) 2021 MuseScore BVBA and others
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3
 * as published by the Free Software Foundation.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
#include "audiopluginsstubmodule.h"

#include "modularity/ioc.h"
#include "audiopluginsstub.h"

using namespace muse;
using namespace muse::audioplugins;
using namespace muse::modularity;

std::string AudioPluginsModule::moduleName() const
{
    return "audioplugins_stub";
}

void AudioPluginsModule::registerExports()
{
    ioc()->registerExport<IAudioPluginsConfiguration>(moduleName(), new AudioPluginsConfigurationStub());
    ioc()->registerExport<IKnownAudioPluginsRegister>(moduleName(), new KnownAudioPluginsRegisterStub());
    ioc()->registerExport<IAudioPluginsScannerRegister>(moduleName(), new AudioPluginsScannerRegisterStub());
    ioc()->registerExport<IAudioPluginMetaReaderRegister>(moduleName(), new AudioPluginMetaReaderRegisterStub());
    ioc()->registerExport<IRegisterAudioPluginsScenario>(moduleName(), new RegisterAudioPluginsScenarioStub());
}
