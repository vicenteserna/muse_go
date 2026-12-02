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
#include "androidmidiinport.h"

#include <QJniObject>
#include <QJniEnvironment>
#include <QCoreApplication>

#include <android/log.h>
#include <amidi/AMidi.h>

#include <chrono>
#include <cstring>
#include <unistd.h>

#include "log.h"
#include "miditypes.h"
#include "translation.h"

#define ALOGI(...) __android_log_print(ANDROID_LOG_INFO, "MidiInPort", __VA_ARGS__)
#define ALOGE(...) __android_log_print(ANDROID_LOG_ERROR, "MidiInPort", __VA_ARGS__)

using namespace muse;
using namespace muse::midi;

//! NOTE: JNI 调用后必须检查并清理 Java 异常。
//! 原因: Java 方法可能抛出异常 (如 NullPointerException、SecurityException),
//!       而下一次 JNI 调用检测到 pending exception 时会调用 JniAbort,
//!       导致整个进程被 SIGABRT 终止 (art::Runtime::Abort → abort())。
//!       QJniObject::isValid() 只检查 QJniObject 是否持有 Java 引用,
//!       不能检测到 pending exception, 因此必须显式调用本函数。
static bool clearJniExceptions(const char* tag) {
    QJniEnvironment env;
    if (env->ExceptionCheck()) {
        jthrowable exc = env->ExceptionOccurred();
        env->ExceptionClear();
        if (exc) {
            QJniObject excObj(exc);
            env->DeleteLocalRef(exc);
            QString excMsg = excObj.callObjectMethod(
                "toString", "()Ljava/lang/String;").toString();
            ALOGE("[MIDI_IN] JNI exception at %s: %s",
                  tag ? tag : "?", excMsg.toUtf8().constData());
        }
        return true;
    }
    return false;
}

static const int MIDI_BUFFER_SIZE = 256;

AndroidMidiInPort::~AndroidMidiInPort()
{
    deinit();
}

void AndroidMidiInPort::init()
{
    ALOGI("[MIDI_IN] AndroidMidiInPort::init()");
    startDeviceDiscovery();
}

void AndroidMidiInPort::deinit()
{
    ALOGI("[MIDI_IN] AndroidMidiInPort::deinit()");
    disconnect();
    stopDeviceDiscovery();
}

MidiDeviceList AndroidMidiInPort::availableDevices() const
{
    std::lock_guard<std::mutex> lock(m_devicesMutex);
    MidiDeviceList list;

    //! NOTE: 与其他平台一致,在列表开头添加 "No device" 选项
    list.push_back({ NONE_DEVICE_ID, muse::trc("midi", "No device") });

    //! Get MidiManager and enumerate devices via JNI
    QJniObject activity = QNativeInterface::QAndroidApplication::context();
    if (!activity.isValid()) {
        ALOGE("[MIDI_IN] Cannot get Android context");
        return list;
    }

    QJniObject midiManager = activity.callObjectMethod(
        "getSystemService",
        "(Ljava/lang/String;)Ljava/lang/Object;",
        QJniObject::fromString("midi").object<jstring>()
    );
    clearJniExceptions("availableDevices:getSystemService");

    if (!midiManager.isValid()) {
        ALOGE("[MIDI_IN] Cannot get MidiManager");
        return list;
    }

    //! NOTE: MidiManager.getDevices() returns MidiDeviceInfo[] (API 23+).
    //! This is more reliable than getDevicesForTransport().
    QJniObject devicesObj = midiManager.callObjectMethod(
        "getDevices",
        "()[Landroid/media/midi/MidiDeviceInfo;"
    );
    clearJniExceptions("availableDevices:getDevices");

    if (!devicesObj.isValid()) {
        ALOGE("[MIDI_IN] getDevices() returned invalid array");
        return list;
    }

    //! Get the array via JNI environment
    QJniEnvironment env;
    JNIEnv* jniEnv = env.jniEnv();
    jobjectArray devicesArray = static_cast<jobjectArray>(devicesObj.object<jobject>());
    jsize count = jniEnv->GetArrayLength(devicesArray);
    ALOGI("[MIDI_IN] Found %d MIDI devices", count);

    for (jsize i = 0; i < count; ++i) {
        jobject infoLocal = jniEnv->GetObjectArrayElement(devicesArray, i);
        if (!infoLocal) {
            continue;
        }

        QJniObject info(infoLocal);
        jniEnv->DeleteLocalRef(infoLocal);

        if (!info.isValid()) {
            continue;
        }

        MidiDevice dev;
        dev.id = std::to_string(info.callMethod<jint>("getId", "()I"));
        clearJniExceptions("availableDevices:getId");

        //! Get device properties (name, manufacturer, etc.)
        QJniObject properties = info.callObjectMethod(
            "getProperties", "()Landroid/os/Bundle;"
        );
        clearJniExceptions("availableDevices:getProperties");

        if (properties.isValid()) {
            QJniObject nameObj = properties.callObjectMethod(
                "getString", "(Ljava/lang/String;)Ljava/lang/String;",
                QJniObject::fromString("name").object<jstring>()
            );
            clearJniExceptions("availableDevices:getString");
            if (nameObj.isValid()) {
                dev.name = nameObj.toString().toStdString();
            } else {
                dev.name = "Android MIDI Device " + dev.id;
            }
        } else {
            dev.name = "Android MIDI Device " + dev.id;
        }

        //! Check if device has output ports.
        //! NOTE: MIDI input (receiving from keyboard) requires devices with
        //! OUTPUT ports — we read FROM the device's output port via
        //! AMidiOutputPort_open(). getInputPortCount() returns ports where
        //! the device RECEIVES MIDI (like a synth), which is the wrong
        //! direction and would list synths instead of keyboards.
        jint numOutputPorts = info.callMethod<jint>("getOutputPortCount", "()I");
        clearJniExceptions("availableDevices:getOutputPortCount");
        jint numInputPorts = info.callMethod<jint>("getInputPortCount", "()I");
        clearJniExceptions("availableDevices:getInputPortCount");
        jint devType = info.callMethod<jint>("getType", "()I");
        clearJniExceptions("availableDevices:getType");
        ALOGI("[MIDI_IN] Device id=%s name=%s type=%d inputPorts=%d outputPorts=%d",
              dev.id.c_str(), dev.name.c_str(), devType, numInputPorts, numOutputPorts);
        if (numOutputPorts > 0) {
            list.push_back(dev);
        }
    }

    return list;
}

