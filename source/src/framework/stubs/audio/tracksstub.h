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
#ifndef MU_AUDIO_TRACKSSTUB_H
#define MU_AUDIO_TRACKSSTUB_H

#include "audio/itracks.h"

namespace muse::audio {
class TracksStub : public ITracks
{
public:
    async::Promise<TrackIdList> trackIdList(const TrackSequenceId) const override;
    async::Promise<TrackName> trackName(const TrackSequenceId, const TrackId) const override;

    async::Promise<TrackId, AudioParams> addTrack(const TrackSequenceId, const std::string&, io::IODevice*, AudioParams&&) override;
    async::Promise<TrackId, AudioParams> addTrack(const TrackSequenceId, const std::string&, const mpe::PlaybackData&, AudioParams&&) override;
    async::Promise<TrackId, AudioOutputParams> addAuxTrack(const TrackSequenceId, const std::string&,
                                                            const AudioOutputParams&) override;

    void removeTrack(const TrackSequenceId, const TrackId) override;
    void removeAllTracks(const TrackSequenceId) override;

    async::Channel<TrackSequenceId, TrackId> trackAdded() const override;
    async::Channel<TrackSequenceId, TrackId> trackRemoved() const override;

    async::Promise<AudioResourceMetaList> availableInputResources() const override;
    async::Promise<SoundPresetList> availableSoundPresets(const AudioResourceMeta&) const override;

    async::Promise<AudioInputParams> inputParams(const TrackSequenceId, const TrackId) const override;
    void setInputParams(const TrackSequenceId, const TrackId, const AudioInputParams&) override;
    async::Channel<TrackSequenceId, TrackId, AudioInputParams> inputParamsChanged() const override;

    void clearSources() override;
};
}

#endif // MU_AUDIO_TRACKSSTUB_H
