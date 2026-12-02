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
#include "playbackstub.h"

using namespace muse::audio;

void PlaybackStub::init() {}
void PlaybackStub::deinit() {}
bool PlaybackStub::isInited() const { return false; }

async::Promise<TrackSequenceId> PlaybackStub::addSequence()
{
    return async::Promise<TrackSequenceId>([](auto resolve, auto) {
        return resolve(TrackSequenceId { 0 });
    });
}

async::Promise<TrackSequenceIdList> PlaybackStub::sequenceIdList() const
{
    return async::Promise<TrackSequenceIdList>([](auto resolve, auto) {
        return resolve(TrackSequenceIdList {});
    });
}

void PlaybackStub::removeSequence(const TrackSequenceId) {}

async::Channel<TrackSequenceId> PlaybackStub::sequenceAdded() const
{
    static async::Channel<TrackSequenceId> ch;
    return ch;
}

async::Channel<TrackSequenceId> PlaybackStub::sequenceRemoved() const
{
    static async::Channel<TrackSequenceId> ch;
    return ch;
}

std::shared_ptr<ITracks> PlaybackStub::tracks() const
{
    return m_tracks;
}

std::shared_ptr<IPlayer> PlaybackStub::player(const TrackSequenceId) const
{
    return m_player;
}

std::shared_ptr<IAudioOutput> PlaybackStub::audioOutput() const
{
    return m_audioOutput;
}
