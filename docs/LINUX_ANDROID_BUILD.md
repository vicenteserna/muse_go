# Compilación Linux/Android de MuseScore GO

La guía reproducible y portable actual es [`COMPILAR_E_INSTALAR.md`](COMPILAR_E_INSTALAR.md). La compilación se ejecuta desde la raíz de la carpeta `muses_go` con `./build.sh --clean`; no debe reutilizarse un `CMakeCache.txt` de otro ordenador.

Versiones incluidas: MuseScore Studio 4.7.7, Qt 6.7.3, CMake 3.31.6, Android SDK/Build Tools 34.0.0, NDK 26.3.11579264, Gradle 8.3 y JDK 17. El target es Linux x86_64 → Android `arm64-v8a` / API 29+.
