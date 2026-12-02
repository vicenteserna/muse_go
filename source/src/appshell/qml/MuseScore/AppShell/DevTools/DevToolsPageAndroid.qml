import QtQuick
import "qrc:/Muse/Dock"
import "qrc:/Muse/UiComponents" as UiComponentsQml
import Muse.UiComponents

DockPage {
    objectName: "DevTools"
    uri: "musescore://devtools"

    central: Item {
        Rectangle {
            anchors.fill: parent
            color: ui.theme.backgroundPrimaryColor
        }

        Column {
            anchors.centerIn: parent
            width: Math.min(parent.width - 48, 560)
            spacing: 12

            UiComponentsQml.StyledIconLabel {
                anchors.horizontalCenter: parent.horizontalCenter
                iconCode: IconCode.SETTINGS_COG
                font.pixelSize: 36
                color: ui.theme.fontPrimaryColor
            }

            UiComponentsQml.StyledTextLabel {
                width: parent.width
                text: qsTrc("appshell", "Developer tools are unavailable on Android")
                font: ui.theme.titleBoldFont
                horizontalAlignment: Text.AlignHCenter
                wrapMode: Text.WordWrap
            }
        }
    }
}