async::Notification AndroidMidiInPort::availableDevicesChanged() const
{
    return m_availableDevicesChanged;
}

Ret AndroidMidiInPort::connect(const MidiDeviceID& deviceID)
{
    ALOGI("[MIDI_IN] connect(%s)", deviceID.c_str());

    //! NOTE: NONE_DEVICE_ID 表示用户选择了"No device",不连接任何设备
    if (deviceID == NONE_DEVICE_ID) {
        ALOGI("[MIDI_IN] NONE_DEVICE_ID selected, disconnecting");
        if (isConnected()) {
            disconnect();
        }
        m_deviceID = deviceID;
        return true;
    }

    if (isConnected()) {
        disconnect();
    }

    //! Wait for any previous in-progress connection thread to finish
    if (m_connectThread && m_connectThread->joinable()) {
        m_connectThread->join();
    }
    m_connectThread.reset();

    m_deviceID = deviceID;

    //! NOTE: Move blocking JNI calls (MidiDeviceOpener::openDevice with
    //! CountDownLatch, AMidiDevice_fromJava, AMidiOutputPort_open) to a
    //! background thread. These can take up to 5s on timeout, and calling
    //! them on the main thread makes the UI appear frozen when the user
    //! selects a MIDI device in Preferences.
    m_connectThread = std::make_shared<std::thread>([this, deviceID]() {
        doConnect(deviceID);
    });

    //! Return immediately; doConnect() will emit m_deviceChanged and
    //! start the event reader thread when the connection completes.
    return true;
}

