/*
 * SPDX-License-Identifier: GPL-3.0-only
 * MuseScore-CLA-applies
 */
#include "androidaudiodriver.h"

#include <algorithm>

#include "log.h"

using namespace muse;
using namespace muse::audio;

namespace {
constexpr unsigned int MILLIHZ_PER_HZ = 1000;
constexpr size_t BUFFER_COUNT = 2;

const char* slResultName(SLresult result)
{
    switch (result) {
    case SL_RESULT_SUCCESS: return "success";
    case SL_RESULT_PARAMETER_INVALID: return "invalid parameter";
    case SL_RESULT_PRECONDITIONS_VIOLATED: return "preconditions violated";
    case SL_RESULT_MEMORY_FAILURE: return "out of memory";
    case SL_RESULT_RESOURCE_ERROR: return "resource error";
    case SL_RESULT_FEATURE_UNSUPPORTED: return "unsupported feature";
    case SL_RESULT_PERMISSION_DENIED: return "permission denied";
    default: return "OpenSL ES error";
    }
}
}

AndroidAudioDriver::~AndroidAudioDriver()
{
    close();
}

void AndroidAudioDriver::init()
{
}

std::string AndroidAudioDriver::name() const
{
    return "Android (OpenSL ES)";
}

AudioDeviceID AndroidAudioDriver::defaultDevice() const
{
    return DEFAULT_DEVICE_ID;
}

bool AndroidAudioDriver::open(const Spec& spec, Spec* activeSpec)
{
    std::lock_guard<std::mutex> lock(m_mutex);
    if (m_opened) {
        return true;
    }
    if (!spec.isValid()) {
        LOGE() << "Invalid audio output spec: " << spec;
        return false;
    }

    SLresult result = slCreateEngine(&m_engineObject, 0, nullptr, 0, nullptr, nullptr);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES engine creation failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }
    result = (*m_engineObject)->Realize(m_engineObject, SL_BOOLEAN_FALSE);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES engine initialization failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }
    result = (*m_engineObject)->GetInterface(m_engineObject, SL_IID_ENGINE, &m_engine);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES engine interface failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }

    result = (*m_engine)->CreateOutputMix(m_engine, &m_outputMixObject, 0, nullptr, nullptr);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES output mix creation failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }
    result = (*m_outputMixObject)->Realize(m_outputMixObject, SL_BOOLEAN_FALSE);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES output mix initialization failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }

    SLDataLocator_AndroidSimpleBufferQueue queueLocator { SL_DATALOCATOR_ANDROIDSIMPLEBUFFERQUEUE,
                                                          static_cast<SLuint32>(BUFFER_COUNT) };
    SLAndroidDataFormat_PCM_EX format {};
    format.formatType = SL_ANDROID_DATAFORMAT_PCM_EX;
    format.numChannels = spec.output.audioChannelCount;
    format.sampleRate = static_cast<SLuint32>(spec.output.sampleRate * MILLIHZ_PER_HZ);
    format.bitsPerSample = 32;
    format.containerSize = 32;
    format.channelMask = format.numChannels == 1 ? SL_SPEAKER_FRONT_CENTER
                                                  : (SL_SPEAKER_FRONT_LEFT | SL_SPEAKER_FRONT_RIGHT);
    format.endianness = SL_BYTEORDER_LITTLEENDIAN;
    format.representation = SL_ANDROID_PCM_REPRESENTATION_FLOAT;

    SLDataSource source { &queueLocator, &format };
    SLDataLocator_OutputMix outputLocator { SL_DATALOCATOR_OUTPUTMIX, m_outputMixObject };
    SLDataSink sink { &outputLocator, nullptr };
    const SLInterfaceID interfaceIds[] { SL_IID_ANDROIDSIMPLEBUFFERQUEUE };
    const SLboolean interfaceRequired[] { SL_BOOLEAN_TRUE };

    result = (*m_engine)->CreateAudioPlayer(m_engine, &m_playerObject, &source, &sink,
                                            1, interfaceIds, interfaceRequired);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES player creation failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }
    result = (*m_playerObject)->Realize(m_playerObject, SL_BOOLEAN_FALSE);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES player initialization failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }
    result = (*m_playerObject)->GetInterface(m_playerObject, SL_IID_PLAY, &m_player);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES play interface failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }
    result = (*m_playerObject)->GetInterface(m_playerObject, SL_IID_ANDROIDSIMPLEBUFFERQUEUE, &m_bufferQueue);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES buffer queue interface failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }

    result = (*m_bufferQueue)->RegisterCallback(m_bufferQueue, &AndroidAudioDriver::bufferQueueCallback, this);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES callback registration failed: " << slResultName(result);
        destroyPlayer();
        return false;
    }

    m_spec = spec;
    const size_t sampleCount = static_cast<size_t>(spec.output.samplesPerChannel) * spec.output.audioChannelCount;
    for (auto& buffer : m_buffers) {
        buffer.assign(sampleCount, 0.0f);
    }
    m_nextBuffer.store(0);
    m_opened.store(true);

    for (size_t i = 0; i < BUFFER_COUNT; ++i) {
        enqueueNextBuffer(m_bufferQueue);
    }

    result = (*m_player)->SetPlayState(m_player, SL_PLAYSTATE_PLAYING);
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES playback start failed: " << slResultName(result);
        m_opened.store(false);
        destroyPlayer();
        return false;
    }

    if (activeSpec) {
        *activeSpec = m_spec;
    }
    m_activeSpecChanged.send(m_spec);
    LOGI() << "Opened Android audio output: " << m_spec;
    return true;
}

