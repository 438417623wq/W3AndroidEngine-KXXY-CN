# 0.5.916 源码复核记录

日期：2026-12-15。版本：0.5.916（5916）。包名：`com.warsmash.KXXY`。

## 本次修复

- Android 默认模拟模式由 `ON` 改为 `SERIAL`。模拟仍使用独立线程，但每步完成后渲染线程才继续工作，避免 RPG/LOL 界面扫描单位集合时模拟线程同时修改集合。测试启动参数和系统属性仍能显式覆盖模式。
- 空字符串帧保留布局与空行高度，跳过无内容的绘制。此项是防护优化；日志本身不足以证明空字符串就是两次字形崩溃的根因。串行调度同时消除了模拟与渲染并发使用非线程安全文本状态的条件，但字体崩溃仍需原地图真机复测。
- 新增连续空行、颜色控制码、缺失字形与串行线程交接、异常传播的回归检查。

## 验证结果与限制

- 此前签名 Release APK 构建成功，包名、应用名、版本、APK v2 签名与三种 ABI 已核对。
- 独立源码集运行了 342 项相关测试：310 项通过，32 项失败。新增四项回归检查通过；现有模拟线程十项检查通过。
- 用修复前 `80dc8f48` 的 `SingleStringFrame` 覆盖运行相同相关测试（排除只有新版本才支持的空帧绘制检查），仍有相同 32 项失败；失败名称及错误信息完全一致。Android 启动配置不参与这些核心测试。
- 32 项既有失败：中文/混色换行六项；RPG 连续发令冷却预期一项；自动攻击测试夹具仍将 `pauseSources` 当作 `EnumSet`，而现有源码已改为 `int`，导致初始化失败二十五项。后两类不能据此宣称 RPG 攻击行为已完成回归。
- 普通完整核心测试在编译阶段有 72 处旧接口/已废弃 Hero Arena 引用错误；Android 单元测试有 11 处 `AndroidLanNetwork` 旧接口引用错误。均未绕过或改写原有测试的断言。
- 旧 `Test-ControlBaseline.ps1` 清单引用已废弃 MOBA/Mobile 类，且大量基准早于现有自定义功能，不能作为本次保护功能核验通过的依据。
- 尚未完成原报告地图真机复测，不代表整个合并版本已没有缺陷。

## 复现命令

```powershell
# 针对本次防护及现有线程的 14 项检查
.\gradlew.bat -I tools/local-build.init.gradle -I tools/stability-review.init.gradle :core:stabilitySmokeTest

# 更宽的相关功能检查；当前预期仍有上文列出的 32 项既有失败
.\gradlew.bat -I tools/local-build.init.gradle -I tools/stability-review.init.gradle :core:stabilityReview
```

APK 和宣传 ZIP 保留在本地 artifacts 目录，不加入源码提交；签名私钥和本地配置不上传。
