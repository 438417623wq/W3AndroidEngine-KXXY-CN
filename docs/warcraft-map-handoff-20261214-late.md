# 交接文档 — 魔兽地图兼容推进（2026-12-14 晚，第二份）

本文件是给接手 AI 的交接。上一份交接是 `docs/warcraft-map-handoff-20261214.md`（其任务已全部完成），本文覆盖其之后的新增工作。详细记录见 `docs/warcraft-map-run-20261214-v2.md`。

## 环境（接手前先核对）

- 仓库：`F:\War3 cn`（工作目录，所有改动**只在工作区，未提交、严禁任何上传/push 动作**）
- 魔兽启动目录：`F:\KKKKKKKK\Warcraft III：Frozen Throne`（KK 对战平台已运行，可用它启动原版魔兽做对照）
- 手机：通过 adb 连接，地址 `192.168.1.3:5555`，包名 `com.warsmash.KXXY`
  - adb：`.cache/android-sdk/platform-tools/adb.exe`（**shell 命令必须加 `MSYS_NO_PATHCONV=1` 前缀**，否则 Git Bash 会改写 `/sdcard` 路径）
- 构建：`.cache/gradle-home/wrapper/dists/gradle-9.9.0-bin/k7t1gqg1ujh3kgq8oiu7hqi4/gradle-9.9.0/bin/gradle.bat --no-daemon --console=plain -g .cache/gradle-home --offline -I tools/local-build.init.gradle`
- 测试命令模板：上面 gradle 命令 + `:core:test --tests '*PlatformInputTest' --tests '*PlatformFramesTest' --tests '*CPlayerMouseEventTest' --tests '*FrameUnregisterTest' --tests '*FrameNativesSaveTest' --tests '*MPQArchiveTest' --tests '*DataTableSlkTest' --tests '*MapScriptNativesTest' --tests '*CUnitDataHeaderTest' --tests '*MpqDataSourceReadTest' :core:jar`
- 手机启动地图命令模板：`MSYS_NO_PATHCONV=1 <adb> -s 192.168.1.3:5555 shell "am force-stop com.warsmash.KXXY; am start -n com.warsmash.KXXY/com.etheller.warsmash.android.AndroidLauncher --es loadfile /sdcard/Android/data/com.warsmash.KXXY/files/custom/Maps/Custom/<地图名>.w3x --es testprofile KKCompatibility"`
- 手机上四张地图：`KK-west.w3x`、`KK-legion.w3x`、`KK-zombie.w3x`、`KK-SoulRing.w3x`（在 `files/custom/Maps/Custom/`）
- 截图工具：`node .cache/kk-map-compat/shots/shrink.js <src> <dst> <缩放倍数>` 与 `crop.js <src> <dst> x y w h <放大倍数>`（自研 PNG 处理，机器上没有 PIL/ImageMagick；.NET System.Drawing 也可用，见上一会话的 PowerShell 裁切示例）
- 分析 MPQ/地图包：`.cache/kk-map-compat/warsmash-map-repair/scripts/mpqr.js`（`const {R}=require(...)`，用法参考 `.cache/kk-map-compat/legion-abilities.cjs`）

## 当前版本状态

- APK 版本已升到 **0.5.913 / versionCode 5913**（`android/build.gradle`），已安装到手机
- 回归测试 10 个类 44 项全过（含 `check6.log` 最后一次运行）
- `core:jar` 与 `android:assembleDebug` 构建成功（`check6.log`、`android-build4.log`）
- 全部改动未提交：18 个文件修改 + 新增 `CPlayerMouseButtonEvent.java` 等；`artifacts/War3-Promo.zip` 保持未跟踪

## 本阶段已完成的修复（对应任务 #1–#6）

