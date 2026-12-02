# MuseScore GO (`muses_go`)

Proyecto móvil basado en MuseScore Studio 4.7.7. Esta carpeta contiene una copia limpia del código fuente, las correcciones integradas, el toolchain Linux/Android usado para compilar, la caché de dependencias nativas, el APK compilado para Android y scripts para configurar, compilar e instalar desde cero.

## Estructura

- `source/`: código fuente 4.7.7 con las modificaciones actuales. Es la raíz CMake.
- `toolchain/`: Qt 6.7.3 (Android arm64 y host Linux), Android SDK 34, NDK 26.3.11579264, CMake 3.31.6, OpenSSL Android y JDK 17.
- `dependency-cache/`: fuentes usadas por CMake para HarfBuzz y MNX, de modo que no haya que volver a descargar esas dependencias.
- `.gradle-user-home/`: distribución de Gradle y caché usada por el empaquetado Android; la primera vez aún puede requerir Internet para dependencias Maven.
- `build/`: se crea localmente al compilar; se mantiene fuera de `source/`.
- `dist/muses_go-4.7.7-debug.apk`: APK generado por el build limpio.
- `docs/`: guía técnica y resultados de pruebas funcionales.

## Requisitos del ordenador

Paquete preparado para **Linux x86_64**. El SDK, NDK, Qt, CMake, Ninja y JDK van incluidos y las rutas de compilación son relativas a esta carpeta. El sistema anfitrión todavía necesita herramientas básicas (`bash`, `tar`, `unzip`, `rsync`, `python3`, `git`, `pkg-config`) y bibliotecas de ejecución Linux para Qt/Java. La primera compilación puede requerir Internet para que Gradle 8.3 descargue su distribución y los artefactos Maven de Android.

En Debian/Ubuntu, el script `./install-linux-deps.sh` instala el conjunto de paquetes anfitrión documentado. En otras distribuciones instala el equivalente antes de compilar.

Para otra arquitectura/OS hay que instalar el toolchain correspondiente; estas copias binarias son Linux x86_64.

## Compilación limpia

Desde cualquier ubicación:

```bash
cd /ruta/a/muses_go
./build.sh --clean
```

La primera compilación tarda bastante y puede usar varios GB de memoria y almacenamiento temporal. El script usa cuatro trabajos simultáneos; en un ordenador con menos memoria se puede reducir, por ejemplo `MUSES_GO_BUILD_JOBS=1 ./build.sh --clean`. Para guardar los objetos de compilación fuera del proyecto, define `MUSES_GO_BUILD_DIR`. El APK generado queda en `dist/muses_go-4.7.7-debug.apk`.

Para compilar de forma incremental, ejecutar `./build.sh` sin `--clean`.

## Instalación en Android

Con una tablet o teléfono conectado por USB y la depuración USB autorizada:

```bash
./install.sh
```

El script instala el APK y abre MuseScore GO. También se puede instalar manualmente desde `dist/muses_go-4.7.7-debug.apk`.

## Cambios y pruebas

Los cambios específicos de esta adaptación incluyen compatibilidad del shell Android con los docks QML, Mixer, exportación de MP3, selección/importación de MusicXML desde SAF, recepción de archivos XML mediante `ACTION_VIEW` y ajuste táctil en diálogos. La aplicación se identifica visualmente como MuseScore GO y el APK declara versión 4.7.7. El identificador Android es `com.hodtech.muses_go`; Android la instalará como una app independiente de la app anterior. La configuración privada de la instalación previa no se migra automáticamente. Las pruebas y limitaciones están descritas en `docs/PRUEBAS_2026-12-02.md`.

## Nota sobre Git y traslado

Este proyecto inicia su propio historial Git desde la instantánea 4.7.7; la copia anterior tenía un `.git` enlazado a un worktree temporal ya eliminado, así que no se pudo recuperar su historial. No se ha configurado un remoto. Para trasladar el paquete compilable, copia la carpeta completa: `toolchain/`, `dist/` y `.gradle-user-home/` están excluidos del control de versiones para no subir varios GB. Un `git clone` por sí solo obtiene el código y scripts, pero no esas herramientas ni el APK.
