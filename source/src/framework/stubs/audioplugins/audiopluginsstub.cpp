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
#include "audiopluginsstub.h"

using namespace muse::audioplugins;

io::path_t AudioPluginsConfigurationStub::knownAudioPluginsFilePath() const
{
    return io::path_t();
}

Ret KnownAudioPluginsRegisterStub::load()
{
    return make_ret(Ret::Code::Ok);
}

std::vector<AudioPluginInfo> KnownAudioPluginsRegisterStub::pluginInfoList(PluginInfoAccepted) const
{
    return std::vector<AudioPluginInfo>();
}

const io::path_t& KnownAudioPluginsRegisterStub::pluginPath(const audio::AudioResourceId&) const
{
    return m_emptyPath;
}

bool KnownAudioPluginsRegisterStub::exists(const io::path_t&) const
{
    return false;
}

bool KnownAudioPluginsRegisterStub::exists(const audio::AudioResourceId&) const
{
    return false;
}

Ret KnownAudioPluginsRegisterStub::registerPlugin(const AudioPluginInfo&)
{
    return make_ret(Ret::Code::Ok);
}

Ret KnownAudioPluginsRegisterStub::unregisterPlugin(const audio::AudioResourceId&)
{
    return make_ret(Ret::Code::Ok);
}

const std::vector<IAudioPluginsScannerPtr>& AudioPluginsScannerRegisterStub::scanners() const
{
    return m_scanners;
}

void AudioPluginsScannerRegisterStub::registerScanner(IAudioPluginsScannerPtr scanner)
{
    m_scanners.push_back(scanner);
}

const std::vector<IAudioPluginMetaReaderPtr>& AudioPluginMetaReaderRegisterStub::readers() const
{
    return m_readers;
}

void AudioPluginMetaReaderRegisterStub::registerReader(IAudioPluginMetaReaderPtr reader)
{
    m_readers.push_back(reader);
}

Ret RegisterAudioPluginsScenarioStub::registerNewPlugins()
{
    return make_ret(Ret::Code::Ok);
}

Ret RegisterAudioPluginsScenarioStub::registerPlugin(const io::path_t&)
{
    return make_ret(Ret::Code::Ok);
}

Ret RegisterAudioPluginsScenarioStub::registerFailedPlugin(const io::path_t&, int)
{
    return make_ret(Ret::Code::Ok);
}
