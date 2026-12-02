/*
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * muses_go - Android port of MuseScore Studio
 * https://github.com/musescore/MuseScore (upstream, GPL-3.0)
 *
 * Copyright (C) 2026 muses_go contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License version 3 as
 * published by the Free Software Foundation.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.hodtech.muses_go.midi;

import android.media.midi.MidiDevice;
import android.media.midi.MidiDeviceInfo;
import android.media.midi.MidiManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Helper class to synchronously open an Android MIDI device.
 *
 * MidiManager.openDevice() is asynchronous, but AMidi NDK API requires
 * a MidiDevice object (not MidiDeviceInfo). This helper blocks until
 * the device is opened (or timeout).
 *
 * IMPORTANT: Uses a background HandlerThread instead of the main Looper
 * for the openDevice callback. If the caller is on the main thread and
 * uses the main Looper, a deadlock occurs: the main thread blocks on
 * latch.await() while the callback needs the main Looper to be dispatched.
 * HandlerThread breaks this cycle by delivering the callback on a
 * separate thread.
 */
public class MidiDeviceOpener {

    private static final String TAG = "MidiDeviceOpener";

    /**
     * Synchronously open a MIDI device.
     *
     * @param midiManager The system MidiManager
     * @param info        The MidiDeviceInfo to open
     * @param timeoutMs   Timeout in milliseconds (0 = no wait)
     * @return The opened MidiDevice, or null on failure/timeout
     */
    public static MidiDevice openDevice(MidiManager midiManager, MidiDeviceInfo info, long timeoutMs) {
        if (midiManager == null || info == null) {
            return null;
        }

        final MidiDevice[] result = { null };
        final CountDownLatch latch = new CountDownLatch(1);

        // Use a background HandlerThread so the openDevice callback is NOT
        // delivered on the main Looper. If connect() is called on the main
        // thread, using the main Looper for the callback creates a deadlock:
        // main thread blocks on latch.await(), but the callback needs the main
        // Looper to be processed. HandlerThread breaks this cycle.
        HandlerThread handlerThread = new HandlerThread("MidiDeviceOpener");
        handlerThread.start();
        Handler handler = new Handler(handlerThread.getLooper());

        midiManager.openDevice(info, new MidiManager.OnDeviceOpenedListener() {
            @Override
            public void onDeviceOpened(MidiDevice device) {
                result[0] = device;
                latch.countDown();
            }
        }, handler);

        try {
            if (timeoutMs > 0) {
                latch.await(timeoutMs, TimeUnit.MILLISECONDS);
            } else {
                latch.await();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            handlerThread.quitSafely();
        }

        return result[0];
    }
}