void AndroidMidiInPort::doConnect(const MidiDeviceID& deviceID)
{
    ALOGI("[MIDI_IN] doConnect(%s) on background thread", deviceID.c_str());

    //! NOTE: 停止旧的 reader 线程并释放旧资源,防止竞态条件。
    //! 如果不先停止旧线程就覆盖 m_outputPort,旧线程会在新端口上
    //! 读取数据,与新 reader 线程同时调用 m_eventReceived.send(),
    //! 导致每个 MIDI 事件被发送两次。
    stop();
    if (m_outputPort) {
        ALOGI("[MIDI_IN] Closing previous output port");
        AMidiOutputPort_close(m_outputPort);
        m_outputPort = nullptr;
    }
    if (m_amidiDevice) {
        ALOGI("[MIDI_IN] Releasing previous AMidiDevice");
        AMidiDevice_release(m_amidiDevice);
        m_amidiDevice = nullptr;
    }
    if (m_javaDevice) {
        ALOGI("[MIDI_IN] Deleting previous Java device global ref");
        QJniEnvironment env;
        env->DeleteGlobalRef(static_cast<jobject>(m_javaDevice));
        m_javaDevice = nullptr;
    }

    //! Get the Android Activity
    QJniObject activity = QNativeInterface::QAndroidApplication::context();
    if (!activity.isValid()) {
        ALOGE("[MIDI_IN] Cannot get Android context");
        m_deviceChanged.notify();
        return;
    }

    //! Get MidiManager
    QJniObject midiManager = activity.callObjectMethod(
        "getSystemService",
        "(Ljava/lang/String;)Ljava/lang/Object;",
        QJniObject::fromString("midi").object<jstring>()
    );
    clearJniExceptions("doConnect:getSystemService");

    if (!midiManager.isValid()) {
        ALOGE("[MIDI_IN] Cannot get MidiManager - MIDI service not available");
        m_deviceChanged.notify();
        return;
    }

    //! Get device list using getDevices() which returns MidiDeviceInfo[]
    QJniObject devicesObj = midiManager.callObjectMethod(
        "getDevices",
        "()[Landroid/media/midi/MidiDeviceInfo;"
    );
    clearJniExceptions("doConnect:getDevices");

    if (!devicesObj.isValid()) {
        ALOGE("[MIDI_IN] getDevices() returned invalid array");
        m_deviceChanged.notify();
        return;
    }

    //! Get the array via JNI environment
    QJniEnvironment env;
    JNIEnv* jniEnv = env.jniEnv();
    jobjectArray devicesArray = static_cast<jobjectArray>(devicesObj.object<jobject>());
    jsize count = jniEnv->GetArrayLength(devicesArray);
    ALOGI("[MIDI_IN] Found %d MIDI devices, looking for %s", count, deviceID.c_str());

    //! Find the matching MidiDeviceInfo
    QJniObject targetInfo;
    for (jsize i = 0; i < count; ++i) {
        jobject infoLocal = jniEnv->GetObjectArrayElement(devicesArray, i);
        if (!infoLocal) {
            continue;
        }

        QJniObject info(infoLocal);
        jniEnv->DeleteLocalRef(infoLocal);

        if (info.isValid()) {
            jint devId = info.callMethod<jint>("getId", "()I");
            clearJniExceptions("doConnect:getId");
            std::string idStr = std::to_string(devId);
            if (idStr == deviceID) {
                targetInfo = info;
                break;
            }
        }
    }

    if (!targetInfo.isValid()) {
        ALOGE("[MIDI_IN] Device %s not found", deviceID.c_str());
        m_deviceChanged.notify();
        return;
    }

    //! NOTE: MidiManager.openDevice() is asynchronous. We use our Java helper
    //! class MidiDeviceOpener which synchronously waits for the callback.
    //! AMidiDevice_fromJava requires a MidiDevice object (not MidiDeviceInfo).
    //! NOTE: MidiDeviceOpener uses a background HandlerThread for the callback,
    //! so there is no deadlock even though this thread blocks on the latch.
    QJniObject midiDevice = QJniObject::callStaticObjectMethod(
        "com/hodtech/muses_go/midi/MidiDeviceOpener",
        "openDevice",
        "(Landroid/media/midi/MidiManager;Landroid/media/midi/MidiDeviceInfo;J)Landroid/media/midi/MidiDevice;",
        midiManager.object<jobject>(),
        targetInfo.object<jobject>(),
        jlong(3000)  //! 3 second timeout (reduced from 5s)
    );
    clearJniExceptions("doConnect:openDevice");

    if (!midiDevice.isValid()) {
        ALOGE("[MIDI_IN] Failed to open MIDI device (timeout or error)");
        m_deviceChanged.notify();
        return;
    }

    ALOGI("[MIDI_IN] MIDI device opened successfully, converting to AMidiDevice");

    //! Create a global reference to the Java MidiDevice object
    jobject deviceLocal = midiDevice.object<jobject>();
    m_javaDevice = jniEnv->NewGlobalRef(deviceLocal);

    if (!m_javaDevice) {
        ALOGE("[MIDI_IN] Failed to create global ref to MidiDevice");
        m_deviceChanged.notify();
        return;
    }

    //! Convert Java MidiDevice to native AMidiDevice
    media_status_t status = AMidiDevice_fromJava(
        jniEnv,
        static_cast<jobject>(m_javaDevice),
        &m_amidiDevice
    );

    if (status != AMEDIA_OK || !m_amidiDevice) {
        ALOGE("[MIDI_IN] AMidiDevice_fromJava failed: %d", status);
        if (m_javaDevice) {
            env->DeleteGlobalRef(static_cast<jobject>(m_javaDevice));
            m_javaDevice = nullptr;
        }
        m_deviceChanged.notify();
        return;
    }

    //! Check device info
    int32_t type = AMidiDevice_getType(m_amidiDevice);
    ALOGI("[MIDI_IN] Connected to device type=%d", type);

    //! Open an output port (MIDI input = reading from device's output port)
    //! Port index 0 (most devices have a single port)
    status = AMidiOutputPort_open(m_amidiDevice, 0, &m_outputPort);
    if (status != AMEDIA_OK || !m_outputPort) {
        ALOGE("[MIDI_IN] AMidiOutputPort_open failed: %d", status);
        AMidiDevice_release(m_amidiDevice);
        m_amidiDevice = nullptr;
        if (m_javaDevice) {
            env->DeleteGlobalRef(static_cast<jobject>(m_javaDevice));
            m_javaDevice = nullptr;
        }
        m_deviceChanged.notify();
        return;
    }

    ALOGI("[MIDI_IN] Successfully connected, starting event reader thread");

    m_deviceChanged.notify();
    run();
}

