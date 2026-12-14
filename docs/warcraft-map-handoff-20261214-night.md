# 交接文档 — 魔兽地图兼容推进（2026-12-14 深夜，第四份）

本文件是最新交接。前序：`docs/warcraft-map-handoff-20261214.md`、`docs/warcraft-map-handoff-20261214-late.md`（其任务均已完成）。本轮详细记录见 `docs/warcraft-map-run-20261214-v3.md`。

## 环境（接手前先核对）

- 仓库：`F:\War3 cn`（工作目录，所有改动**只在工作区，未提交、严禁任何上传/push 动作**）
- 魔兽启动目录：`F:\KKKKKKKK\Warcraft III：Frozen Throne`（KK 对战平台已运行，可用它启动原版魔兽做对照）
- 手机：adb `192.168.1.3:5555`，包名 `com.warsmash.KXXY`
  - adb：`.cache/android-sdk/platform-tools/adb.exe`（**shell 命令必须加 `MSYS_NO_PATHCONV=1` 前缀**）
- 构建：`.cache/gradle-home/wrapper/dists/gradle-9.9.0-bin/k7t1gqg1ujh3kgq8oiu7hqi4/gradle-9.9.0/bin/gradle.bat --no-daemon --console=plain -g .cache/gradle-home --offline -I tools/local-build.init.gradle`
- 测试命令模板：上面 gradle 命令 + `:core:test --tests '*PlatformInputTest' --tests '*PlatformFramesTest' --tests '*CPlayerMouseEventTest' --tests '*FrameUnregisterTest' --tests '*FrameNativesSaveTest' --tests '*MPQArchiveTest' --tests '*DataTableSlkTest' --tests '*MapScriptNativesTest' --tests '*CUnitDataHeaderTest' --tests '*MpqDataSourceReadTest' :core:jar`
- 手机启动地图（**统一带自动应答对话框**）：
  `MSYS_NO_PATHCONV=1 <adb> -s 192.168.1.3:5555 shell "am force-stop com.warsmash.KXXY; am start -n com.warsmash.KXXY/com.etheller.warsmash.android.AndroidLauncher --es loadfile /sdcard/Android/data/com.warsmash.KXXY/files/custom/Maps/Custom/<地图名>.w3x --es testprofile KKCompatibility --es dialogauto 常规"`
- 手机上四张地图：`KK-west.w3x`、`KK-legion.w3x`、`KK-zombie.w3x`、`KK-SoulRing.w3x`
- 截图工具：`node .cache/kk-map-compat/shots/shrink.js <src> <dst> <倍数>`、`crop.js <src> <dst> x y w h <放大倍数>`（无 PIL/ImageMagick）
- 触控方案：设备 `files/warsmash.ini` 的 `[Touch] ControlScheme=Rpg`（RPG 摇杆 + 攻击键 + 英雄包）。**这是当前用户选择的方案，别改回 Mouse**，否则 RPG 图没有摇杆。摇杆中心约 (310,756)，屏幕 2400×1080。

## 当前版本状态

- **0.5.914 / versionCode 5914**，已装到手机
- 回归测试 10 类全过；`core:jar` + `android:assembleDebug` 成功
- 全部改动未提交（工作区）

## 本轮（0.5.914）改动

1. `DzSetUnitMissileModel` 受控空实现（军团5 唯一残余告警，144 次）；顺带 `DzTriggerClearEvents` 空操作注册。
2. Android 启动器新增 `--es dialogauto <first|last|序号|文字片段>`，接桌面 `-Dwarsmash.dialogAuto`；自动跑图可过地图脚本对话框。
3. `MeleeUIInput.scriptDialogClick`：控制被过场关闭时，ScriptDialog 框上的点击仍生效（原版行为），附一次性诊断日志。

## 四图当前深度

- **军团5**：战斗全通。无人值守到第 35 波、击杀/收入/双国王血量/波次状态机均正常，长会话零 WARN/ERROR。证据 `legion4-*.png/log`。
- **僵尸岛**：对话框自动应答 → 进游戏 → 模式确认、存活计时、杀敌 0/60、波次播报、HUD 正常；敌波会打穿基地（失败流程可用）。**正面交战未测**（导航成本高）。
- **刷魂环**：选英雄 → 进世界 → 摇杆移动/镜头跟随 → 签到面板（Dz 帧点击有效，奖励掉落）→ 波次 → 失败结算 → 记分画面。零告警零崩溃。
- **西方8**：开场过场（字幕）→ 8 人英雄网格 → **双击卡片确认部署** → 正式地图（5/8）→ 摇杆移动、技能栏、成就提示、HUD 正常。零告警零崩溃。

## 已知遗留（不阻塞进游戏）

- 军团5 `EXExecuteScript` 受控空返回（KK 定制 Lua VM，字节码头不同，短期无解）
- `DzSetUnitMissileModel` 只接受不换模型（渲染侧运行时换弹道需要新钩子）
- 三张 RPG 图的**怪物正面战斗**、波次压力曲线、升级/装备、军团5 通关结局均未验证

## 关键经验

1. 自动跑图带 `dialogauto`；手动点点不灵时多为 adb 合成点击失效，人工点击可过。
2. 西方8 英雄卡片**双击**才确认部署（单击只是预览）。
3. RPG 图靠 `warsmash.ini [Touch] ControlScheme=Rpg` 才有摇杆。
4. 看截图一次一张（缩小到 1200×540），细节用 crop 3 倍，避免上下文爆掉。

## 交付物

- 记录：`docs/warcraft-map-run-20261214-v2.md`（第一/二轮）、`docs/warcraft-map-run-20261214-v3.md`（第三轮）
- 证据：`.cache/kk-map-compat/{legion4,zombie4,soul7,west2}-*`、`dist/2026-12-14-maps/`
- APK：`android/build/outputs/apk/debug/android-debug.apk`

## 红线

- **不要 push、不要上传 GitHub、不要有任何上传动作**
- 不要动 `artifacts/War3-Promo.zip`
- `.workbuddy/` 是项目数据，不要删
