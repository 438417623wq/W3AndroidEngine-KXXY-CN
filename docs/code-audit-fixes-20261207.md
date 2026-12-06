# 审查修复与打包验收（2026-12-07）

对应 docs/code-audit-20261207.md 的 A1–A6 及四项补充问题。本次保留已有 MOBA/RTS 模式和字体所有权修复，未替换为另一个上游版本。六个操控文件的基线仍为 2252a8f13994403a5e47ff85a65d86df52a2a002。

## 已落地

| 问题 | 修复 |
| --- | --- |
| A1 旧 Android 联机 API | API 30 起使用 clearCapabilities；API 26–29 移除原有三个默认 capability，保留 VPN、热点等无公网验证的网络。Android lint 不再报告此 API 缺口。 |
| A2 寻路缓存保留单位 | 记录本阶段占用格子，失效时清空两个对象槽；内存预算计入占用索引。保留四叉树回退、边界及旧存档重建。 |
| A3 buff 刷新时长 | 时长相同复用；时长改变则移除并重建。回归覆盖 1→5、5→1、相同时长、暂停及死亡后的重新添加。 |
| A4 动态界面销毁 | 统一释放嵌套控件及存放在祖先容器的逻辑子控件，清理名称／上下文／事件和脚本登记；头像 Scene 仅释放一次；事件编号保留空位，避免迟到的网络事件指向新控件。共享字体、模型、纹理不随控件销毁。 |
| A5 发布源码身份 | 找到 Gradle/Windows 丢失空 Git 配置值的原因并修复；可靠定位 Git，错误可见；只对构建输入计算指纹。发布遇到无效身份会失败。APK 内实际身份在下方核对。 |
| A6 前后台声音竞态 | SoundPool 播放、暂停、恢复、停止及前后台状态进入同一队列；保留单独暂停；后台恢复单个声音不会提前出声；淘汰的暂停播放会停止并清除登记。声音文件加载仍同步。 |
| 性能日志 | 64 条有界待写队列，每条最多 2048 字符，批量后台写入；512 KiB 运行中滚动限制，写入失败不会中断游戏。超出队列容量时保留新记录。 |
| 类预加载 | 使用真实 StatBuffType 类型，取消对其编译器合成 $1 名称的依赖。 |
| 联机端口查询 | 查询在网络线程读取稳定快照，处理已关闭地址；未打开时直接返回 -1，不等待尚未启动的线程。 |
| Android lint | 修复真实兼容缺口和字符串参数类型；给已有系统版本保护的辅助方法补标注；只在已核实误报的位置抑制单条规则。未全局关闭 NewApi 或建立整批错误基线。 |

## 验证记录

- 最终发布构建检查通过；补充逻辑子控件清理及未启动端口查询后，相关回归和核心全量测试再次通过。
- 真实 Windows FreeType 中文测试通过：20 次 MOBA/RTS 切换、相同／不同大小重建、新增汉字、共享字体保持可用、纹理句柄无残留。GL 调用采用记录器，不是 Android 实机视觉验收。
- 上游同步工具测试通过：准备隔离、合并、冲突拒绝／解决、备份、固定版本、本地漂移及来源篡改拒绝；manifest 已记下宿主修复，六个操控文件补丁未改动。
- 源码身份测试通过：只改日志身份不变；新源码改变身份；模拟缺少 Git 时 :android:preReleaseBuild 被拒绝；恢复输入后身份一致。
- 本轮未连接到可用 Android 设备：已配置的无线调试设备为 offline，重新连接仍不可用，SDK 中没有模拟器可执行文件。

## 仍需真机验收

旧系统 API 26／29 上的联机、热点与 VPN；实际 GPU 字体显示；持键和施法途中切换模式；快速前后台音频；长局刷兵内存与帧时间。自动化与静态检查通过不等于已证明这些机型及场景不存在问题。本次没有实测帧率提升百分比。

## 本地证据位置（不随源码上传）

- .cache/moba-implementation/fix-tests-final.log：第一轮全部通过的跨模块测试。
- .cache/moba-implementation/fix-boundary-tests.log：补充边界测试。
- .cache/moba-implementation/fix-release.log：最终发布构建与测试。
- .cache/moba-implementation/fix-font-native.log：真实 FreeType 回归。
- .cache/moba-implementation/fix-identity-tests.log、.cache/release-identity-tests/：源码身份正反向测试。
- .cache/moba-implementation/fix-sync-tests.log：上游同步工具验证。

## 最终产物

正式 APK：[Warsmash-0.5.138-MOBA-audit-fix-20261207.apk](https://github.com/438417623wq/W3AndroidEngine-KXXY-CN/releases/download/v0.5.138-moba-audit-fix-20261207/Warsmash-0.5.138-MOBA-audit-fix-20261207.apk)

- 应用 ID：com.etheller.warsmash.android。
- 版本：0.5.138-rts，versionCode 5138；本轮未提升版本号。
- 实际包内源码身份：03a8ec8+626fd9635fbe5370；dirty=true 表示打包时包含尚未提交的修改。发布标签指向随后提交的源码与文档，APK 保留原始验证文件；包内基线提交号与发布提交不同。
- 文件大小：8,052,188 字节（约 7.68 MiB）。
- APK 签名 v2 验证通过；证书与 dist 中现有正式发布包一致。
- 证书 SHA-256：55a6e7bdf0fe53e9641e4fc5c8cdb2df6889c2f62e75537f6fab50e014c12962。
- 最低 Android API 26，目标 API 36；包含 arm64-v8a、armeabi-v7a、x86_64 的 GDX、FreeType、Lua 和项目本地库。
- ZIP 完整性及 16 KiB ZIP 对齐检查通过；包内 build.properties 与构建输出一致；DEX 确认包含本轮新增的音频队列、日志器、销毁及缓存修复代码。
- SHA-256：f43aef43b5be3e1181f8dd05280e2a6eca1dbfb2917e34bd3eae7345bdb93302.

| 模块 | 测试数 | 通过 | 跳过 | 失败／错误 |
| --- | ---: | ---: | ---: | ---: |
| core | 1499 | 1494 | 5 | 0 |
| shared | 167 | 167 | 0 | 0 |
| android | 8 | 8 | 0 | 0 |
| desktop | 12 | 12 | 0 | 0 |
| lua | 47 | 45 | 2 | 0 |

最终 core 和 desktop 测试实际执行；shared、Android 已在此前补充边界测试阶段执行通过，最终发布命令复用相同输入的结果；Lua 本轮复用已有成功结果。jassparser 与 server 测试为 NO-SOURCE，server 编译通过。测试总计 1,733 项，1,726 通过、7 跳过、0 失败／错误；其中 Lua 的 47 项是缓存结果。

- Android lint debug: 0 errors / 137 warnings。
- Android lint release: 0 errors / 133 warnings。

保留的 lint 警告主要包括格式字符串数量、无障碍、绘制分配、注解建议和未使用资源；本次没有宣称整个项目零警告。R8 仍提示桌面 ImageIO 插件服务项的两条既有警告，发布任务成功。

Gradle 重新生成 release 输出目录时清理了此前放在其中的 MOBA-font-fix 命名副本，因此未能重新对那个文件作签名比较；本次与 dist 中现有正式包比较签名并确认一致。此前 dist 中其他包未改动。本次 APK 和校验文件另存 dist，避免下一次构建清理交付文件。

安装包验证证据：.cache/moba-implementation/fix-apk-verification.json、fix-apk-signature.log、fix-apk-alignment.log、fix-apk-badging.log；测试汇总：fix-test-summary.json。
