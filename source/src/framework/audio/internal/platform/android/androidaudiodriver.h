/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-CLA-applies
 */
#pragma once

#include <SLES/OpenSLES.h>
#include <SLES/OpenSLES_Android.h>

#include <atomic>
#include <mutex>
#include <vector>

#include "async/asyncable.h"
#include "iaudiodriver.h"

namespace muse::audio {
class AndroidAudioDriver final : public IAudioDriver, public async::Asyncable
{
public:
    AndroidAudioDriver() = default;
    ~AndroidAudioDriver() override;

    void init() override;
    std::string name() const override;
    AudioDeviceID defaultDevice() const override;
    bool open(const Spec& spec, Spec* activeSpec) override;
    void close() override;
    bool isOpened() const override;
    const Spec& activeSpec() const override;
    async::Channel<Spec> activeSpecChanged() const override;
    std::vector<samples_t> availableOutputDeviceBufferSizes() const override;
    std::vector<sample_rate_t> availableOutputDeviceSampleRates() const override;
    AudioDeviceList availableOutputDevices() const override;
    async::Notification availableOutputDevicesChanged() const override;

private:
    static void SLAPIENTRY bufferQueueCallback(SLAndroidSimpleBufferQueueItf queue, void* context);
    void enqueueNextBuffer(SLAndroidSimpleBufferQueueItf queue);
    void destroyPlayer();

    SLObjectItf m_engineObject = nullptr;
    SLEngineItf m_engine = nullptr;
    SLObjectItf m_outputMixObject = nullptr;
    SLObjectItf m_playerObject = nullptr;
    SLPlayItf m_player = nullptr;
    SLAndroidSimpleBufferQueueItf m_bufferQueue = nullptr;

    mutable std::mutex m_mutex;
    std::vector<float> m_buffers[2];
    std::atomic<unsigned int> m_nextBuffer{ 0 };
    std::atomic<bool> m_opened{ false };
    Spec m_spec;
    async::Channel<Spec> m_activeSpecChanged;
    async::Notification m_availableOutputDevicesChanged;
};
}