void AndroidMidiInPort::disconnect()
{
    ALOGI("[MIDI_IN] disconnect()");

    //! Wait for any in-progress connection thread to finish before
    //! cleaning up, to avoid accessing m_amidiDevice/m_outputPort
    //! while doConnect() is still setting them up.
    if (m_connectThread && m_connectThread->joinable()) {
        m_connectThread->join();
    }
    m_connectThread.reset();

    stop();

    if (m_outputPort) {
        AMidiOutputPort_close(m_outputPort);
        m_outputPort = nullptr;
    }

    if (m_amidiDevice) {
        AMidiDevice_release(m_amidiDevice);
        m_amidiDevice = nullptr;
    }

    if (m_javaDevice) {
        QJniEnvironment env;
        env->DeleteGlobalRef(static_cast<jobject>(m_javaDevice));
        m_javaDevice = nullptr;
    }

    m_deviceID.clear();
    m_deviceChanged.notify();
}

bool AndroidMidiInPort::isConnected() const
{
    return m_outputPort != nullptr;
}

MidiDeviceID AndroidMidiInPort::deviceID() const
{
    return m_deviceID;
}

async::Notification AndroidMidiInPort::deviceChanged() const
{
    return m_deviceChanged;
}

async::Channel<tick_t, Event> AndroidMidiInPort::eventReceived() const
{
    return m_eventReceived;
}

void AndroidMidiInPort::run()
{
    //! NOTE: 防止 reader 线程重复启动。
    //! connect() 可能被多次调用 (如 checkInputConnection() 和
    //! midiInputDeviceIdChanged() 同时触发),导致 doConnect() → run()
    //! 被调用两次。如果不停止旧线程,两个线程会同时调用
    //! AMidiOutputPort_receive 和 m_eventReceived.send(),造成
    //! 每个 MIDI 事件被发送两次 (用户报告"一次性输入两个音")。
    if (m_thread && m_thread->joinable()) {
        ALOGI("[MIDI_IN] Previous reader thread still running, stopping it first");
        m_running = false;
        m_thread->join();
        m_thread.reset();
    }

    ALOGI("[MIDI_IN] Starting event reader thread");
    m_running = true;
    m_thread = std::make_shared<std::thread>([this]() {
        doProcess();
    });
}

void AndroidMidiInPort::stop()
{
    m_running = false;
    if (m_thread && m_thread->joinable()) {
        m_thread->join();
    }
    m_thread.reset();
}

