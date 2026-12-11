# RPG 附近掉落长按说明（2026-12-10）

版本：0.5.903-rpg-loot-info（5903）

安装包：dist/KXXY-v0.5.903-rpg-loot-info-20261210.apk

## 使用方式

- RPG 悬浮球操作中的“拾取”按钮：短按松手拾取最近物品；按住约 450 毫秒显示该物品说明，松手关闭说明。
- 展开“附近掉落”：短按某行松手拾取该物品；长按该行显示名称、图标与说明，松手关闭说明并保持列表展开。
- 查看说明不会在松手时拾取。滑动、额外手指按下、控制对象切换、物品消失或列表位置变化均取消待执行拾取。
- 地图对单个物品设置的说明优先显示；没有可用说明时显示“暂无物品描述”。
- 说明卡优先放在列表旁边，限制在屏幕范围内。仓库拾取保留原有操作。

## 验证

- 47 项拾取、背包与技能说明相关回归测试通过，其中新增拾取手势测试 17 项。
- Android 单元测试 14 项通过。
- Release APK 构建及必要的 Release lint 检查通过。
- 包名 com.warsmash.KXXY；版本名称与版本号、包内引擎版本信息已核对。
- APK v2 签名通过，证书与此前版本一致；zipalign 16 KB 页面对齐检查通过。
- 包含 arm64-v8a、armeabi-v7a、x86_64。
- 未进行设备安装或游戏内实机操作验证。

全量 core 测试共 2504 项，2461 项通过、36 项失败、7 项跳过，不能视为全量通过。失败包括 31 项桌面 Lua 动态库加载失败、3 项 Lua 地图判定相关断言、1 项翻译资源一致性断言和 1 项静态状态清单断言。本次相关的 47 项回归测试均通过；完整失败清单保存在 build/rpg-loot-info-delivery.json。

## 交付校验

- APK 大小：31,204,682 字节。
- SHA256：b0ae29fb2713bbdffd9c0e4406e2e34907e20ec14a006b2eab2d4abb59f07a3e。
- 证书 SHA256：55a6e7bdf0fe53e9641e4fc5c8cdb2df6889c2f62e75537f6fab50e014c12962。
- 同目录提供 .apk.sha256 校验文件。
- 构建日志：build/rpg-loot-release.log。
- 全量 core 测试日志：build/rpg-loot-final.log。
- Android 测试日志：build/rpg-loot-android-tests.log。
- 签名、版本校验记录：build/rpg-loot-info-signature.txt、build/rpg-loot-info-badging.txt。
