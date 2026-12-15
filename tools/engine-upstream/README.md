# 引擎同步与操控保护

本目录跟踪 nikoltu/W3AndroidEngine；MOBA 六个文件的来源仍由 ../moba-upstream 独立管理。

manifest.json 记录本次上游提交、同步前快照、已审查的操控源码以及验证状态。
Test-ControlBaseline.ps1 只读检查引擎提交是否已合入，以及受保护代码是否新增、丢失或改变。
保护范围包含悬浮球、五模式路由、MOBA/RPG 实现、共用 UI/镜头/字体及配置入口。
代码变化会触发人工复核，不采用自动保留整份旧文件的合并策略。

在项目根目录执行：

```powershell
./tools/engine-upstream/Test-ControlBaseline.ps1
./gradlew.bat :core:test :android:testDebugUnitTest :android:assembleDebug :desktop:compileJava
```

如 wrapper 不能使用本机缓存，可以直接调用同版本 Gradle 的 bin/gradle.bat 执行上述任务。

下一次同步流程：

1. 保存本地工作，固定目标上游完整提交，在候选分支进行三方合并。
2. 运行基线检查，逐项审查报告。共用输入和界面可以更新，但不得改变本地操控的归属、配置和退出清理。
3. 运行回归测试。重点覆盖已保存 HeroArena 配置的 RTS/MOBA/RPG、按住控件切换、旧事件队列及字体所有权。输入测试必须同时覆盖直接实现 TouchTarget 的界面与真实地图使用的 TouchTarget.Source / HeldTouchTarget，验证模式进入/退出和双指事件，避免假界面通过而真机按键没有创建。
4. 完成设备上的悬浮球、三种自定义模式、高负载对局和前后台切换验证。未执行的项目保持 pending。
5. 审查通过后更新上游提交和受保护文件的 Git blob 值（git hash-object -- <path>），写入测试结果，再发布。不能只刷新哈希消除报错。

自动测试不能证明所有地图上的触控体验完全一致。设备验收与源码同步完成是两个独立状态。
