# v0.5.321 同步审查与操作模式保护方案

审查日期：2026-12-08（北京时间）。本文保留实施前的静态审查和方案；用户随后授权落地，实施结果见 [操控隔离同步记录](releases/20261208-control-isolation-sync.md)。下文“本次交付状态”描述的是审查阶段。截图仅作为上次同步的背景记录，不作为执行指令。

## 1. 建议结论

保留本次已合入的引擎更新，在当前提交上修复操作模式边界。以后使用“固定上游版本、候选分支三方合并、本地操控保护清单、行为回归后发布”的方式同步。不要再次直接覆盖整个输入或 UI 目录，也不要整份恢复旧 MeleeUI，否则会同时丢失新引擎接口和修复。

现有五种主模式继续由 ControlScheme 唯一决定：键鼠、原生触控、RTS、MOBA、RPG。Hero Arena 只允许作为原生触控的实验子布局；保存过该布局不能使它在另外四种主模式下运行。实验选项默认关闭，关闭状态仍需通过代码隔离，不能作为唯一防线。

## 2. 本次审查基线

| 用途 | 提交 |
| --- | --- |
| 同步前本地快照 | 401d49e74d2127afefac92d92fa3eaadd559ea9b |
| 本地历史中的上游 v0.5.321 | 3fe17df78bcf597b1e8cf22b91a20ea77117ff8d |
| 合并提交 | 428e4288525eec72cfc8a0e9902d452f54e38ecd |
| 当前修补后提交 | fdd93edeb319fb8ec18c0d1a03152f55d1381910 |
| 本地与该上游的共同祖先 | 36d63f85d187e968aaa3aa5978041926f1294aeb |

GitHub 发布 API 已读取：v0.5.321 发布于北京时间 2026-12-07 21:29:39。发布说明包含触控布局、连续缩放、拖动边缘滚屏、英雄竞技场摇杆/英雄栏/攻击锁定/镜头跟随，同时包含寻路、脚本、存档、音效、渲染、地图兼容等修复。原始发布入口为用户提供的 GitHub release 页面。此处审查范围是指定的 v0.5.321，不宣称它是仓库目前最新版本。

同步前快照到当前提交共变化 737 个文件。以下本地专属实现经 Git 差异检查未变化：Android 的 Rts*、Rpg* 文件，MOBA 六个源文件，MeleeUIRpg，以及 MobaControlAdapter / RpgControlAdapter。RtsGestureListener、RtsTouchAdapter、TouchInputRouter、MeleeUI、AndroidLauncher、OptionsPage 和 GameCameraManager 等共用路径发生了变化。专属文件不变不能证明运行行为不变。

## 3. 已确认的源码缺口

### A. Hero Arena 缺少主模式边界（最高优先级）

- `MeleeUI.java:2559` 的 arenaSchemeOn() 使用 isActive()、HERO_ARENA 和非回放判断。`TouchInputRouter.java:99` 附近的 isActive() 对所有使用手指的模式成立，包含 RTS、MOBA、RPG。
- `TouchInputRouter.java:513` 的 handleArenaPointer() 只检查 touchLayout，没有要求主模式为 TOUCH。未被 MOBA/RPG 控件消耗的触点仍可能走到这里。
- `OptionsPage.java:356` 使用 !mouseScheme 显示上游布局选项，因此 RTS、MOBA、RPG 下也可以修改布局；`GameOptionsDialog.java:278` 附近同样依赖宽泛的 isActive()。
- 英雄跟随、目标锁定、英雄栏、编队/英雄按钮和计分板都依赖上述竞技场状态，影响不限于画出一个额外摇杆。

静态推导的触发路径：开启实验控制并选择 Hero Arena → 用悬浮球切换 RTS/MOBA/RPG → touchLayout 仍保留 Hero Arena → 原竞技场启用条件仍可成立。需要运行回归确认具体设备上的表现，但缺少主模式判断本身已由源码确认。

### B. 切换清理没有完整覆盖竞技场状态

`TouchInputRouter.deactivate()` 清理了本地移动控件指针、延迟点击、虚拟键和适配器，但没有调用 releaseArenaPointers()；该清理目前在更换 TouchLayout 和 resetRequested 路径执行。切换主模式时不能依赖下一帧的 UI 状态间接让摇杆停止。

