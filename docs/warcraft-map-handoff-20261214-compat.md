# 交接文档 — compat 板块已落地（2026-12-14 深夜，第五份）

本文件是最新交接。前序：`docs/warcraft-map-handoff-20261214-night.md`（其任务已完成）。
本轮记录：`docs/warcraft-map-run-20261214-v4.md`。板块契约：`docs/compat-board.md`。

## 一句话

地图平台的兼容代码现在集中在 `core/src/com/etheller/warsmash/compat/`，加载地图就出一份
`compat-report.json` 告诉你"这张图还缺什么"。**以后所有地图兼容改动都放这个板块**，别再加到
`parsers/jass` 或 UI 类里（宿主类只允许加一行访问器，见契约的例外清单）。

## 环境（接手先核对）

- 仓库 `F:\War3 cn`，改动**只在工作区，未提交、严禁上传/push**
- 手机 adb `192.168.1.3:5555`，包 `com.warsmash.KXXY`，屏幕 2400×1080；adb 在 `.cache/android-sdk/platform-tools/adb.exe`，
  **shell 命令要加 `MSYS_NO_PATHCONV=1`**
- 构建：`.cache/gradle-home/wrapper/dists/gradle-9.9.0-bin/k7t1gqg1ujh3kgq8oiu7hqi4/gradle-9.9.0/bin/gradle.bat --no-daemon --console=plain -g .cache/gradle-home --offline -I tools/local-build.init.gradle`
- 触控方案：设备 `files/warsmash.ini` 的 `[Touch] ControlScheme=Rpg`（用户自己选的摇杆），**别改回 Mouse**
- 起图模板（带对话框自动应答）：
  `MSYS_NO_PATHCONV=1 <adb> -s 192.168.1.3:5555 shell "am force-stop com.warsmash.KXXY; am start -n com.warsmash.KXXY/com.etheller.warsmash.android.AndroidLauncher --es loadfile /sdcard/Android/data/com.warsmash.KXXY/files/custom/Maps/Custom/<地图>.w3x --es testprofile KKCompatibility --es dialogauto <按钮文字>"`
  （军团5 用 `单机`，僵尸岛用 `常规`）
- 取报告：`MSYS_NO_PATHCONV=1 <adb> ... shell "run-as com.warsmash.KXXY cat files/compat-report.json"`

## 当前版本

- **0.5.915 / 5915**，已装机
- 回归 11 类 49 项全过；`core:jar` + `android:assembleDebug` 成功
- 全部未提交

## 这一轮改了什么

1. 新建 `compat` 板块 12 个文件，94 个平台调用按 4 个家族登记（bits 23 / dz 61 / ex 7 / x 3）。
2. 删除 `parsers/jass/PlatformNatives.java`；`Jass2` 只留 `CompatModule.install(...)` 一行；
   `MapScriptNatives` 的声明检查改走 `CompatModule.provides`。
3. `shared` 加 `NativeGapSink`，`NativeJassFunction` 加 1 行，把"声明了没实现"接进报告。
4. 会话报告 `compat-report.json`：地图名（剥颜色码）、profile、家族计数、**被调过的**空实现、gaps。
5. 地图工具链入库 `tools/mapcompat/`（convert.py / probe.py / mpqr.js / reader.cjs / check-pack.cjs / maps.json / README）。

## 实测到哪

- 军团5：profile `kk-legion`，进图第 1 波、金币 400、英雄 Lv1、HUD 正常，零崩溃。
- 僵尸岛：profile `kk-zombie`，进图英雄 Lv1 296HP、存活计时、背包面板正常，零崩溃。
- 刷魂环、西方8 本轮未重测（改动与调用一一对应，第三轮结论仍有效）。

## 下一步（缺口已量化，不用再猜）

军团5 gaps：`EXSetEffectZ`(16) `EXSetUnitMoveType`(12) `DzSetUnitModel`(8) `EXEffectMatRotateZ`(8)
`DzAPI_Map_IsRPGLadder` `DzAPI_Map_GetMatchType` `DzFixUnitEventMemoryLeak` `DzFrameGetPeonBar`
`DzFrameEnableClipRect` `DzFrameEditBlackBorders`

僵尸岛 gaps：`DzFrameGetPeonBar`(7) `DzIsWindowMode`(2) `DzFrameSetUpdateCallbackByCode` `DzEnableWideScreen`
`DzFrameEnableClipRect` `DzFrameSetClip`

建议顺序：窗口/剪辑类（外观，可先空实现消告警）→ 云端查询类（单机无意义，登记台账）→
单位模型/移动类型/特效矩阵（要模拟层与 effect 层钩子，真做）。

## 红线

不 push、不上传、不改原图；不动 `artifacts/War3-Promo.zip`；`.workbuddy/` 不删。