void AndroidMidiInPort::doProcess()
{
    ALOGI("[MIDI_IN] Event reader thread started, tid=%d", (int)gettid());

    uint8_t buffer[MIDI_BUFFER_SIZE];
    int32_t opcode;
    size_t dataSize;
    int64_t timestampNs;
    uint64_t msgCounter = 0;

    while (m_running.load() && m_outputPort) {
        //! AMidiOutputPort_receive blocks until data is available or timeout
        ssize_t numMessages = AMidiOutputPort_receive(
            m_outputPort,
            &opcode,
            buffer,
            MIDI_BUFFER_SIZE,
            &dataSize,
            &timestampNs
        );

        if (numMessages < 0) {
            ALOGE("[MIDI_IN] AMidiOutputPort_receive error: %zd", numMessages);
            std::this_thread::sleep_for(std::chrono::milliseconds(10));
            continue;
        }

        if (numMessages == 0 || dataSize == 0) {
            //! No data, brief sleep to avoid busy-waiting
            std::this_thread::sleep_for(std::chrono::milliseconds(1));
            continue;
        }

        //! NOTE: AMidiOpcode 只有两种: AMIDI_OPCODE_DATA(1) 和 AMIDI_OPCODE_FLUSH(2)。
        //! 只有 DATA 类型才包含标准 MIDI 数据,FLUSH 类型的 buffer 内容不是
        //! 标准 MIDI 数据,直接解析会导致误判(如产生重复 NoteOn)。
        if (opcode != 1 /* AMIDI_OPCODE_DATA */) {
            ALOGI("[MIDI_IN] Skipping non-DATA opcode=%d (dataSize=%zu)", opcode, dataSize);
            continue;
        }

        ++msgCounter;

        //! NOTE: AMidiOutputPort_receive 每次调用只返回一条 MIDI 消息。
        //! 实测发现某些 MIDI 设备(如 Jieli Technology SINCO#212)的 AMidi
        //! 缓冲区可能包含重复的字节(如同一 NoteOn 出现两次),如果用
        //! while 循环遍历整个 buffer,会导致同一事件被发送两次,产生
        //! "按一次键出现两个音"的 bug。
        //! 修复方案:只解析 buffer 中的第一条完整消息,忽略多余字节。
        ALOGI("[MIDI_IN] RECV[#%llu tid=%d]: opcode=%d dataSize=%zu bytes",
              (unsigned long long)msgCounter, (int)gettid(), opcode, dataSize);

        if (dataSize == 0) {
            continue;
        }

        uint8_t status = buffer[0];
        if (status < 0x80) {
            //! Running status or invalid - skip
            continue;
        }

        uint8_t statusByte = status & 0xF0;
        int data1 = 0, data2 = 0;

        switch (statusByte) {
        case 0x80: //! Note Off
        case 0x90: //! Note On
        case 0xA0: //! Polyphonic Pressure
        case 0xB0: //! Control Change
        case 0xE0: //! Pitch Bend
            if (dataSize >= 3) {
                data1 = buffer[1];
                data2 = buffer[2];
                //! NOTE: Note On with velocity 0 is equivalent to Note Off
                //! in MIDI standard. Convert it here so Event::fromMIDI10Package
                //! creates a proper NoteOff event.
                if (statusByte == 0x90 && data2 == 0) {
                    status = 0x80 | (status & 0x0F);
                }
            }
            break;
        case 0xC0: //! Program Change
        case 0xD0: //! Channel Pressure
            if (dataSize >= 2) {
                data1 = buffer[1];
            }
            break;
        case 0xF0: //! System messages
            if (status >= 0xF8) {
                //! System Realtime (1 byte: Clock, Start, Stop, etc.)
            } else if (status == 0xF1 || status == 0xF3) {
                if (dataSize >= 2) {
                    data1 = buffer[1];
                }
            } else {
                //! Skip system exclusive
                continue;
            }
            break;
        default:
            continue;
        }

        //! Pack into 32-bit MIDI 1.0 word (same format as ALSA)
        uint32_t midiData = static_cast<uint32_t>(status)
                          | (static_cast<uint32_t>(data1) << 8)
                          | (static_cast<uint32_t>(data2) << 16);

        //! Convert to UMP event and upgrade to MIDI 2.0
        Event e = Event::fromMIDI10Package(midiData);
        e = e.toMIDI20();

        //! DEBUG: 记录每个 MIDI 事件的原始字节和解析结果
        {
            uint8_t origStatus = (midiData & 0xFF);
            uint8_t origData1 = (midiData >> 8) & 0xFF;
            uint8_t origData2 = (midiData >> 16) & 0xFF;
            ALOGI("[MIDI_IN] RAW[#%llu tid=%d]: status=0x%02X data1=%d data2=%d -> opcode=%d note=%d vel=%d",
                  (unsigned long long)msgCounter, (int)gettid(),
                  origStatus, origData1, origData2,
                  (int)e.opcode(), e.note(), e.velocity());
        }

        if (e) {
            tick_t tick = static_cast<tick_t>(timestampNs / 1000); //! Convert ns to us
            m_eventReceived.send(tick, e);
        }
    }

    ALOGI("[MIDI_IN] Event reader thread stopped");
}

void AndroidMidiInPort::startDeviceDiscovery()
{
    //! NOTE: Device discovery uses MidiManager's DeviceCallback.
    //! For simplicity, we rely on polling availableDevices() when needed.
    //! A full implementation would register a MidiManager.DeviceCallback via JNI
    //! to get notified when devices are connected/disconnected.
    ALOGI("[MIDI_IN] Device discovery started (polling mode)");
}

void AndroidMidiInPort::stopDeviceDiscovery()
{
    ALOGI("[MIDI_IN] Device discovery stopped");
}
