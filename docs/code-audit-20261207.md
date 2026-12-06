# 项目审查与修复方案（2026-12-07）

> 这是修复前的历史审查记录，下面的问题随后已处理。当前结果见 [修复与打包验收](code-audit-fixes-20261207.md)。原行号仅用于记录发现时的位置。

当时结论：还有遗漏，当前版本不应被标记为“审查全部通过”。本轮未修改业务代码、未重新打包 APK；新增的是审查记录与临时复现程序。

审查对象是当时的本地工作区（含未提交修改），不是只看 GitHub 上游。上游操控基线仍为 `2252a8f13994403a5e47ff85a65d86df52a2a002`。

## 范围与证据强度

- 对 Android、core、desktop、fdfparser、jassparser、Lua（含 native）、server、shared 的源码及测试做规则扫描：3,641 个文件，531,533 行，包含随项目保存的第三方源码。排除 build 产物和 .cache 参考副本。这个数字表示扫描范围，不代表逐行人工证明正确。
- 扫描资源创建/释放、字体可变状态、静态缓存、线程投递、文件读写、native 内存；重点追踪 MOBA/RTS 切换、字体生成器共享、界面销毁、寻路、计时器、buff 刷新、Android 音频与前后台、构建身份和联机。
- 执行现有测试、Android lint；对三个疑点编写独立临时 Java 程序，调用当前已编译的真实业务方法复现。复现使用最小对象夹具，不是完整地图或真机。
- 未做本轮 Android 真机画面、GPU、长局内存和帧时间实测；不能据静态扫描声称所有地图、所有机型都没有问题。

## 优先修复的问题

### A1 / P1：旧 Android 的联机流程存在未保护的新 API 调用

位置：[AndroidLanNetwork.java:196](../android/src/com/etheller/warsmash/android/AndroidLanNetwork.java)；最低支持范围：[android/build.gradle:33](../android/build.gradle)。

`monitorNetworks()` 直接调用 `NetworkRequest.Builder.clearCapabilities()`。本地 Android lint 明确将它标为 API 30，项目 minSdk 为 26，调用前没有系统版本判断。外围只捕获 `RuntimeException`，不能兜住缺失方法产生的 `NoSuchMethodError`。进入局域网发现/会话并申请网络锁即可到达这一流程。

影响：API 26–29 设备有进入联机时崩溃的路径。这是已有代码，本轮首次查出，不是字体修复引入。已静态确认兼容缺口，尚未在旧系统设备复现。

方案：API 30 以上保留现有构造；旧版本用其支持的 capability 移除接口构造等价请求，保留 VPN/本地热点覆盖。不要单纯抬高最低系统版本。

验收：API 26、29、30、当前目标版本分别验证打开联机、热点、VPN、网络切换、退出释放；新增覆盖请求构造分支的测试。

### A2 / P2：寻路缓存失效后仍持有已移除单位

位置：[CWorldCollision.java:764](../core/src/com/etheller/warsmash/viewer5/handlers/w3x/simulation/CWorldCollision.java)，以及同文件 824、884、889 行。

`invalidate()` 只设置 `built=false`。重建递增 stamp，但没有清空 `cellUnit0/cellUnit1`：空下来的格子仍保留旧引用；一个格子由两个单位变成一个时，第二个引用也不会清除。

复现：添加单位、建立缓存、结束寻路、移除单位，再空场重建 10 次。输出 `groundTrackers=0; retainedCellsAfter10Rebuilds=4`。证明单位已退出跟踪列表，却仍被缓存强引用。

影响：刷兵/召唤/频繁移除单位的长局中，部分单位及其关联对象不能及时回收。缓存数组本身有大小上限，不代表其引用的对象图也受到该上限约束。这不等于已经量出具体掉帧或内存增长量。该问题位于本次引入的缓存优化中。

方案：记录本轮实际占用格子，在寻路阶段结束时清空这些格子的两个对象槽；或改为不持有单位对象的标识数据。优先采用“只清理触达格子”，避免每帧扫描整张地图。保留旧存档重建、两栖单位去重、边界回退和内存预算保护。

验收：加入空格残留、两个变一个、移除/死亡/隐藏的引用检查；保留缓存与四叉树查询等价测试；长局再测堆内存。

### A3 / P2：buff 复用改变了不同持续时间下的刷新行为

位置：[CAbilityPermanentImmolation.java:112](../core/src/com/etheller/warsmash/viewer5/handlers/w3x/simulation/abilities/skills/neutral/creeps/CAbilityPermanentImmolation.java)；[CBuffTimed.java:50](../core/src/com/etheller/warsmash/viewer5/handlers/w3x/simulation/abilities/skills/util/CBuffTimed.java)。

原来移除旧标记，再按当前技能的 `getDuration()` 创建。现在复用已有标记，但 `refreshDuration(game)` 使用旧对象的 final duration。

