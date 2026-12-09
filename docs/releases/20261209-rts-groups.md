# v0.5.902 RTS 悬浮球三个修饰键与编队修复

日期：2026-12-09。版本 `0.5.902-rts-groups` / 5902，基于 3d992d20，保留上游同步与 RPG/MOBA 改动。

## 问题

悬浮球的 Ctrl / Alt / Shift 三个功能键要像电脑键盘一样工作。实测 Shift 能加入编队，但 Ctrl 不能覆盖编队，单位也移不出队伍。

## 原因

- `MeleeUIInput.isControlDown()` 只读 libGDX 的物理键盘状态，没有接 `VirtualModifiers`；而同文件里的 `isShiftDown()`、`isAltDown()` 都接了。悬浮球按键是合成按键，不改变 libGDX 的键盘状态，所以虚拟 Ctrl 永远读不到。
- 于是数字键判定 `<Ctrl 覆盖 / Shift 加入 / 空按选中>` 里 Ctrl 分支永不命中：`Ctrl+1`（含默认布局里的 `Ctrl+1` 键）退化成“选中 1 队”。冰封王座的“移出队伍”是 `选队 → Shift 点单位剔出选择 → Ctrl+数字 写回`，最后一环失效，且退化的选中会把刚剔掉的单位拉回来。
- 选择面板头像点击没有接 Shift，和电脑的“Shift 点单位或头像增减”不一致；手机上点小兵难，头像这条路更常用。
- 编辑器允许给编队键设“点一下锁定”，数字键被按住后不再响应第二次；也允许给修饰键设“点按/延时”，而按一下即松开的修饰键对游戏是不可见的。

## 修改

- `MeleeUIInput.isControlDown()` 先问 `VirtualModifiers.isControlDown()`，再问物理键盘。Ctrl+数字覆盖、Ctrl+点同类型单位、Ctrl+Enter 盟友频道、Ctrl+闲农全选一起对齐电脑。
- `MeleeUIInfoPanel` 头像点击：Shift 按住且选择多于一个时，把该单位从当前选择里移除；与地面 Shift 点选同一套 `selectWidgets / doSelectUnit`。
- `RtsTouchAdapter.tap()`：点到编队条上某个队时，Shift 锁定 = 加入、Ctrl 锁定 = 覆盖，空手点仍是选中；长按存队的旧手势保留。
- `RtsKeyBinding`：新增 `isGroupAction` / `isLockable` / `triggerAllowed` / `defaultTrigger` / `effectiveTrigger`。编队键不能锁定，修饰键只能用锁定；旧布局里不合法的组合在运行时自动纠正，编辑器打开时写回。
- `RtsOverlay` 按 `effectiveTrigger()` 分发，旧布局的编队锁定键仍按一次发一次。
- 编辑器同步：`RtsCombo` 支持把选项置灰；触发器列表按类型置灰（编队键灰“点一下锁定”，修饰键灰“点按就发/按住一会儿”），并新增一行说明；标题栏说明改为“编队：空按选中，Ctrl 覆盖，Shift 加入”“修饰键：点一下按住，再点一下松开”。把类型改成修饰键时自动落到锁定。

## 验证

- `RtsKeyComboTest` 17 项、`MeleeUIInputKeyTest` 7 项全部通过，含新增“编队键不能锁定”“修饰键只在按住时有意义”“层上的 Ctrl 锁定时引擎视为 Ctrl 按下”三组断言。
- core 全量 2487 项，36 项失败均为本机环境问题，与本轮无关：Lua 桌面原生库 `warsmashlua.dll` 未生成（Lua*、MapIssue、MapStartIssue）、`LauncherLanguageTest` 译文缺键、`StaticStateTest` 未登记 `RtsOverlayState.DEFAULT_RPG_ZOOM_PRESETS`。
- `android:compileDebugJavaWithJavac`、`android:assembleRelease` 通过；APK 已签名（同上一版证书）。

## 未包含

- 电脑上“Ctrl + 右键只对当前子组下令”的语义仍未实现，与本轮编队修复无关。
- 未做真机验收；编队条点按加修饰键的手感需在设备上确认。