void AndroidAudioDriver::close()
{
    std::lock_guard<std::mutex> lock(m_mutex);
    if (!m_opened.exchange(false) && !m_engineObject && !m_outputMixObject && !m_playerObject) {
        return;
    }
    destroyPlayer();
    m_buffers[0].clear();
    m_buffers[1].clear();
}

bool AndroidAudioDriver::isOpened() const
{
    return m_opened.load();
}

const IAudioDriver::Spec& AndroidAudioDriver::activeSpec() const
{
    return m_spec;
}

async::Channel<IAudioDriver::Spec> AndroidAudioDriver::activeSpecChanged() const
{
    return m_activeSpecChanged;
}

std::vector<samples_t> AndroidAudioDriver::availableOutputDeviceBufferSizes() const
{
    return { 128, 256, 512, 1024, 2048, 4096 };
}

std::vector<sample_rate_t> AndroidAudioDriver::availableOutputDeviceSampleRates() const
{
    return { 44100, 48000 };
}

AudioDeviceList AndroidAudioDriver::availableOutputDevices() const
{
    return { { DEFAULT_DEVICE_ID, "System default" } };
}

async::Notification AndroidAudioDriver::availableOutputDevicesChanged() const
{
    return m_availableOutputDevicesChanged;
}

void SLAPIENTRY AndroidAudioDriver::bufferQueueCallback(SLAndroidSimpleBufferQueueItf queue, void* context)
{
    static_cast<AndroidAudioDriver*>(context)->enqueueNextBuffer(queue);
}

void AndroidAudioDriver::enqueueNextBuffer(SLAndroidSimpleBufferQueueItf queue)
{
    if (!m_opened || !queue) {
        return;
    }
    const unsigned int index = m_nextBuffer.fetch_xor(1) & 1;
    std::vector<float>& buffer = m_buffers[index];
    const size_t byteCount = buffer.size() * sizeof(float);
    m_spec.callback(reinterpret_cast<uint8_t*>(buffer.data()), static_cast<int>(byteCount));
    const SLresult result = (*queue)->Enqueue(queue, buffer.data(), static_cast<SLuint32>(byteCount));
    if (result != SL_RESULT_SUCCESS) {
        LOGE() << "OpenSL ES audio buffer enqueue failed: " << slResultName(result);
    }
}

void AndroidAudioDriver::destroyPlayer()
{
    if (m_player) {
        (*m_player)->SetPlayState(m_player, SL_PLAYSTATE_STOPPED);
        m_player = nullptr;
    }
    m_bufferQueue = nullptr;
    if (m_playerObject) {
        (*m_playerObject)->Destroy(m_playerObject);
        m_playerObject = nullptr;
    }
    if (m_outputMixObject) {
        (*m_outputMixObject)->Destroy(m_outputMixObject);
        m_outputMixObject = nullptr;
    }
    m_engine = nullptr;
    if (m_engineObject) {
        (*m_engineObject)->Destroy(m_engineObject);
        m_engineObject = nullptr;
    }
}
