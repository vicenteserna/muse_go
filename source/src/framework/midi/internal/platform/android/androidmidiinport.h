/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-CLA-applies
 *
 * MuseScore
 * Music Composition & Notation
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
#ifndef MUSE_MIDI_ANDROIDMIDIINPORT_H
#define MUSE_MIDI_ANDROIDMIDIINPORT_H

#include <memory>
#include <thread>
#include <atomic>
#include <mutex>

#include "imidiinport.h"
#include "async/asyncable.h"

struct AMidiDevice;
struct AMidiOutputPort;

namespace muse::midi {
class AndroidMidiInPort : public IMidiInPort, public async::Asyncable
{
public:
    AndroidMidiInPort() = default;
    ~AndroidMidiInPort() override;

    void init();
    void deinit();

    MidiDeviceList availableDevices() const override;
    async::Notification availableDevicesChanged() const override;

    Ret connect(const MidiDeviceID& deviceID) override;
    void disconnect() override;
    bool isConnected() const override;
    MidiDeviceID deviceID() const override;
    async::Notification deviceChanged() const override;

    async::Channel<tick_t, Event> eventReceived() const override;

private:
    void run();
    void stop();
    void doProcess();
    void doConnect(const MidiDeviceID& deviceID);
    void startDeviceDiscovery();
    void stopDeviceDiscovery();

    MidiDeviceID m_deviceID;
    AMidiDevice* m_amidiDevice = nullptr;
    AMidiOutputPort* m_outputPort = nullptr;
    std::shared_ptr<std::thread> m_thread;
    std::shared_ptr<std::thread> m_connectThread;
    std::atomic<bool> m_running{ false };
    async::Notification m_deviceChanged;
    async::Notification m_availableDevicesChanged;
    mutable std::mutex m_devicesMutex;
    async::Channel<tick_t, Event> m_eventReceived;

    //! Java-side references (kept alive while connected)
    void* m_javaDevice = nullptr;  //! Global ref to android.media.midi.MidiDevice
};
}

#endif // MUSE_MIDI_ANDROIDMIDIINPORT_H
