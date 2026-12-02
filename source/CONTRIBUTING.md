If you would like to contribute, please see the [Contributing page](https://github.com/musescore/MuseScore/wiki/Contributing) on the GitHub Wiki. Thanks!

---

# 向 muses_go 贡献

以上是上游 MuseScore Studio 的贡献指引，代码风格与提交规范一并沿用。下面是 muses_go
（Android 移植）特有的约定。

## 提交前

1. 先按 [`docs/muses_go/ANDROID_BUILD.md`](docs/muses_go/ANDROID_BUILD.md) 完成一次
   本地构建，并在真机上验证；模拟器无法覆盖手写笔与 MIDI 场景。
2. 保持与上游代码风格一致（沿用上游 `.clangd`、代码规范与 4 空格缩进）。
3. 新增源文件请加 GPL-3.0 许可头（含 SPDX 标识），见现有 Android 相关文件。

## 改动范围约定

- 触控 / 手写笔 / 缩放相关改动集中在 `src/framework/uicomponents`、`src/framework/ui`、
  `src/notation/view`；改动前请阅读相邻代码的坐标换算注释，避免重复引入偏移问题。
- Android 平台专属实现放在 `*/platform/android/` 目录，不要在通用代码里做 `#ifdef` 堆叠。
- Manifest、图标、Java 侧代码改动放在 `android_qt/`；`android/` 是未完成的 PoC 骨架，
  除非明确要推进该路线，否则不必修改。
- 尽量不修改上游文件的公共接口；必须修改时在 PR 描述中说明原因，便于后续同步上游。
- 不要提交 `share/locale/*.qm`、构建产物、`local.properties`、签名密钥。
- 翻译改动只改 `.ts` 源文件；`.ts` 的全量变化请单独提交，与逻辑改动分开，便于 review。

## 真机回归清单

提交涉及输入 / 布局 / 保存的改动时，请至少覆盖：

- 手指与手写笔分别进行音符输入、选择、拖动
- 双指缩放（含输入模式下是否误触音符输入）
- 菜单栏、下拉框、弹窗、对话框的点击命中与坐标偏移
- 混音器、钢琴键盘、符号面板的滚动与操作
- 保存 / 另存 / 从文件管理器打开 `.mscz`
- 多标签页切换后的界面状态
- OTG MIDI 键盘输入（若手头有设备）

## 报告问题

请在 Issue 中提供：设备型号、Android 版本、屏幕尺寸与 DPI、muses_go 版本、
是否使用手写笔、复现步骤，以及诊断菜单导出的日志或 `adb logcat` 片段。
