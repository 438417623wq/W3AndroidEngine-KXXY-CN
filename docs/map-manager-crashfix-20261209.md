# 自定义游戏入口闪退修复

地图管理列表初始化时调用了 `ListView.setSelector(Color.TRANSPARENT)`。
该重载的整数参数是 Drawable 资源编号；透明颜色的值为 0，Android 因而查找编号为 0 的资源并抛出 `Resources.NotFoundException`。此调用发生在地图列表页面显示之前。

修复：把列表初始化集中到 `MapLibraryListView`，传入 `new ColorDrawable(Color.TRANSPARENT)`，保留原有搜索、收藏、管理和删除功能。

验证：

- Android debug APK 构建成功。
- 在连接的 Android 设备上通过独立测试 APK 运行真实 Android 控件。测试直接编译生产代码 `MapLibraryListView.java`，不依赖游戏资源。
- 原来的 `setSelector(0)` 调用成功复现资源查找异常。
- 修复后的列表分别验证 0、1、1000 条地图数据、滚动到最后一项、清空数据和恢复数据，全部通过。
- 测试 APK 使用独立包名，运行后卸载；没有覆盖设备上的游戏。
- 设备安装的游戏是旧版，未直接验证用户新包的完整主菜单流程。

复测命令：`tools/test-map-list-device.ps1 -Serial <adb设备编号>`。
设备回归输出保存在 `build/map-list-regression/result.txt`。

交付：`KXXY-map-manager-crashfix-20261209.apk`，旁附 SHA-256 校验文件。
