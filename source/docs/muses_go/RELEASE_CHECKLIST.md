# 发布前自检清单

每次对外发布（打 tag、上传 Release）前逐项确认。

## 1. 源码完整性（GPL-3.0 强制要求）

- [ ] Release 中附带的 APK/AAB，与本仓库某个明确 tag 的源码**一一对应**
- [ ] tag 已推送，且 Release 说明中给出对应 tag / commit 链接
- [ ] `docs/muses_go/ANDROID_BUILD.md` 中的版本号、依赖版本与本次构建实际一致
- [ ] 从干净克隆按文档能走通构建流程（至少验证 CMake 配置阶段成功）
- [ ] `UPSTREAM.md` 中的上游基线 commit 与当前源码一致

## 2. 许可与声明

- [ ] `LICENSE.txt` 未被修改（GPL-3.0 + 字体例外）
- [ ] `COPYRIGHT.md` 版权年份与贡献者信息更新
- [ ] `NOTICE.md` 第三方清单与实际打包内容一致（Qt 版本、音色库、字体）
- [ ] 新增源文件均带 GPL-3.0 SPDX 许可头
- [ ] 应用内「关于」页面显示上游归属、GPL-3.0 与源码地址
- [ ] README 与 Release 说明包含「非官方、商标不属本项目」的免责声明

## 3. 隐私与机密

- [ ] 仓库内无 `*.jks` / `*.keystore` / `*.key` / `local.properties` / `env.ps1`
- [ ] 无签名口令、API Key、Token
- [ ] 无本机绝对路径（`d:\...`、`C:\Users\...`）与开发者用户名
- [ ] 截图中无个人信息、无他人乐谱内容、无设备序列号
- [ ] 崩溃日志、logcat、UI dump 未入库

## 4. 构建与产物

- [ ] `git status --porcelain` 为空（无未忽略的构建产物）
- [ ] 无 >100MB 的单文件（GitHub 限制），无需 Git LFS
- [ ] Release APK 已用正式密钥签名，`versionCode` / `versionName` 已递增
  （`android_qt/AndroidManifest.xml`）
- [ ] 密钥库在仓库之外妥善备份；CI 使用 Secrets 注入

## 5. 真机回归

- [ ] 全新安装启动无崩溃；覆盖安装保留数据
- [ ] 新建乐谱、音符输入（手指 / 手写笔）、双指缩放
- [ ] 菜单栏、下拉框、弹窗、对话框命中正确，无坐标偏移
- [ ] 混音器、钢琴键盘、符号面板可用
- [ ] 保存 / 另存 / 导出 PDF；从文件管理器与聊天工具打开 `.mscz`
- [ ] 多标签页切换后界面状态正常
- [ ] OTG MIDI 键盘输入（Android 10+ 设备）
- [ ] 至少覆盖 2 种屏幕尺寸 / DPI 的设备

## 6. 文档与发布说明

- [ ] `CHANGELOG.md` 已补本次版本条目（含社区贡献者致谢）
- [ ] Release 说明列出：版本号、上游基线、支持的 ABI 与最低系统版本、已知问题
- [ ] Release 说明重申 GPL-3.0 与源码获取方式
- [ ] 仓库 About / Topics / License 元数据正确（License 应识别为 GPL-3.0）

---

## 附：首次推送到 GitHub

本仓库已完成 `git init` 与首个 initial commit（分支 `main`）。推送步骤：

1. 在 GitHub 上新建**空**仓库（不要勾选自动创建 README / LICENSE / .gitignore），
   建议命名 `muses_go`，可见性 Public。
2. 关联远端并推送：

   ```bash
   git remote add origin https://github.com/<your-account>/muses_go.git
   git push -u origin main
   ```

   仓库约 550 MB / 1.4 万文件，首次推送耗时较长；若网络中断可重试，
   或改用 SSH 远端（`git@github.com:<your-account>/muses_go.git`）。

3. 仓库设置建议：
   - **About**：`Unofficial Android port of MuseScore Studio (GPL-3.0)`
   - **Topics**：`musescore` `android` `qt6` `music-notation` `gpl-3` `stylus` `midi`
   - **License**：GitHub 会依据 `LICENSE.txt` 识别为 GPL-3.0；若未识别，可在仓库设置中确认
   - 关闭 Wiki / Projects（如无需要），开启 Issues
   - Branch protection：保护 `main`，要求 PR 合并
   - Actions：默认仅 `workflow_dispatch` 触发，不会自动跑失败的流水线

4. 发布 Release：
   - 打 tag（如 `v1.0.2`）并推送：`git tag v1.0.2 && git push origin v1.0.2`
   - 上传已签名的 APK
   - Release 说明中给出对应 tag 链接，明确「源码与二进制一致」，重申 GPL-3.0

5. 后续同步上游：见 [`UPSTREAM.md`](../../UPSTREAM.md)。

