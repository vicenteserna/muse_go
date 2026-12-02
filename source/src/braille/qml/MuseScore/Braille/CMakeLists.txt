muse_create_qml_module(braille_qml FOR braille)

qt_add_qml_module(braille_qml
    URI MuseScore.Braille
    VERSION 1.0
    SOURCES
        braillemodel.cpp
        braillemodel.h
    QML_FILES
        BrailleView.qml
    IMPORTS
        Muse.Ui
        Muse.UiComponents
)

fixup_qml_module_dependencies(braille_qml)
