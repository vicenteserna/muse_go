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
#include "playerstub.h"

using namespace muse::audio;

TrackSequenceId PlayerStub::sequenceId() const
{
    return 0;
}

void PlayerStub::play() {}
void PlayerStub::seek(const secs_t) {}
void PlayerStub::stop() {}
void PlayerStub::pause() {}
void PlayerStub::resume() {}

PlaybackStatus PlayerStub::playbackStatus() const
{
    return PlaybackStatus::Stopped;
}

async::Channel<PlaybackStatus> PlayerStub::playbackStatusChanged() const
{
    static async::Channel<PlaybackStatus> ch;
    return ch;
}

void PlayerStub::setDuration(const msecs_t) {}

async::Promise<bool> PlayerStub::setLoop(const msecs_t, const msecs_t)
{
    return async::Promise<bool>([](auto resolve, auto) {
        return resolve(false);
    });
}

void PlayerStub::resetLoop() {}

secs_t PlayerStub::playbackPosition() const
{
    return secs_t(0.0);
}

async::Channel<secs_t> PlayerStub::playbackPositionChanged() const
{
    static async::Channel<secs_t> ch;
    return ch;
}
