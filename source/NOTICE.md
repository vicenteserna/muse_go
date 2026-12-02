# 第三方组件与素材清单 / Third-Party Notices

muses_go 本身以 GPL-3.0 授权（见 [`LICENSE.txt`](LICENSE.txt) 与 [`COPYRIGHT.md`](COPYRIGHT.md)）。
下列组件与素材归各自作者所有，按其各自协议使用与分发。

## 1. 上游源码

| 组件 | 作者 | 协议 | 说明 |
|---|---|---|---|
| MuseScore Studio | MuseScore Limited and others | GPL-3.0 | 本仓库绝大部分源码来自上游 4.5.2（commit `ac9d3bc`），muses_go 的移植改动叠加于其上 |

上游自带的 `thirdparty/`、`src/framework/*/thirdparty/` 等目录内的第三方库
（FluidSynth、intervaltree、beatroot、dtl、rtf2html、bww2mxml 等）沿用上游随附的
许可文件，未作改动，详见各目录内的 `LICENSE` / `COPYING` / `README`。

## 2. 运行时依赖（不随本仓库分发源码）

| 组件 | 版本 | 协议 | 说明 |
|---|---|---|---|
| Qt for Android | 6.7.3（开发所用） | LGPL-3.0 / GPL-3.0 | 以动态库形式与应用一同打包（`libQt6*.so`）。Qt 的完整源码可从 https://download.qt.io 获取。使用 LGPL-3.0 条款分发时，用户有权替换 Qt 库版本 |
| Android SDK / NDK | SDK API 34、NDK 26.3.11579264 | Android SDK/NDK 许可协议 | 仅用于构建，不随源码分发 |
| Gradle / AGP | Gradle 8.7 | Apache-2.0 | 仅用于构建 |

## 3. 音色库（SoundFont）

| 文件 | 作者 | 协议 | 许可文件 |
|---|---|---|---|
| `share/sound/MS Basic.sf3` | MuseScore Limited / S. Christian Collins 等 | 见许可文件 | `share/sound/MS Basic_License.md` |
| `share/sound/FluidR3Mono_GM.sf3` | Frank Wen 等（FluidR3 Mono 整理版） | 见许可文件 | `share/sound/FluidR3Mono_License.md` |
| `share/sound/GeneralUser-GS.sf2` | S. Christian Collins（1997-2025） | GeneralUser GS License v2.0（宽松，允许在软件项目中使用与再分发） | `share/sound/GeneralUser-GS_License.txt` |

GeneralUser GS 由 muses_go 额外引入（上游不含），用作 Android 端默认音色库。
它**不受** GPL-3.0 约束，按其自身协议随附分发。

## 4. 字体

`fonts/` 目录内的字体（Leland、Edwin、MusicalSymbols 等）沿用上游协议；
其中 GNU FreeFont 系列适用 `LICENSE.txt` 中的字体例外条款：在文档中嵌入未修改的
字体不会导致该文档被 GPL 传染。

## 5. 参考与致谢

- [Krita](https://invent.kde.org/graphics/krita) 的 Android / Qt 打包与 CI 方案，
  为本项目的 `androiddeployqt` 绕过策略与 `.so` 处理流程提供了关键参考（Krita 为 GPL 项目，
  本项目未复制其源码，仅参考其构建思路）。
- Qt for Android 的 `QtLoader` / `QtActivity` 行为分析（Qt LGPL-3.0 源码）。
- 所有向 muses_go 反馈问题、参与测试的社区成员。

## 6. 商标

"MuseScore" 与 "MuseScore Studio" 是 MuseScore Limited 的商标；"Android" 是 Google LLC 的商标；
"Qt" 是 The Qt Company 的商标。本项目为非官方第三方移植，与上述权利人无隶属或背书关系。
