# 0.5.917 源码复核与 APK 验证记录

日期：2026-12-15。版本：0.5.917（5917）。包名：com.warsmash.KXXY。应用名：War3开心版。

## 本次修复与 ASI 支持范围

- 外部资源包流程支持 .mpq、.mix、.asi：可导入 Mods 目录，校验可读资源，保存启用状态和加载顺序，并按普通资源包或覆盖包挂载。
- .asi 必须含可读取的 MPQ 资源；支持以 .asi 命名的 MPQ 及含嵌入 MPQ 的资源包。Windows ASI 插件的本机代码不在 Android 上执行。纯插件或损坏文件会被拒绝，失败导入不覆盖原有资源包。
- 修复触控、中文与颜色文本换行、RPG 攻击冷却、战役分类、旧存档计时器、传送后的行走动画及 UI 帧销毁相关问题，并更新相应回归测试。
- 修复共享局域网地址过滤、网络切换后的发现套接字重建及关闭/重开时读取端口的并发处理，更新 Android 与共享模块测试。

## 验证结果与限制

- 最终共享局域网源码修改后，重新执行 :android:assembleRelease，构建成功；用新产物覆盖 artifacts/War3-KXXY-0.5.917-stable.apk。
- Android 单元测试 14 项通过；共享模块测试 191 项通过。
- 当前保留的核心专项测试报告为 102 项、0 失败，覆盖 ASI 资源导入与优先级、触控、文本换行、UI 帧销毁、行走动画、存档、模拟线程和相关状态检查。其中 ModAsiArchiveTest 为 3 项通过。
- 此前全量核心测试执行了 2861 项，37 项失败、5 项跳过，不能表述为全量通过。多项 Lua 测试存在 UnsatisfiedLinkError：本机现有 DLL 为 32 位，测试 JVM 为 64 位；其他失败也不能全部归为环境问题。全量运行之后进行了修复与专项复测，尚未重新取得全量核心测试通过的结果。
- stabilityBaselineReview 与 stabilityReview 目录中的旧报告属于先前阶段，不能代替最终全量回归结果。
- 尚未完成原报告地图、ASI 实际资源包和多设备局域网的真机复测；Release 构建成功与专项测试通过不代表所有地图和设备均已验证。
- 构建存在 R8 对 BLP ImageIO 服务实现缺失的警告，以及 Gradle 弃用提示；本次构建仍成功。

## 最终交付 APK

- 文件：artifacts/War3-KXXY-0.5.917-stable.apk
- 大小：31,492,780 字节。
- SHA-256：3344f251146d0a522fcf44bd6965c79ea0bdd059a2bee8ac8c6cec006eed047a
- 直接读取 APK 核对：包名 com.warsmash.KXXY，版本 0.5.917，版本代码 5917，target SDK 36。
- ABI：armeabi-v7a、arm64-v8a、x86_64。
- Android apksig 验证成功，APK v2 签名有效；与保留的 0.5.916 APK 签名证书一致。
- 签名证书 SHA-256：55a6e7bdf0fe53e9641e4fc5c8cdb2df6889c2f62e75537f6fab50e014c12962。

## 复现命令

以下在项目根目录运行：

    & (Join-Path (Get-Location) 'gradlew.bat') :android:assembleRelease
    & (Join-Path (Get-Location) 'gradlew.bat') :android:testDebugUnitTest :shared:test
    & (Join-Path (Get-Location) 'gradlew.bat') :core:test --tests '*DoubleTapMapperTest' --tests '*LauncherLanguageTest' --tests '*FrameDestructionTest' --tests '*StringFrameWrappingTest' --tests '*WalkAnimationDistanceTest' --tests '*SavedObjectGraphTest' --tests '*BufferingRenderControllerTest' --tests '*SerialSimThreadTest' --tests '*StaticStateTest' --tests '*ArenaModeIsolationTest' --tests '*MapStartIssueTest' --tests '*MeleeUISelectionSortTest' --tests 'mpq.ModAsiArchiveTest'

按用户后续指示，宣传 ZIP 已移入回收站。源码与审查记录提交至现有 merge/upstream-0.5.467-port 分支，APK 与校验文件通过 GitHub Releases 预发布提供。签名私钥和密码配置不加入仓库。