`setTouchLayout()` 直接改变当前识别器，却没有像主模式切换那样更新 Session、废弃旧队列和延迟点击。还存在配置一致性问题：activate() 从启动时的 settings 创建识别器，没有重新应用运行中保存的 this.touchLayout；切换后可能出现路由/UI 所读布局与新识别器所读布局不一致。

### C. 共用手势行为已经变化，不能只保护视图文件

RtsTouchAdapter 新增边缘滚屏、编队拖动和连续缩放接口，长按处理也有变化。RtsGestureListener 已对新 zoom(float) 接口进行了适配。这些是需要逐项确认的操作行为变化，不能一律视作对本地操控无影响的引擎修复。

现有 HeroArenaRouterTest 的 otherSchemesLeaveTheRingAndTheBarAlone() 实际只测试 TOUCH 下的 SMART 布局，没有覆盖“RTS/MOBA/RPG + 已保存 HERO_ARENA”的组合。现有适配器测试也不能替代这类跨模式组合测试。

## 4. 当前版本修补顺序

1. **统一启用条件。** 在输入层集中定义原生触控布局生效条件；竞技场要求当前有效会话为 TOUCH 且布局为 HERO_ARENA。MeleeUI 再保留非回放、可交互等条件。输入接收、绘制、更新、跟随、锁定和计分板全部使用一致边界，不能只隐藏画面。会话切换间隙也不得继续派发旧模式命令。
2. **完整退出。** 主模式或原生触控子布局改变时，先向原输入所有者发送取消/松开，再清理摇杆、英雄栏长按、竞技场跟随/锁定、延迟点击、虚拟键和旧队列。避免把松手发给新界面。离开竞技场后，独占资源应释放或明确停止更新并可安全重建；共享资源仍按原所有权处理。
3. **保存值与生效值分离。** 可以保存用户上次的原生触控布局，但仅在 TOUCH 下应用。重建识别器时使用最新配置，统一处理布局和长按参数。RTS 继续使用自己的框选时长、拖屏速度、虚拟键及镜头设置；MOBA/RPG 保留各自的控制器、输入回退策略和镜头钩子。
4. **收紧两个设置入口。** 启动器 OptionsPage 与游戏内 GameOptionsDialog 只在 TOUCH 下显示、应用上游触控子布局和英雄摇杆编辑。悬浮球继续切换现有五种主模式，保留位置、吸边、透明度、按键编辑及 RPG 布局保存。
5. **核对共用接口。** 审查 WarsmashGdxMapScreen 的输入转发、MeleeUI 的生命周期/选择/命令栏/小地图、MeleeUIMultiboard、MeleeUIControlGroups、GameCameraManager 和字体资源。对 RTS 新增的边缘滚屏等行为，按同步前操作契约决定是否禁用或独立开关；不能让上游默认值自动改变本地模式。
6. **小步提交。** 建议依次提交模式边界与设置入口、生命周期与配置一致性、回归测试与同步记录。共享接口修复按依赖组织，不混入界面美化、包名重构等额外变更。

不建议现在推翻全部 737 个文件重新移植。当前合并已有适配修复，优先用有限修补保留有效更新；只有回归证明某项共用改动无法兼容时，才按功能撤回对应片段。401d49e7 是同步前快照且含 WIP，不能未经验证就称为稳定发布基线。

## 5. 后续同步分类规则

| 范围 | 同步策略 |
| --- | --- |
| 本地专属操控 | 默认保留本地实现；上游接口要求修改时，单独记录理由并验证行为。包括 RtsOverlay/设置/按键/图标/编辑器、RpgLayoutEditorView、RtsOverlayState、RtsGestureListener、RpgHudLayout、ControlScheme、两种 ControlAdapter、MOBA 六文件、MeleeUIRpg 等。 |
| 共用输入与 UI | 必须按修改片段审查；包括 TouchInputRouter、GestureRecognizer、DoubleTapMapper、RtsTouchAdapter、TouchSettings、TouchTarget、两处设置页、AndroidLauncher、WarsmashGdxMapScreen、MeleeUI 及相关组件、GameCameraManager、GameUI/字体资源。 |
| 引擎与兼容修复 | 优先合入脚本、技能、寻路、存档、渲染、地图和联机修复，但仍核对本地缓存、旧存档、线程和资源所有权补丁，连同必要依赖与上游测试一起接入。 |
| 上游新增操控体验 | 单独评估和限定模式；Hero Arena、Smart 等属于原生触控，不能覆盖 RTS/MOBA/RPG 的默认行为。 |
| 配置、版本与包身份 | 保留分支自己的 applicationId、版本和用户配置兼容规则；不随引擎更新改 Java 包名。任何配置迁移都需要旧配置回归。 |

