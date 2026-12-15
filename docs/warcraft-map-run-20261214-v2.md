# 四张魔兽地图本轮跑通记录

日期：2026 年 12 月 14 日（Asia/Shanghai）。接续 `docs/warcraft-map-handoff-20261214.md` 交接，本轮完成交接文档里的前三项优先修复，并把四张地图在手机上逐一跑通到可操作状态。

## 结论

四张地图在手机（22127RK46C，Android，包名 `com.warsmash.KXXY`）上均已越过此前的阻塞点，进入游戏并可操作：

| 地图 | 本轮结果 | 证据 |
|---|---|---|
| 我在魔兽刷魂环 | 模式→难度（辅助 N1）→进入世界，英雄 Lv1 显示、摇杆移动、镜头跟随 | `soul6-world.png`、`soul6-move.png` |
| 西方世界的劫难8 | 难度选择→过场剧情→正式游戏（命令卡、头像、小地图、单位与地形渲染） | `west2-after-tap.png`、`west2-scene2.png`、`west2-scene3.png`、`west2-move.png` |
| 军团战争5 | 载入→娱乐模式→游戏内（命令卡、技能子菜单、金币/木材/波次面板、先知 Lv1） | `legion2-mode.png`、`legion2-skill.png` |
| 我在僵尸岛搜打撤 | 模式选择→常用模式→游戏内（英雄、面板、小地图、摇杆移动、学习按钮） | `zombie2-start2.png`、`zombie2-mode2.png`、`zombie2-move.png` |

测试包版本 0.5.912 / 5912（`android/build/outputs/apk/debug/android-debug.apk`，覆盖安装，未卸载、未清数据）。

## 三处修复

### 1. 西方8 手机地形 TGA 解码（交接文档第 1 项）

崩溃点是 `TgaFile.readTGA` 里的 `new BufferedImage`，Android 没有 `java.awt`。`getAnyExtensionTexture` 早就有不依赖 AWT 的 TGA 分支（`findTgaInsteadOfBlp` + `TgaFile.readTGAPixels`），但返回字节的 `getAnyExtensionRgbaImage` 没有，于是地形贴图落到 `getAnyExtensionImageFixRGB` 的 AWT 后备分支。

- `core/src/com/etheller/warsmash/util/ImageUtils.java`
  - `getAnyExtensionRgbaImage` 在 BLP 之后增加 TGA 分支，用 `readTGAPixels` 的纯 ARGB 像素转成 RGBA 字节（颜色按存储值，`needsSRGBFix=false`，与 AWT 分支的 TGA 语义一致）。
  - 新增 `findTgaOfBlpPath`：BLP 条目被列出却打不开时，仍按原顺序取同名 TGA。
  - 无 `javax.imageio` 时不再进入 `getAnyExtensionImageFixRGB`，改为抛 `IOException`——错误可被上层记录，而不是 `NoClassDefFoundError` 直接结束进程。
  - `argbToRgbaImage` 把 ARGB 整数转成堆外 RGBA 字节。
- `core/src/com/etheller/warsmash/util/ArgbImage.java`：新增 `getPixels()`。

### 2. 军团5 命令面板数组越界（交接文档第 2 项）

不是“升级图标为空”的 UI 问题，是读表把值读错了。

地图自带的 `units\upgradedata.slk` 里有 18 个单元格带 Excel 缓存公式，形如 `C;X8;K8;E(R[-20]C)`。旧的取值逻辑把 `;K` 之后的整行都当成值，于是 `maxlevel` 读到字符串 `8;E(R[-20]C)`，解析失败变成 0 → 图标数组为空 → `getUpgradeUI` 取 `get(size-1)` 得到索引 -1 → 崩溃。受影响的是地图自造的三个升级 `R0A1`/`R0A2`/`R0A3`（另外 `R0A4` 的金币、木材、时间也被读成 0，等于研究免费）。

- `core/src/com/etheller/warsmash/units/DataTable.java`
  - 新增 `slkCellValue`：带引号的值取到收尾引号，其余截到下一个 `;` 字段（如 `;E(...)`）。坐标读取器和旧读取器两条路径都改用它。
