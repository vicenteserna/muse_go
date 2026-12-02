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
#ifndef MU_AUDIO_AUDIOOUTPUTSTUB_H
#define MU_AUDIO_AUDIOOUTPUTSTUB_H

#include "audio/iaudiooutput.h"

namespace muse::audio {
class AudioOutputStub : public IAudioOutput
{
public:
    async::Promise<AudioOutputParams> outputParams(const TrackSequenceId, const TrackId) const override;
    void setOutputParams(const TrackSequenceId, const TrackId, const AudioOutputParams&) override;
    async::Channel<TrackSequenceId, TrackId, AudioOutputParams> outputParamsChanged() const override;

    async::Promise<AudioOutputParams> masterOutputParams() const override;
    void setMasterOutputParams(const AudioOutputParams&) override;
    void clearMasterOutputParams() override;
    async::Channel<AudioOutputParams> masterOutputParamsChanged() const override;

    async::Promise<AudioResourceMetaList> availableOutputResources() const override;

    async::Promise<AudioSignalChanges> signalChanges(const TrackSequenceId, const TrackId) const override;
    async::Promise<AudioSignalChanges> masterSignalChanges() const override;

    async::Promise<bool> saveSoundTrack(const TrackSequenceId, const io::path_t&, const SoundTrackFormat&) override;
    void abortSavingAllSoundTracks() override;

    Progress saveSoundTrackProgress(const TrackSequenceId) override;

    void clearAllFx() override;
};
}

#endif // MU_AUDIO_AUDIOOUTPUTSTUB_H
