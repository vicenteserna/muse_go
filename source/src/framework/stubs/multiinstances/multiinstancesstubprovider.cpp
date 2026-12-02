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
#include "multiinstancesstubprovider.h"

using namespace muse;
using namespace muse::mi;

// Project opening

bool MultiInstancesStubProvider::isProjectAlreadyOpened(const io::path_t&) const
{
    return false;
}

void MultiInstancesStubProvider::activateWindowWithProject(const io::path_t&)
{
}

bool MultiInstancesStubProvider::isHasAppInstanceWithoutProject() const
{
    return false;
}

void MultiInstancesStubProvider::activateWindowWithoutProject(const QStringList&)
{
}

bool MultiInstancesStubProvider::openNewAppInstance(const QStringList&)
{
    return false;
}

// Settings
bool MultiInstancesStubProvider::isPreferencesAlreadyOpened() const
{
    return false;
}

void MultiInstancesStubProvider::activateWindowWithOpenedPreferences() const
{
}

void MultiInstancesStubProvider::settingsBeginTransaction()
{
}

void MultiInstancesStubProvider::settingsCommitTransaction()
{
}

void MultiInstancesStubProvider::settingsRollbackTransaction()
{
}

void MultiInstancesStubProvider::settingsReset()
{
}

void MultiInstancesStubProvider::settingsSetValue(const std::string&, const Val&)
{
}

// Resources (files)
bool MultiInstancesStubProvider::lockResource(const std::string&)
{
    return true;
}

bool MultiInstancesStubProvider::unlockResource(const std::string&)
{
    return true;
}

void MultiInstancesStubProvider::notifyAboutResourceChanged(const std::string&)
{
}

async::Channel<std::string> MultiInstancesStubProvider::resourceChanged()
{
    return async::Channel<std::string>();
}

// Instances info
const std::string& MultiInstancesStubProvider::selfID() const
{
    static std::string id("stub");
    return id;
}

bool MultiInstancesStubProvider::isMainInstance() const
{
    return true;
}

std::vector<InstanceMeta> MultiInstancesStubProvider::instances() const
{
    //! NOTE: On Android (and other stub platforms), there is always exactly
    //! one instance — the current process. Returning an empty vector causes
    //! ApplicationActionController::restart()/quit() to take the multi-instance
    //! branch (quitAllAndRestartLast + QCoreApplication::exit), which on
    //! Android leaves the Activity in a half-dead state ("frozen" UI) because
    //! quitAllAndRestartLast is a no-op in the stub and the actual relaunch
    //! via `am start` (in BaseApplication::restart) is never called.
    //!
    //! By returning one instance, restart()/quit() correctly take the
    //! single-instance path: application()->restart() (which calls
    //! `am start`) for restart, and QCoreApplication::exit() for quit.
    static std::vector<InstanceMeta> v;
    if (v.empty()) {
        InstanceMeta self;
        self.id = "self";
        self.isServer = true;
        v.push_back(std::move(self));
    }
    return v;
}

async::Notification MultiInstancesStubProvider::instancesChanged() const
{
    static async::Notification n;
    return n;
}

void MultiInstancesStubProvider::notifyAboutInstanceWasQuited()
{
}

// Quit for all

void MultiInstancesStubProvider::quitForAll()
{
}

void MultiInstancesStubProvider::quitAllAndRestartLast()
{
}

void MultiInstancesStubProvider::quitAllAndRunInstallation(const io::path_t&)
{
}
