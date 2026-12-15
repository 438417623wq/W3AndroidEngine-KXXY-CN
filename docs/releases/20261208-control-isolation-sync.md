# v0.5.321 同步后的操控隔离修复

日期：2026-12-08。在 fdd93ede 上继续修补，保留已合入的上游 3fe17df78bcf597b1e8cf22b91a20ea77117ff8d，包括共用输入、界面及引擎更新。

## 最终行为

- Hero Arena 仅在原生触控的有效会话中生效。保存该布局后切到 RTS、MOBA、RPG，不会继续抢触点、显示英雄栏、跟随英雄、恢复锁定攻击或改动计分板。回放仍禁用竞技场。
- 主模式、原生子布局及框选参数变更使用会话快照。切换后的识别器读取最新配置，旧事件、延迟点击和回调失效；退出时向原界面释放摇杆、英雄栏长按和移动控件指针。
- 原生触控设置入口与点击吸附只作用于原生触控。修改原生子布局不会打断其他模式按住的控件。游戏内设置支持先以自定义模式进入、再用悬浮球切回原生触控。
- 竞技场退出时清理跟随和攻击锁定，释放独占控件纹理；公共字体与图集保持原所有权。MOBA/RPG 原有适配器和独占字体路径保留。
- 补回旧版 TAP_HOLD 的世界长按下令。Smart 等上游子布局独立使用自己的点击/框选语义，不被旧版长按设置覆盖。保留上游连续缩放、边缘滚屏等共用改进。
- 悬浮球及 RTS/RPG 的 Android 专属视图、MOBA 六个文件、MeleeUIRpg 均未在此次修补中改写。applicationId 仍为 com.warsmash.KXXY，版本仍为 0.5.888 / 5888，未迁移 Java 包名。

## 验证记录

追加修复 MOBA/RPG 游戏内摇杆、技能和攻击等整套按键消失：上游地图界面改为通过 TouchTarget.Source 提供 HeldTouchTarget，本地路由仍直接判断 InputProcessor 是否实现 TouchTarget，遗漏了进入模式、离开模式与按键事件。现在统一使用 TouchTarget.of(owner)，兼容新旧界面，并继续向原界面取消按住的指针。

RTS 手势与共用触控适配器也修复了同类接口遗漏，保留界面按钮左键点击、自动施法长按等语义。没有重置用户布局，也没有放开 Hero Arena 的模式限制。

追加的 3 个生命周期/双指回归测试在修复前全部失败，修复后全部通过；另增加 2 个真实地图接口下的 RTS 界面点击和原生长按回归。最新操控测试为 315 项，313 通过、2 跳过、0 失败；Android 单元测试 3 项通过，桌面编译通过。两项跳过是本分支 SimThreadGuard.ENABLED 固定为 false；本次新增测试另外检查了移动控件输入经过 HeldTouchTarget。对应日志为 build/mobile-hud-before.log、build/mobile-hud-after.log、build/mobile-hud-validation.log。

以下为第一轮隔离修复的全量检查记录（追加修复后仅重跑相关测试与编译）：

先增加回归用例，再对旧代码运行：58 个相关用例中 10 个失败，复现了跨模式竞技场触点拦截、切换未释放、旧点击复活和配置重建问题。随后修复并增加主模式/子布局组合、旧长按兼容、竞技场 UI 与回放边界测试。

最终 core 全量结果：2,251 项，2,210 通过、34 失败、7 跳过。34 项失败均涉及本机缺失 `lua/build/natives/windows-x86_64/warsmashlua.dll`：31 项直接抛出 UnsatisfiedLinkError，3 项地图检查因 Lua 不可用而失败。没有为了得到通过结果删除或排除这些测试。本机未找到 Windows C 编译器；此结果不代表 Android 的 Lua 库缺失，Android 原生库由 NDK 构建。

操控相关测试集合（input.touch 包、Moba/Rpg、ArenaModeIsolation、GameOptionsLayoutEditor、HeroStick）：310 项，308 通过、2 跳过、0 失败。Android 单元测试 3 项通过。Android Debug 安装包构建、桌面 Java 编译通过。

本机验证命令使用缓存的 Gradle 9.9.0，对应任务：

```text
:core:test
:android:testDebugUnitTest :android:assembleDebug :desktop:compileJava
```

日志保存在忽略的 build/control-isolation-before.log、build/control-sync-validation.log 和 build/control-sync-build.log；完整测试 XML/HTML 在各模块 build/test-results 和 build/reports/tests 中。

## 下一次同步

`tools/engine-upstream/manifest.json` 固定本次上游提交和受保护源码。运行 `tools/engine-upstream/Test-ControlBaseline.ps1` 可检查受保护文件新增、删除、修改及上游祖先关系；发生变化应审查并回归，不能直接刷新基线掩盖差异。共用输入和 UI 允许继续更新。

`tools/moba-upstream/manifest.json` 的来源、commit 和 engineReviewCommit 没有修改，仍独立跟踪 Veigar890 的 MOBA 实现。

## 尚未验证

本轮没有执行手机上的完整操控和高负载地图回归，也没有覆盖设备上的现有安装。自动测试无法证明所有地图、分辨率和设备上的操作体验完全一致；发布验收仍需检查悬浮球、RTS 框选/编队、MOBA 施法/商店、RPG 技能/物品/布局及连续切换、前后台恢复。
