# 开心小元启动器合并清单

设置路径为「选项设置 → 开发 → 自定义内容下方 → 开心小元 → 启动器与测试」。上游调整设置布局时，跟随新版的自定义内容入口移动 KxHub。保留原有偏好键，分类数量从 Section.values() 读取。

- **启动器外观** 默认启用深色鎏金主题和全屏背景。HomePage 调用 KxLauncher 绘制按钮和版本切换。LauncherActivity 使用 LauncherBoard.fullScreenDevice，静帧、录制和实时场景共用 KxFeatures.placement。手机和平板首页都不显示发布来源提示，关于页保留 buildLine()。
- **游戏数据导入** 首页头像下的快捷入口和板块内的「导入 ZIP」均调用 openGameData(true)，由 DataFolderActivity 选择文件并交给 DataPackage 校验。关闭首页入口仍可从板块导入。保留首次配置、数据缺失和导入完成后继续导入的入口。地图、战役和资源包继续使用各自的导入流程。
- **地图测试** AndroidLauncher 将 loadfile 和 dialogauto 交给 KxFeatures.configureMapTest。用 `--es loadfile /sdcard/Maps/test.w3x --es dialogauto 常规` 直启测试地图。答案支持 first、last、从 0 开始的序号和按钮文字片段。文字不匹配时沿用首项回退。普通对局或关闭测试开关时清空参数，MeleeUIMessages 每局重新读取，回放不自动操作。

合并后运行 KxFeaturesTest、DataPackageTest 和 KxDialogAutoTest。设备验收时分别用手机和平板检查首页、切换版本、打开 ZIP 选择器后取消、导入有效数据包，再从测试直启切回普通对局验证手动应答。
