import QtQuick
import "qrc:/Muse/UiComponents" as UiComponentsQml
import Muse.UiComponents

Rectangle {
    id: root

    property string text: ""

    color: ui.theme.backgroundPrimaryColor

    UiComponentsQml.StyledTextLabel {
        anchors.centerIn: parent
        text: root.text
    }
}
