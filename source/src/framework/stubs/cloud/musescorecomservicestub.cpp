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
#include "musescorecomservicestub.h"

#include "authorizationservicestub.h"

using namespace muse;
using namespace muse::cloud;

namespace muse::cloud {
static IAuthorizationServicePtr s_authorizationServiceStub = std::make_shared<AuthorizationServiceStub>();
}

IAuthorizationServicePtr MuseScoreComServiceStub::authorization()
{
    return s_authorizationServiceStub;
}

QUrl MuseScoreComServiceStub::scoreManagerUrl() const
{
    return QUrl();
}

ProgressPtr MuseScoreComServiceStub::uploadScore(QIODevice&, const QString&, cloud::Visibility, const QUrl&, int)
{
    return std::make_shared<Progress>();
}

ProgressPtr MuseScoreComServiceStub::uploadAudio(QIODevice&, const QString&, const QUrl&)
{
    return std::make_shared<Progress>();
}

RetVal<ScoreInfo> MuseScoreComServiceStub::downloadScoreInfo(const QUrl&)
{
    return RetVal<ScoreInfo>(make_ret(Ret::Code::NotSupported));
}

RetVal<ScoreInfo> MuseScoreComServiceStub::downloadScoreInfo(int)
{
    return RetVal<ScoreInfo>(make_ret(Ret::Code::NotSupported));
}

async::Promise<ScoresList> MuseScoreComServiceStub::downloadScoresList(int, int)
{
    return async::Promise<ScoresList>([](auto resolve, auto reject) {
        return reject(static_cast<int>(Ret::Code::NotSupported), "Cloud service not available");
    });
}

ProgressPtr MuseScoreComServiceStub::downloadScore(int, QIODevice&, const QString&, const QString&)
{
    return std::make_shared<Progress>();
}