- `core/src/com/etheller/warsmash/viewer5/handlers/w3x/rendersim/ability/AbilityDataUI.java`
  - 等级数为 0 的升级记一条告警（不再静默），`getUpgradeUI` 对空表返回 null 而不是越界。

用引擎自己的解析器复核（`probe/SlkProbe.java`，跑在地图真实 SLK 上）：178 行全部有等级，`R0A1 maxlevel=8 goldbase=60 timebase=12`，`R0A2 4/200`，`R0A3 15/200`。

### 3. 僵尸岛三个 X_ native（交接文档第 3 项）

`MapScriptNatives.refusal` 只认 `Dz/EX/JN` 前缀和少量固定名字，`X_` 系列一律判为“Native ... does not exist”，脚本被拒。

- `core/src/com/etheller/warsmash/parsers/jass/PlatformNatives.java`
  - 只按名字放行三个 X_ native（不放开整个 `X_` 家族）：`X_EnableCrashDump`、`X_TriggerRegisterPlayerUnitEventSimple`、`X_RefreshCommandBar`。
  - `X_EnableCrashDump`：记录请求；会话日志与崩溃日志本来就一直写，无需再开。
  - `X_TriggerRegisterPlayerUnitEventSimple(trigger, player, eventId)`：按整数事件号取 `JassGameEventsWar3.getByEventId`（308 = `EVENT_PLAYER_UNIT_DAMAGED`，已核对枚举编号），复用 `CPlayer.addUnitEvent`；未知编号记告警不抛异常。
  - `X_RefreshCommandBar(boolean)`：调用 `MeleeUI.refreshCommandBar()` 重建选中单位的命令卡。
  - `register` 增加 `WarsmashUI` 参数，`Jass2` 传入 `this.meleeUI`。
- `core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUI.java`：新增 `refreshCommandBar()`（无选中单位时不动）。

## 测试与构建

`check5.log`：10 个测试类共 44 项全通过（含新增的 SLK 公式单元两项、X_ native 放行一项、`X_TriggerRegisterPlayerUnitEventSimple` 事件号一项），随后 `:core:jar` 与 `:android:assembleDebug` 成功。

~~~powershell
$compatGradle = 'F:/War3 cn/.cache/gradle-home/wrapper/dists/gradle-9.9.0-bin/k7t1gqg1ujh3kgq8oiu7hqi4/gradle-9.9.0/bin/gradle.bat'
& $compatGradle --no-daemon --console=plain -g .cache/gradle-home --offline -I tools/local-build.init.gradle :core:test --tests '*PlatformInputTest' --tests '*PlatformFramesTest' --tests '*CPlayerMouseEventTest' --tests '*FrameUnregisterTest' --tests '*FrameNativesSaveTest' --tests '*MPQArchiveTest' --tests '*DataTableSlkTest' --tests '*MapScriptNativesTest' --tests '*CUnitDataHeaderTest' --tests '*MpqDataSourceReadTest' :core:jar :android:assembleDebug
~~~

## 操作手机的两个注意点

- 对话框按钮要用稍长的按压（`input swipe x y x y 150`）才稳定生效，`input tap` 常只选中不确认。
- `adb shell` 里的 `/sdcard/...` 在 Git Bash 下会被改写成 Windows 路径，命令前加 `MSYS_NO_PATHCONV=1`。
- 部分 3.4MB 截图预览打不开，`.cache/kk-map-compat/shots/shrink.js` 可把截图缩小一半再看。

## 本轮之后仍缺的

1. 军团5 的 `EXExecuteScript` 仍无实现（运行时日志约 109 次）。调用内容主要是 `load([[require('luaServer.xxx')]])()` 这类 Lua 模块加载、`PlaySequenceImages/SetModel2` 等 UI API 与账号上传；地图能玩，但这些功能是空的。要做得接项目已有的 Lua 宿主，属于新功能。
2. `UnitAddAbility` 有“spellfields 为空”的告警（`CAbilityAbilityBuilderGenericActive.setSpellFields`），已按原版行为忽略，未查是否需要补字段。
3. 刷魂环、西方8 只验证到“进世界 + 移动 + 界面”，战斗、波次、通关与长时间稳定性未验证。
4. 所有改动仍未提交；`artifacts/War3-Promo.zip` 保持未跟踪。
