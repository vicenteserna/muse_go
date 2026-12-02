muse_create_qml_module(muse_shortcuts_qml ALIAS muse::shortcuts_qml FOR muse_shortcuts STUB)

qt_add_qml_module(muse_shortcuts_qml
    URI Muse.Shortcuts
    VERSION 1.0
    QML_FILES
        Shortcuts.qml
    IMPORTS
        Muse.Ui
        Muse.UiComponents
)

fixup_qml_module_dependencies(muse_shortcuts_qml)
