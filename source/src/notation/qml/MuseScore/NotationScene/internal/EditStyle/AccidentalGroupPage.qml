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
import QtQuick 2.15
import QtQuick.Layouts 1.15

import MuseScore.NotationScene 1.0
import Muse.UiComponents 1.0
import Muse.Ui 1.0

Rectangle {
    anchors.fill: parent
    color: ui.theme.backgroundPrimaryColor

    AccidentalGroupPageModel {
        id: accidentalGroupPageModel
    }

    //! NOTE: 必须显式绑定 width: parent.width,否则 ColumnLayout 的宽度会依赖
    //!       子项的 implicitWidth。而 StyleToggleWithImage 内部的 StyledTextLabel
    //!       使用 Layout.fillWidth: true,它会尝试填充 ColumnLayout 的宽度。
    //!       这会形成一个布局反馈循环:文本换行→implicitHeight 变化→
    //!       implicitWidth 变化→文本重新换行→...在 Android 高 DPI 缩放下,
    //!       该循环无法收敛,导致窗口被拖动时疯狂抖动。
    //!       (与 FretboardsPage.qml 中的 ColumnLayout 写法保持一致)
    ColumnLayout {
        width: parent.width
        spacing: 12

        StyleToggleWithImage {
            id: followNoteOffset
            styleItem: accidentalGroupPageModel.accidFollowNoteOffset
            imageON: "accidentalImages/followOffset-ON.png"
            imageOFF: "accidentalImages/followOffset-OFF.png"
            text: qsTrc("notation", "Keep accidentals close to offset notes")
        }

        StyleToggleWithImage {
            id: keepSecondsTogether
            styleItem: accidentalGroupPageModel.keepAccidentalSecondsTogether
            imageON: "accidentalImages/secondsAdjacent-ON.png"
            imageOFF: "accidentalImages/secondsAdjacent-OFF.png"
            text: qsTrc("notation", "Pair accidentals on seconds")
        }

        StyleToggleWithImage {
            id: alignOctavesAcrossSubChords
            styleItem: accidentalGroupPageModel.alignAccidentalOctavesAcrossSubChords
            imageON: "accidentalImages/octaveSubchord-ON.png"
            imageOFF: "accidentalImages/octaveSubchord-OFF.png"
            text: qsTrc("notation", "Align accidentals an octave apart across subchords")
        }

        StyleToggleWithImage {
            id: alignOffsetOctaveAccidentals
            styleItem: accidentalGroupPageModel.alignOffsetOctaveAccidentals
            imageON: "accidentalImages/octaveOffset-ON.png"
            imageOFF: "accidentalImages/octaveOffset-OFF.png"
            text: qsTrc("notation", "Align accidentals on offset octaves")
        }
    }
}
