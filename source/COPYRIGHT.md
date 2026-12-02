# 版权与授权说明 / Copyright and Licensing

muses_go — MuseScore Studio 的 Android 移植解决方案

```
Copyright (C) 2026 muses_go contributors
Copyright (C) 1999-2025 MuseScore Limited and others
```

## 授权

muses_go 是 [MuseScore Studio](https://github.com/musescore/MuseScore) 的衍生作品，
与上游采用**同一协议** —— GNU General Public License version 3（GPL-3.0），
完整条款见仓库根目录的 [`LICENSE.txt`](LICENSE.txt)（其中同时包含上游对随附字体的
GNU FreeFont 例外条款）。

这意味着：

- 你可以自由地使用、研究、修改和再分发本项目的源代码与二进制。
- 任何再分发（包括分发 APK / AAB）都必须以 GPL-3.0 继续授权，并向接收者提供
  **对应版本的完整源代码**（或按 GPL-3.0 第 6 节提供获取源代码的书面承诺）。
- 修改后的版本必须标注修改事实，且不得附加与 GPL-3.0 冲突的额外限制。
- 本程序不提供任何担保，详见 `LICENSE.txt` 中的免责声明。

## 上游基线

| 项目 | 值 |
|---|---|
| 上游仓库 | https://github.com/musescore/MuseScore |
| 上游基线 commit | `ac9d3bc` |
| 上游版本系列 | MuseScore Studio 4.5.2 |
| 上游协议 | GPL-3.0 |

上游改动范围、如何与上游对照 diff、如何同步新版本，见 [`UPSTREAM.md`](UPSTREAM.md)。

## 第三方组件

本仓库包含或在运行时依赖若干第三方组件与素材，它们各自遵循自己的协议
（Qt、FluidSynth、字体、音色库等）。清单见 [`NOTICE.md`](NOTICE.md)。

## 商标声明

"MuseScore" 及其图形标识是 MuseScore Limited 的商标。muses_go 是**非官方**的
第三方移植项目，与 MuseScore Limited 无隶属关系，未获其背书。上游商标在本项目中
仅用于指明代码来源这一事实性描述。
