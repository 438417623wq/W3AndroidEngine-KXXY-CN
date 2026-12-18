# 开心小元启动器合并清单

设置路径为「选项设置 → 开发 → 自定义内容下方 → 开心小元 → 启动器与测试」。上游调整设置布局时，跟随新版的自定义内容入口移动 KxHub。保留原有偏好键，分类数量从 Section.values() 读取。

- **启动器外观** 默认启用深色鎏金主题和全屏背景。HomePage 调用 KxLauncher 绘制按钮和版本切换。LauncherActivity 使用 LauncherBoard.fullScreenDevice，静帧、录制和实时场景共用 KxFeatures.placement。手机和平板首页都不显示发布来源提示，关于页保留 buildLine()。
- **启动器语言** Android 启动时由 KxFeatures.launcherLanguage 读取 LauncherLanguage.KEY，未设置或值无效时使用简体中文。外观与语言页和常规页共用选择，游戏语言继续按游戏数据设置。上游增加首次配置和导入提示时同步检查 values-zh-rCN。
- **后台恢复** KxResume 在对局切后台时确定策略。智能恢复默认保留最近 180 帧用过的纹理，低内存设备或可用内存高出系统低内存阈值不足 256 MiB 时按上游释放。极速恢复尽量保留所有纹理，系统报告低内存或达到阈值时仍释放。选择上游原版或关闭本板块时沿用上游策略。继续保留锁屏、联机和图形上下文丢失时的处理，返回时仍检查纹理是否就绪。
- **游戏数据导入** 首页头像下不显示导入按钮。板块内的「导入 ZIP」调用 openGameData(true)，由 DataFolderActivity 选择文件并交给 DataPackage 校验。保留首次配置、数据缺失和导入完成后继续导入的入口。地图、战役和资源包继续使用各自的导入流程。
- **兼容与模组** 这个独立板块默认关闭。用户手动设置过的板块开关和子项选择继续保留。
- **地图测试** AndroidLauncher 将 loadfile 和 dialogauto 交给 KxFeatures.configureMapTest。用 `--es loadfile /sdcard/Maps/test.w3x --es dialogauto 常规` 直启测试地图。答案支持 first、last、从 0 开始的序号和按钮文字片段。文字不匹配时沿用首项回退。普通对局或关闭测试开关时清空参数，MeleeUIMessages 每局重新读取，回放不自动操作。

合并后运行 KxFeaturesTest、MapExtensionsTest、LauncherLanguageTest、DataPackageTest 和 KxDialogAutoTest。设备验收时分别用手机和平板检查首次配置中文、首页、切换版本、打开 ZIP 选择器后取消、导入有效数据包，再从测试直启切回普通对局验证手动应答。用同一地图分别测试三种恢复模式，检查返回耗时、单位和头像显示，以及连续切换应用和锁屏唤醒后的表现。

## Bug

- [单位变身和建筑升级后模型消失](../core/src/com/etheller/warsmash/viewer5/handlers/w3x/MapViewerSimThread.java#L539)
- [开局短暂只显示建筑地基和黑影](../core/src/com/etheller/warsmash/viewer5/handlers/w3x/MapViewerSimThread.java#L693)
- [加载界面地图预览空白](../core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MenuLoadingScreen.java#L1001)
- [大量自定义战役返回主菜单卡顿闪退](../core/src/com/etheller/warsmash/launcher/GameCatalog.java#L540)
- [大量自定义游戏地图加载卡顿及闪退](../android/src/com/etheller/warsmash/android/CustomGamePage.java)