复现：目标已有 1 秒标记，使用相同 buffId、持续时间 5 秒的技能刷新，实际剩余时间仍为 1 秒。输出 `sourceDuration=5.0; retainedBuffRemaining=1.0`。

影响：自定义地图中同一 buffId 的不同技能来源或不同等级使用不同持续时间时，效果提前结束或残留过久。普通相同持续时间的情况不会触发。这是本次复用优化引入的行为回归。

方案：持续时间相同时复用；不同时走原来的移除与重建。这样保留大部分减少分配的收益，也无需改动所有定时 buff 的存档字段语义。

验收：1→5 秒、5→1 秒、相同时长重复刷新、暂停/死亡、存读档后刷新。

### A4 / P2：动态界面销毁没有完整释放头像场景与登记信息

位置：[FrameNatives.java:366](../core/src/com/etheller/warsmash/parsers/jass/FrameNatives.java)；[GameUI.java:2281](../core/src/com/etheller/warsmash/parsers/fdf/GameUI.java)；[SpriteFrame2.java:53](../core/src/com/etheller/warsmash/parsers/fdf/frames/SpriteFrame2.java)。

`BlzDestroyFrame` 调用 `releaseSprites`，后者只处理 `SpriteFrame`，不处理有独立 Scene 的 `SpriteFrame2`。`portraitFrames` 要等整个 GameUI.dispose 才释放。临时复现调用 releaseSprites 后输出 `stillRegistered=true`。

同一销毁路径还保留 `frameIds` 中的 frame 强引用；嵌套控件仅从父节点移除时也未经过 GameUI 的名称注销。这是已有动态 UI 的清理缺口，不是每次切换 MOBA 都必然触发。

影响：地图脚本不断创建/销毁自定义头像、面板时，资源和对象可能累积到整局结束。

方案：建立统一、可重复调用的控件销毁入口，递归注销名称/上下文/脚本登记，释放控件独占的头像 Scene，并移出 portraitFrames。共享字体、模型、纹理由其所有者管理，不能随意一起 dispose。

验收：循环创建销毁含头像的嵌套面板，登记数及场景资源计数回到基线；重复销毁安全；其他界面字体与模型仍可用。

### A5 / P2：已交付 APK 缺失有效源码版本指纹

位置：[core/build.gradle:27](../core/build.gradle)；[BuildInfo.java:136](../core/src/com/etheller/warsmash/BuildInfo.java)；[LanHost.java:1013](../shared/src/net/warsmash/lan/host/LanHost.java)。

直接读取此前 `Warsmash-0.5.138-MOBA-font-fix-20261207.apk` 内的 `com/etheller/warsmash/build.properties`，实际为：

```text
commit=unknown
dirty=true
tree=
```

工作区 Git 本身能返回 `03a8ec8`，但构建脚本获取失败时静默回退。当前还没有证明 Gradle 内失败的具体环境原因；不能把“工作区不是 Git 仓库”当作结论。

影响：同版本号但不同代码的包，若都生成 unknown，联机的版本/提交字符串比较无法区分它们，可能允许不兼容代码进入同一局。这个检查是此前打包交付遗漏的。

另外，treeHash 把全部未忽略文件算入源码指纹，本轮检查 `.cache` 下有约 4 万个未跟踪文件。恢复 Git 读取后，如果保留这一规则，日志、参考副本和复现文件也会改变指纹，造成同代码不同构建标识，并增加构建读取开销。

方案：构建时可靠定位 Git 或显式输入源码身份；发布任务遇到 unknown/空指纹应失败并输出原因；指纹只覆盖实际参与构建的源码、资源、规则和构建配置，纳入必要的新文件，排除日志/缓存/报告。不要填一个固定假值。

验收：不改源码只改日志，身份不变；修改代码或规则数据，身份改变；模拟无法获取 Git 时发布失败；最后从 APK 内再次读取核对。

### A6 / P2：音频前后台操作没有全部进入同一个顺序队列

位置：[PooledSounds.java:60](../android/src/com/etheller/warsmash/android/PooledSounds.java)、70、236、250 行。

播放在音频 HandlerThread 排队，但 pauseAll/resumeAll 直接在生命周期线程调用 pool.autoPause/autoResume。存在以下时序：音频线程读取 inBackground=true；界面线程恢复前台并调用 autoResume；音频线程随后执行迟到的 autoPause。此时前台声音又被暂停，正常恢复调用已经过去。

这是根据实际锁边界确认的可行竞态；本轮没有设备音频复现，不能说用户已经遇到该现象。

方案：播放、停止、前后台状态及对应 SoundPool 操作统一由音频线程执行，区分单个声音手动暂停与应用后台暂停，避免界面线程持锁等待音频设备。补可控制执行顺序的线程测试，再做快速前后台切换。

`newSound()` 的 `pool.load()` 也仍同步执行，因此不能把当前实现描述为所有声音调用都已离开渲染线程。是否值得进一步异步化，应以首次播放的真机耗时为依据。