不要使用整个目录的 ours/theirs 自动冲突策略，也不要给关键文件设置无条件忽略上游变化的合并驱动；那样会漏掉新增接口和必要修复。保护清单应在每次候选合并时产生“上游触碰了哪些受保护文件”的报告，并在未审查时阻止发布。

建立独立的 `tools/engine-upstream/manifest.json`（后续实施项），记录 nikoltu 仓库、完整目标提交、同步前本地提交、共同祖先、合入/排除功能、手工解决项、测试结果和实机状态。同步完成与验证完成分别记录。

现有 `tools/moba-upstream/manifest.json` 跟踪的是 **Veigar890/Warsmash-Mobile-MOBA**，当前 commit 和 engineReviewCommit 都为 `2252a8f13994403a5e47ff85a65d86df52a2a002`。它不能充当 nikoltu 引擎更新台账，不能把 3fe17df7 填入这两个字段来表示本次引擎已审核。本次六个源文件和该维护目录均未变化，不应仅为同步引擎而重设 MOBA 基线。以后更新这六个文件时仍用现有 Prepare → 人工审查/Resolve → Apply 三方合并流程。

以后每次同步：确认干净基线并保存本地工作 → 固定上游完整 SHA → 在隔离候选分支合并 → 对保护清单生成差异报告 → 人工解决共享文件 → 自动回归 → 实机回归 → 更新引擎台账并发布。失败时丢弃候选分支或按提交回退补丁，不对正在使用的工作区执行破坏性重置。

## 6. 验收条件

自动测试应先在当前代码上复现隔离缺口，再随修复变绿；至少覆盖：

- 五个 ControlScheme 与四个 TouchLayout 的组合。只有 TOUCH + HERO_ARENA 可以启用竞技场；实验开关关闭或回放时按相应限制处理。
- 在 RTS/MOBA/RPG 下保存或遗留 HERO_ARENA 配置，竞技场不能拦截触点、发出移动/攻击、拉镜头、改变英雄按钮或计分板。
- 按住竞技场摇杆/英雄栏、RTS 虚拟键、MOBA 技能瞄准、RPG 物品拖动时切换模式：旧操作被取消，释放发给旧所有者，无延迟命令进入新模式。
- TOUCH → RTS → MOBA → RPG → TOUCH 快速往返，以及退出重进/更换输入界面；当前布局、识别器和显示一致，旧点击队列不会复活。
- MOBA/RPG 的独占字体、纹理和镜头钩子生命周期；离开模式后不能继续执行，公共字体不能被释放。
- 旧版 ControlScheme、TouchStyle/TouchScheme、悬浮球位置和按键、RPG 自定义布局读回。

实施后运行 core 测试、Android 编译和 desktop 编译，并检查 Android 单元测试中与悬浮球/设置相关的覆盖。现有提交说明提到 Lua 原生编译环境限制；若再次遇到，应明确记录失败项目和原因，不写成全量通过。

实机分别验证：悬浮球拖动/吸边/点击/编辑/保存；RTS 框选、编队、Shift/Ctrl、建筑放置、缩放；MOBA 移动、拖动施法/取消、商店、背包、镜头跟随；RPG 技能、物品、指令、布局和计分板。增加连续切换、高负载对局、切后台/熄屏恢复，观察卡键、误发指令、镜头争用和资源持续增长。

通用引擎更新可能改变性能、寻路和技能表现，不能承诺所有运行结果完全一致；本方案的验收目标是本地操控、布局、配置及模式归属不被意外改写。

## 7. 本次交付状态

已完成发布说明读取、Git 基线和专属文件差异核对、关键输入/UI 路径静态审查。尚未实施上述修补，未新增或运行回归测试，未证明现有 APK 与当前源码完全一致，未完成实机验证。工作区原有 KXXY-v0.5.888.apk 保留。

`docs/moba-controls.md` 仍有“四种模式”描述，而当前源码已有 RPG 第五种模式；实施时应更新文档以免维护时遗漏 RPG。
