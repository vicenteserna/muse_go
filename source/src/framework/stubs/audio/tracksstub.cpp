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
#include "tracksstub.h"

using namespace muse::audio;

async::Promise<TrackIdList> TracksStub::trackIdList(const TrackSequenceId) const
{
    return async::Promise<TrackIdList>([](auto resolve, auto) {
        return resolve(TrackIdList {});
    });
}

async::Promise<TrackName> TracksStub::trackName(const TrackSequenceId, const TrackId) const
{
    return async::Promise<TrackName>([](auto resolve, auto) {
        return resolve(TrackName {});
    });
}

async::Promise<TrackId, AudioParams> TracksStub::addTrack(const TrackSequenceId, const std::string&, io::IODevice*, AudioParams&&)
{
    return async::Promise<TrackId, AudioParams>([](auto resolve, auto) {
        return resolve(TrackId { 0 }, AudioParams {});
    });
}

async::Promise<TrackId, AudioParams> TracksStub::addTrack(const TrackSequenceId, const std::string&, const mpe::PlaybackData&, AudioParams&&)
{
    return async::Promise<TrackId, AudioParams>([](auto resolve, auto) {
        return resolve(TrackId { 0 }, AudioParams {});
    });
}

async::Promise<TrackId, AudioOutputParams> TracksStub::addAuxTrack(const TrackSequenceId, const std::string&,
                                                                    const AudioOutputParams&)
{
    return async::Promise<TrackId, AudioOutputParams>([](auto resolve, auto) {
        return resolve(TrackId { 0 }, AudioOutputParams {});
    });
}

void TracksStub::removeTrack(const TrackSequenceId, const TrackId) {}
void TracksStub::removeAllTracks(const TrackSequenceId) {}

async::Channel<TrackSequenceId, TrackId> TracksStub::trackAdded() const
{
    static async::Channel<TrackSequenceId, TrackId> ch;
    return ch;
}

async::Channel<TrackSequenceId, TrackId> TracksStub::trackRemoved() const
{
    static async::Channel<TrackSequenceId, TrackId> ch;
    return ch;
}

async::Promise<AudioResourceMetaList> TracksStub::availableInputResources() const
{
    return async::Promise<AudioResourceMetaList>([](auto resolve, auto) {
        return resolve(AudioResourceMetaList {});
    });
}

async::Promise<SoundPresetList> TracksStub::availableSoundPresets(const AudioResourceMeta&) const
{
    return async::Promise<SoundPresetList>([](auto resolve, auto) {
        return resolve(SoundPresetList {});
    });
}

async::Promise<AudioInputParams> TracksStub::inputParams(const TrackSequenceId, const TrackId) const
{
    return async::Promise<AudioInputParams>([](auto resolve, auto) {
        return resolve(AudioInputParams {});
    });
}

void TracksStub::setInputParams(const TrackSequenceId, const TrackId, const AudioInputParams&) {}

async::Channel<TrackSequenceId, TrackId, AudioInputParams> TracksStub::inputParamsChanged() const
{
    static async::Channel<TrackSequenceId, TrackId, AudioInputParams> ch;
    return ch;
}

void TracksStub::clearSources() {}