## 次要问题及测试门槛

1. **性能日志（P3）**：[PerfStats.java:104](../core/src/com/etheller/warsmash/util/PerfStats.java) 同步追加文件；512 KiB 上限只在首次 checkSwitchFile 检查，并非运行中的滚动上限。仅启用性能开关时涉及；建议有界后台队列、批量写入和滚动限制，避免测性能时额外放大慢帧。
2. **预加载测试既有失败（P3）**：[SimulationClassPrewarm.java:61](../core/src/com/etheller/warsmash/viewer5/handlers/w3x/SimulationClassPrewarm.java) 硬编码当前编译器不生成的 `StatBuffType$1`。已有历史日志出现同一失败。运行时会捕获，不应宣称必定引发游戏崩溃；但测试门槛仍未通过。方案是去掉对编译器合成类名的硬依赖，并保留必要真实类的验证。
3. **联机端口查询竞态（P3）**：[LanDiscovery.java:155](../shared/src/net/warsmash/lan/transport/LanDiscovery.java) 检查 channel 非空后无同步地查询地址，另一个线程关闭时地址可为 null。首次全套测试的真实异常位于这里；单独复跑 7 项已全过。当前源码检索到该方法的使用主要在测试，不能据此声称游戏联网必然崩溃。方案：在网络循环线程读取稳定快照、处理关闭状态。
4. **Android lint 未过**：79 errors、128 warnings 是检查器输出，不能等同于 79 个运行时故障。已核对 BackCallbacks 的系统版本保护及三个 Activity 的注册调用；UpdatePrompt 的接收器也有新旧版本分支；ExitLogs/SkinCache 有调用侧版本保护。应修复 A1 等真实缺口，为已有正确保护补工具可识别的标注，规范格式参数；不建议整批屏蔽 NewApi 或全局关闭 lint。

## 已验证的内容

| 检查 | 本轮结果 |
| --- | --- |
| core 全量测试 | 1,480 项：1,474 通过，1 失败，5 跳过；失败是上述预加载项 |
| shared 全量测试 | 165 项：164 通过，1 失败；首次失败报告已另存 |
| shared 网络发现定向复跑 | 7 项全通过；因此保留竞态结论，不把偶发失败写成必现 |
| Android 单元测试 | 3 项全通过；只覆盖已有网络地址等纯逻辑，不覆盖音频和系统 API 兼容性 |
| desktop 测试 | 12 项全通过 |
| Lua 测试任务 | 复用既有成功结果：47 项，45 通过、2 跳过；本轮任务为 UP-TO-DATE |
| jassparser/server 测试任务 | NO-SOURCE；server 编译通过，不能写成有测试覆盖 |
| Android lintDebug | 未通过：79 errors / 128 warnings |
| 上游同步工具 | 基线状态核对完成；隔离准备、合并、冲突、备份、漂移与篡改拒绝测试通过 |
| 三个最小复现 | 缓存引用、buff 时长、头像登记残留均已确认 |

字体修复已进入本轮 core 测试：共享字体与 MOBA 自有字体分离，反复 MOBA↔RTS、相同/不同尺寸重建、packer 隔离均通过。没有再次发现“MOBA dispose 共享字体”的现存调用链。此前桌面真实 FreeType 中文验证的记录仍保留，但它不代替 Android 真机视觉验收。

## 建议实施顺序与验收

1. 先修旧系统联机兼容和 APK 构建身份，再修缓存引用、buff 时长、动态 UI 销毁及音频队列。每类修复独立提交，便于回退与跟随上游。
2. 将本轮复现转成正式回归测试；修复预加载与网络查询竞态；逐类处理 lint，建立发布前必须通过的检查。
3. 使用同一张地图、同一存档和画质，在目标手机验证：按住摇杆/技能瞄准/RTS 按键时反复切换；打开商店和模态框；字体首次出现新汉字；窗口尺寸变化；前后台及图形上下文丢失；退出对局、重进、读档。
4. 做至少一轮长局刷兵/召唤与反复创建自定义面板，记录内存、慢帧、音频恢复情况。这里才判断优化是否实际提升性能。
5. 验收后再打 Release APK，核对签名、版本、源码指纹并留存报告。此次审查没有改写此前 APK。

详细原始证据：

- [全库扫描清单](../.cache/moba-implementation/audit-inventory.json)
- [规则命中记录](../.cache/moba-implementation/audit-patterns.json)
- [最小复现输出](../.cache/moba-implementation/audit-probe.log)
- [全量测试与 lint 日志](../.cache/moba-implementation/audit-tests.log)
- [补充测试日志](../.cache/moba-implementation/audit-extra-tests.log)
- [联机首次失败原始报告](../.cache/moba-implementation/audit-lan-first-run.xml)
- [Android lint 报告](../android/build/reports/lint-results-debug.html)
- [上游同步测试结果](../.cache/moba-implementation/audit-sync-tests.log)
