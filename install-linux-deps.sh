#!/usr/bin/env bash
set -euo pipefail

if ! command -v apt-get >/dev/null 2>&1; then
    echo "Este instalador cubre distribuciones Debian/Ubuntu con apt-get. Consulta docs/COMPILAR_E_INSTALAR.md para otros Linux." >&2
    exit 2
fi

sudo apt-get update
sudo apt-get install -y \
    build-essential coreutils curl git pkg-config python3 rsync tar unzip zip \
    libasound2 libdbus-1-3 libfontconfig1 libfreetype6 libgl1 libglib2.0-0 \
    libice6 libsm6 libx11-6 libx11-xcb1 libxcb-cursor0 libxcb-icccm4 \
    libxcb-image0 libxcb-keysyms1 libxcb-randr0 libxcb-render-util0 \
    libxcb-shape0 libxcb-shm0 libxcb-sync1 libxcb-xfixes0 libxcb-xinerama0 \
    libxcb-xkb1 libxext6 libxkbcommon0 libxkbcommon-x11-0 libxrender1 \
    libxtst6 zlib1g