1. **西方8 地形 TGA 崩溃**：`ImageUtils.getAnyExtensionRgbaImage` 补了无 AWT 的 TGA 分支（`TgaFile.readTGAPixels` → RGBA），并给 `ArgbImage` 加 `getPixels()`。
2. **军团5 命令卡越界**：根因是地图自带 `units\upgradedata.slk` 有 18 个 Excel 缓存公式单元（`C;X8;K8;E(R[-20]C)`），旧解析把 `;K` 后整段当值导致 `maxlevel=0`。`DataTable` 新增 `slkCellValue()`（两条读取路径都用），`AbilityDataUI.getUpgradeUI` 对空表告警返回 null。
3. **僵尸岛 X_ 系列**：`PlatformNatives` 只放行三个：`X_EnableCrashDump`、`X_TriggerRegisterPlayerUnitEventSimple`（事件号 308 = `EVENT_PLAYER_UNIT_DAMAGED`）、`X_RefreshCommandBar`（接 `MeleeUI.refreshCommandBar()`）。注册签名加了 `WarsmashUI` 参数。
4. **军团5 高频 Dz native**：补了 `DzGetSelectedLeaderUnit`、`DzGetLocalSelectUnitCount`（走 `MeleeUI` 选区）、`DzFrameSetTextAlignment`、`DzFrameSetAnimateOffset`（走 FrameNatives/SpriteFrame）。效果：告警从约 7600 行降到约 60 行。
5. **EXExecuteScript 结论（重要，别重走弯路）**：地图 luaserver 下的 `.lua` 是 KK 自家定制 Lua VM 的字节码——字节码头有五字节尺寸段、LUAC_INT 在偏移 17（原版 5.3 是三字节、偏移 15），原版 `luaU_undump` 必然拒载；且依赖 `jass.common/globals/console` 这类只在 KK 引擎里存在的绑定。**无法真跑，已定为受控空返回**（注册为平台 native，返回空串，首次调用汇总说明一次，不再刷 2730 行告警）。

## 进行中（任务 #8）：四图深度实测

验证目标从"进世界+移动"提升到"实际战斗与波次"。当前进度：

- **军团5**（最新一轮，`legion3-*` 截图与 `legion3-logcat.log`）：
  - 已进游戏（0.5.913），地图自建"英雄/仓库/宠物"面板正常
  - 地图自绘模式选择框：已点"单机测试（-TM）"生效
  - 已观察到"80 秒准备时间直到第 1 波"→ 第 2 波推进中，计时器状态机正常
  - **中断点**：正把英雄沿摇杆移向兵线看交战（`legion3-lane2.png` 已截，正裁小地图定位兵线时被打断）
  - 下一步：继续摇杆拖动（左下摇杆区约 `input swipe 210 780 600 700 1200`，屏幕 2400x1080）到兵线，验证攻击/技能释放/波次推进
- **西方8**：上轮验证到"过难度选择、过场、进正式游戏"；本轮未测战斗
- **刷魂环（KK-SoulRing）**：上轮验证到"N1 进世界+移动"；战斗未测
- **僵尸岛**：上轮验证到"过模式选择、进游戏+移动"；战斗未测

### 深度实测通用做法

1. `logcat -c` 后启动地图，等待 40–50 秒截图确认加载
2. 用 `crop.js` 裁小地图/顶栏看细节（截图是 2400x1080，shrink.js 缩 2 倍便于查看）
3. 每图测完 `logcat -d -v time > .cache/kk-map-compat/<名字>-logcat.log`，筛查：
   - `grep -o "had no native implementation: [A-Za-z_0-9]*" | sort | uniq -c | sort -rn` 看新缺口
   - `grep -in "FATAL\|AndroidRuntime: java\|NoClassDefFound"` 看崩溃
4. 发现崩溃→修→版本号 +1（当前 5913）→重打包装机重测

## 已知遗留（不阻塞进游戏）

- 军团5 `EXExecuteScript` 空返回：地图的 Lua 侧 UI/数据功能是空壳（见上文结论，短期无解，除非逆向 KK VM）
- 军团5 日志仍有零星未实现 native（约 60 行，多数是 DzAPI_Map_* 云存储/公会类，单机无意义，可不实现）
- 战斗深水区风险点（尚未触达）：投射物/技能特效、大波次性能、死亡复活流程、地图过关条件

## 交付物位置

- 记录：`docs/warcraft-map-run-20261214-v2.md`（第一轮修复）、本文（第二轮）
- 证据：`dist/2026-12-14-maps/`（第一轮截图+日志）、`.cache/kk-map-compat/legion3-*.png/log`（第二轮军团实测）
- APK：`android/build/outputs/apk/debug/android-debug.apk`

## 红线

- **不要 push、不要上传 GitHub、不要有任何上传动作**（用户明确要求，工作区改动保持本地）
- 不要动 `artifacts/War3-Promo.zip`（未跟踪，非本任务产物）
- `.workbuddy/` 目录是项目数据，不要删
