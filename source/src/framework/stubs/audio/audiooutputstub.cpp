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
#include "audiooutputstub.h"

using namespace muse::audio;

async::Promise<AudioOutputParams> AudioOutputStub::outputParams(const TrackSequenceId, const TrackId) const
{
    return async::Promise<AudioOutputParams>([](auto resolve, auto) {
        return resolve(AudioOutputParams {});
    });
}

void AudioOutputStub::setOutputParams(const TrackSequenceId, const TrackId, const AudioOutputParams&) {}

async::Channel<TrackSequenceId, TrackId, AudioOutputParams> AudioOutputStub::outputParamsChanged() const
{
    static async::Channel<TrackSequenceId, TrackId, AudioOutputParams> ch;
    return ch;
}

async::Promise<AudioOutputParams> AudioOutputStub::masterOutputParams() const
{
    return async::Promise<AudioOutputParams>([](auto resolve, auto) {
        return resolve(AudioOutputParams {});
    });
}

void AudioOutputStub::setMasterOutputParams(const AudioOutputParams&) {}
void AudioOutputStub::clearMasterOutputParams() {}

async::Channel<AudioOutputParams> AudioOutputStub::masterOutputParamsChanged() const
{
    static async::Channel<AudioOutputParams> ch;
    return ch;
}

async::Promise<AudioResourceMetaList> AudioOutputStub::availableOutputResources() const
{
    return async::Promise<AudioResourceMetaList>([](auto resolve, auto) {
        return resolve(AudioResourceMetaList {});
    });
}

async::Promise<AudioSignalChanges> AudioOutputStub::signalChanges(const TrackSequenceId, const TrackId) const
{
    return async::Promise<AudioSignalChanges>([](auto resolve, auto) {
        return resolve(AudioSignalChanges {});
    });
}

async::Promise<AudioSignalChanges> AudioOutputStub::masterSignalChanges() const
{
    return async::Promise<AudioSignalChanges>([](auto resolve, auto) {
        return resolve(AudioSignalChanges {});
    });
}

async::Promise<bool> AudioOutputStub::saveSoundTrack(const TrackSequenceId, const io::path_t&, const SoundTrackFormat&)
{
    return async::Promise<bool>([](auto resolve, auto) {
        return resolve(false);
    });
}

void AudioOutputStub::abortSavingAllSoundTracks() {}

Progress AudioOutputStub::saveSoundTrackProgress(const TrackSequenceId)
{
    return Progress {};
}

void AudioOutputStub::clearAllFx() {}
