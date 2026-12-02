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
#ifndef MUSE_AUDIOPLUGINS_AUDIOPLUGINSSTUB_H
#define MUSE_AUDIOPLUGINS_AUDIOPLUGINSSTUB_H

#include "audioplugins/iaudiopluginsconfiguration.h"
#include "audioplugins/iknownaudiopluginsregister.h"
#include "audioplugins/iaudiopluginsscannerregister.h"
#include "audioplugins/iaudiopluginmetareaderregister.h"
#include "audioplugins/iregisteraudiopluginsscenario.h"

namespace muse::audioplugins {
class AudioPluginsConfigurationStub : public IAudioPluginsConfiguration
{
public:
    io::path_t knownAudioPluginsFilePath() const override;
};

class KnownAudioPluginsRegisterStub : public IKnownAudioPluginsRegister
{
public:
    Ret load() override;
    std::vector<AudioPluginInfo> pluginInfoList(PluginInfoAccepted accepted = PluginInfoAccepted()) const override;
    const io::path_t& pluginPath(const audio::AudioResourceId& resourceId) const override;
    bool exists(const io::path_t& pluginPath) const override;
    bool exists(const audio::AudioResourceId& resourceId) const override;
    Ret registerPlugin(const AudioPluginInfo& info) override;
    Ret unregisterPlugin(const audio::AudioResourceId& resourceId) override;

private:
    io::path_t m_emptyPath;
};

class AudioPluginsScannerRegisterStub : public IAudioPluginsScannerRegister
{
public:
    const std::vector<IAudioPluginsScannerPtr>& scanners() const override;
    void registerScanner(IAudioPluginsScannerPtr scanner) override;

private:
    std::vector<IAudioPluginsScannerPtr> m_scanners;
};

class AudioPluginMetaReaderRegisterStub : public IAudioPluginMetaReaderRegister
{
public:
    const std::vector<IAudioPluginMetaReaderPtr>& readers() const override;
    void registerReader(IAudioPluginMetaReaderPtr reader) override;

private:
    std::vector<IAudioPluginMetaReaderPtr> m_readers;
};

class RegisterAudioPluginsScenarioStub : public IRegisterAudioPluginsScenario
{
public:
    Ret registerNewPlugins() override;
    Ret registerPlugin(const io::path_t& pluginPath) override;
    Ret registerFailedPlugin(const io::path_t& pluginPath, int failCode) override;
};
}

#endif // MUSE_AUDIOPLUGINS_AUDIOPLUGINSSTUB_H
