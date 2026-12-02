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
#ifndef MU_AUDIO_PLAYBACKSTUB_H
#define MU_AUDIO_PLAYBACKSTUB_H

#include "audio/iplayback.h"

#include "tracksstub.h"
#include "playerstub.h"
#include "audiooutputstub.h"

namespace muse::audio {
class PlaybackStub : public IPlayback
{
public:
    void init() override;
    void deinit() override;
    bool isInited() const override;

    async::Promise<TrackSequenceId> addSequence() override;
    async::Promise<TrackSequenceIdList> sequenceIdList() const override;
    void removeSequence(const TrackSequenceId id) override;

    async::Channel<TrackSequenceId> sequenceAdded() const override;
    async::Channel<TrackSequenceId> sequenceRemoved() const override;

    std::shared_ptr<ITracks> tracks() const override;
    std::shared_ptr<IPlayer> player(const TrackSequenceId id) const override;
    std::shared_ptr<IAudioOutput> audioOutput() const override;

private:
    std::shared_ptr<TracksStub> m_tracks = std::make_shared<TracksStub>();
    std::shared_ptr<PlayerStub> m_player = std::make_shared<PlayerStub>();
    std::shared_ptr<AudioOutputStub> m_audioOutput = std::make_shared<AudioOutputStub>();
};
}

#endif // MU_AUDIO_PLAYBACKSTUB_H
