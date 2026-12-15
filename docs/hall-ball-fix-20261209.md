# 联机悬浮球遮挡修复（2026-12-09）

安装包：KXXY-v0.5.891-hall-ball-fix-20261209.apk
版本：0.5.891-hall-ball-fix（5891），包名：com.warsmash.KXXY。

修复内容：
- 联机信息卡片上下放不下时，优先放在悬浮球左右侧。
- 悬浮球的绘制与触摸顺序位于卡片上方，空间不足、两者重叠时仍能点击球关闭。
- 信息卡片右上角新增独立的“×”关闭按钮，点击区域为 48dp。
- 卡片宽高按窗口范围限制，长房间名最多两行，保证关闭按钮可见。
- 游戏按触摸起点分配事件，并保留整个拖动手势，避免快速拖动离开旧位置后事件被游戏接走。

验证：
- Android 单元测试 14 项通过，其中新增布局回归测试 7 项，覆盖截图比例、四角、左右边缘、竖屏、成员列表增长和小窗口。
- Android 13 设备上的独立测试应用通过 7 组原生控件检查：九个位置、重叠兜底、成员刷新、快速拖动、20 次连续开关等。悬浮球使用 MotionEvent 经游戏 Activity 的分发方法测试，独立关闭按钮通过 performClick 检查。
- Release 构建通过，APK v2 签名验证通过，证书与现有 controlfix 安装包一致。包含 arm64-v8a、armeabi-v7a 和 x86_64。
- 未进行实际联机对局复测。独立测试应用和测试入口未包含在交付的 Release APK 中。

SHA-256：31fafc6c379d62b7961729a1d86f4ad809d44ab3fa3e9906953d47944046963f

构建日志：build/hall-ball-fix-build.log
设备测试记录：build/hall-ball-qa/device-results.txt
交付记录：build/hall-ball-fix-delivery.json
