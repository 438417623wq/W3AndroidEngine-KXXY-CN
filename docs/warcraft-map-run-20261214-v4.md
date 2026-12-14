# 魔兽地图兼容推进 — 第四轮：compat 板块落地（2026-12-14 夜）

本轮把前三轮散落的兼容代码收进一个板块，并让它自己产出"这张图还缺什么"。承接
`docs/warcraft-map-run-20261214-v3.md`（第三轮）。契约文档：`docs/compat-board.md`。

## 版本

- **0.5.915 / versionCode 5915**，已装机
- 回归 11 个测试类 49 项全过（`compat2.log`）；`core:jar` + `android:assembleDebug` 成功
- 全部改动仍在工作区，未提交、未上传

## 改了什么

### 新增板块 `core/src/com/etheller/warsmash/compat/`（12 个文件）

| 文件 | 说明 |
|---|---|
| `CompatModule` | 唯一入口，`Jass2` 只剩一行 `CompatModule.install(...)` |
| `CompatContext` | 家族上下文：`add` / `stubNative` / `silentNative` / `meleeUI()` |
| `NativeFamily` | 家族接口（`id` / `provides` / `register`） |
| `BitStringFamily`（`bits`） | 23 个：位运算、浮点位转换、`DzGetColor`、`JNString*` |
| `DzApiFamily` | 61 个：账户与服务器值、sync、单位与选区、窗口与时钟、云端查询、内存写空实现 |
| `ExFamily` | 7 个：`EXExecuteScript` 与运行时写能力数据（全部空实现，理由写在类注释） |
| `XFamily` | 3 个：`X_EnableCrashDump` / `X_TriggerRegisterPlayerUnitEventSimple` / `X_RefreshCommandBar` |
| `Stub` `CompatReport` `MapProfile` `CompatProfiles` `Arguments` | 空实现台账、会话报告、地图档案、参数转换 |

共 **94 个平台调用**按家族登记（`bits` 23 / `dz` 61 / `ex` 7 / `x` 3），原来是 553 行一个类里的 74 个 `add()`。

### 删除

- `core/src/com/etheller/warsmash/parsers/jass/PlatformNatives.java`（内容全部迁入板块，逻辑逐行保留）
- `Jass2` 的调用点、`MapScriptNatives.provides` 改为走 `CompatModule`

### 新增缺口通道

- `shared/src/com/etheller/warsmash/util/NativeGapSink.java`：解释器在下层，看不见引擎的报告，用一个 sink 桥
- `NativeJassFunction.checkNativeExists` 在打日志前调用它（1 行），于是"声明了但没有代码"的 native 会被计数

### 报告

`compat-report.json`（Android：`/data/user/0/com.warsmash.KXXY/files/`，日志里会打路径）：
地图名（去掉颜色码）、匹配到的 profile、各家族注册数、**被真正调用过的空实现**及原因、**gaps（声明了没代码的名字）**。
第一次遇到空实现就写一次，进程被杀也留得下；正常退出写最终计数并汇总一行日志。

### 地图工具链入库

`.cache/kk-map-compat` → `tools/mapcompat/`：`restore/convert.py`、`restore/probe.py`、
`inspect/{mpqr.js,reader.cjs,check-pack.cjs}`、`maps.json`（四张图的源哈希 / 还原方式 / 指令数 / 验证）、`README.md`。
外部依赖（`devos-map-doctor` 的只读 checkout）不入库，README 写下载位置。

## 实测（0.5.915，装机）

| 地图 | profile 匹配 | 报告 | 画面 |
|---|---|---|---|
| 军团5 | `kk-legion` | 家族 94；空实现只列被调过的 2 个（`EXSetAbilityDataString` 6 次、`DzTriggerClearEvents` 1 次）；gaps 10 个 | 进图到第 1 波，金币 400、英雄 Lv1、HUD/摇杆正常，零崩溃 |
| 僵尸岛 | `kk-zombie` | 空实现 `X_EnableCrashDump` 1 次、`EXExecuteScript` 18 次；gaps 6 个 | 进图，英雄 Lv1 296HP、存活计时、背包面板正常，零崩溃 |

顺手修的两个问题：
1. 地图名带 `|cFFFFFF00军|r...` 颜色码，导致 `军团战争` 匹配不上（第一版报告是 `generic`）→ 匹配前剥掉颜色码。
2. 报告里空实现原来把所有"注册但没被调用"的也算进去（12 个）→ 只列 `calls > 0`，汇报行同口径。

## 板块第一次产出的缺口清单

这是本轮最实用的结果——原来是 141k 行 logcat 里扒，现在是两份 JSON：

- 军团5：`EXSetEffectZ`(16) `EXSetUnitMoveType`(12) `DzSetUnitModel`(8) `EXEffectMatRotateZ`(8)
  `DzAPI_Map_IsRPGLadder` `DzAPI_Map_GetMatchType` `DzFixUnitEventMemoryLeak` `DzFrameGetPeonBar`
  `DzFrameEnableClipRect` `DzFrameEditBlackBorders`
- 僵尸岛：`DzFrameGetPeonBar`(7) `DzIsWindowMode`(2) `DzFrameSetUpdateCallbackByCode` `DzEnableWideScreen`
  `DzFrameEnableClipRect` `DzFrameSetClip`

分类：窗口/边框/剪辑类 6 个（纯外观，可空实现）、单位模型与移动类型 3 个（要模拟层钩子）、
特效矩阵 2 个（要 effect 层）、云端查询 2 个（单机无意义）。**下一轮按这个顺序补，不再猜。**

## 未做 / 下一步

1. 上面 10 个缺口按分类补；窗口类先补成空实现消告警，模型/特效类要么真做要么登记进台账。
2. `FrameNatives` 里的 15 个 Dz 帧调用仍在原地（依赖 Blz 帧注册表与存档字段），已在
   `docs/compat-board.md` 的例外清单里写清搬动前置条件。
3. 刷魂环 / 西方8 本轮未重测（第三轮结论仍有效，本轮改动不影响它们：家族与调用一一对应）。
4. `-Dwarsmash.compat=off|strict`、`-Dwarsmash.compat.profile=` 三个开关只有单元测试覆盖，未在真机验证。

## 红线（未变）

不 push、不上传；`artifacts/War3-Promo.zip` 不动；`.workbuddy/` 不删；原图不改写。
