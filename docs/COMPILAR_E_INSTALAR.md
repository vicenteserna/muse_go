# Compilar e instalar MuseScore GO desde una copia nueva

## Qué incluye esta carpeta

La carpeta es un paquete para Linux x86_64. Incluye la fuente 4.7.7 con las modificaciones actuales, Qt 6.7.3 (kits Android arm64 y host Linux), Android SDK 34 y Build Tools 34.0.0, NDK 26.3.11579264, CMake 3.31.6, JDK 17, OpenSSL Android, fuentes cacheadas de HarfBuzz/MNX y el APK que se probó en Xiaomi Pad 7.

No se copia el directorio de build anterior: contiene rutas absolutas y ocupa unos 17 GB. `build.sh --clean` crea uno nuevo en esta carpeta, fuera de `source/`.

## En un ordenador Linux x86_64

Instala en el sistema las herramientas anfitrión si faltan: Bash, Python 3, Git, rsync, pkg-config, tar/unzip y bibliotecas estándar de Linux. Copia la carpeta completa `muses_go` conservando sus subdirectorios. No importa dónde la ubiques: los scripts calculan las rutas desde su ubicación.

La primera compilación requiere conexión a Internet para que Gradle obtenga la distribución 8.3 y los plugins/dependencias Maven de Android. Esos archivos se guardan en `.gradle-user-home/` dentro del proyecto. Las fuentes Android Qt/NDK/JDK y las dependencias nativas de HarfBuzz y MNX ya están incluidas.

```bash
cd /ruta/a/muses_go
./build.sh --clean
```

El script configura CMake para `arm64-v8a` / Android API 29 y compila con cuatro trabajos simultáneos. En ordenadores con menos memoria, limita los trabajos así: `MUSES_GO_BUILD_JOBS=1 ./build.sh --clean`. Para situar los objetos de compilación fuera de la carpeta portable, define `MUSES_GO_BUILD_DIR`. El APK final queda en:

```text
dist/muses_go-4.7.7-debug.apk
```

Para instalarlo con ADB en una tablet conectada, depuración USB activada y autorizada:

```bash
./install.sh
```

## Limitaciones

- El toolchain incluido es Linux x86_64; no es una instalación para macOS ni Windows.
- Las dependencias Gradle se resuelven desde Internet la primera vez.
- ADB permite instalar en dispositivos Android, pero la primera conexión USB debe autorizarse en el dispositivo.
- El APK es de depuración, firmado con clave de depuración, no es una publicación de Play Store.
- Si se mueve el proyecto entre máquinas, se recomienda `./build.sh --clean`; así CMake no reutiliza rutas cacheadas.
