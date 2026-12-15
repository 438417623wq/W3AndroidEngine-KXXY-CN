# KXXY 控制层源码导出（悬浮球 + RTS / MOBA / RPG 操作）

- 来源仓库：`F:/War3 cn`（W3AndroidEngine-KXXY-CN，Warsmash Reforged 分支）
- 导出提交：`07a8f7c9`（"Restore MOBA and RPG HUD through map touch target sources"）
- 版本：`versionCode 5888 / versionName 0.5.888`
- 导出日期：2026-12-08
- 规模：59 个文件 / 1,258,832 字节（zip 约 333 KB）
- 许可：AGPL-3.0（MOBA 部分另含 Veigar890/Warsmash-Mobile-MOBA 的上游实现，见文末）

> 说明：这是**控制层切片**，不是可独立编译的工程。文件按仓库原路径镜像存放，直接覆盖回仓库对应路径即可；完整编译仍需要 `core` / `android` 的其余代码与 libGDX 依赖。逐文件行数、字节数与 SHA-256 前 12 位见 `MANIFEST.txt`。

---

## 1. 这套操作模式是什么

五种主模式，同时只启用一种（`ControlScheme`）：

| 枚举 | ini 值 | 界面 | 定位 |
|---|---|---|---|
| `MOUSE_KEYBOARD` | `Mouse` | 原生键鼠 | 桌面式，鼠标+键盘 |
| `TOUCH` | `Touch` | 原生触控 | 战役/休闲：拖地图、点目标 |
| `RTS` | `RTS` | 悬浮球 + 自定义按键层 | 即时战略：热键、编队、框选、造建筑 |
| `MOBA` | `Moba` | 左下摇杆 + 右下战斗簇 | 类 Dota：普攻/技能拖瞄/物品/商店 |
| `RPG` | `Rpg` | 摇杆 + 环形技能盘 + 模块化 HUD | 角色扮演：单英雄、物品、拾取、NPC |

`ControlScheme.usesMobileControls()` 判定 MOBA/RPG（走 `MeleeUIMobile`/`MeleeUIRpg` 的手势接管），`usesFingers()` 判定除键鼠外全部，`usesNativeTouchLayout()` 只认 `TOUCH`（上游 Classic/DoubleTap/Smart/HeroArena 是原生触控的子布局，不是主模式）。

悬浮球在**五种模式下都存在**，但按键层只在 RTS 下创建/显示；RPG 模式下首次切入会自动把球从右下战斗区挪到左侧安全带。

---

## 2. 目录与文件职责

### `floating-ball/` —— 悬浮球本体与它带的界面（Android 视图层）

| 文件 | 行 | 职责 |
|---|---|---|
| `android/.../RtsOverlay.java` | 3126 | **核心**。`FrameLayout` 悬浮层：`BallView`（球体绘制/拖拽/吸附/收起）、操作控制台（面板）、虚拟按键层、按键编辑器、RPG 布局编辑器入口。含 `chooseScheme()` / `applyScheme()`。 |
| `android/.../RtsOverlaySettings.java` | 140 | SharedPreferences 持久化：scheme、球坐标、收起态、pan/box/zoom、比例、渲染倍率、震动、原生控件开关、按键书、RPG 摇杆与 HUD 布局 JSON。 |
| `core/.../touch/RtsOverlayState.java` | 292 | **进程内单例状态**：引擎与 Overlay 共用的唯一真相（pan 0.5–2×、box 120–500ms、zoom 0.6–3×、比例/渲染倍率/震动、右键、按键层可见、`RtsLayoutBook`、RPG 摇杆参数、RPG HUD 布局）。 |
| `android/.../RtsHaptics.java` | 79 | 震动马达封装，0–3 档。 |
| `android/.../RtsIcons.java` | 905 | 36 个内置矢量图标 + 图标名到路径的绘制；球面标记也走这里（`RtsIcons.glyph`）。 |
| `android/.../RtsKeyView.java` | 443 | 单个虚拟键的视图：形状（圆/圆角/胶囊/方）、圆角半径、大小、透明度、配色、文字/图标/两者、按下态。 |
| `android/.../RtsKeyEditor.java` | 1141 | 按键属性卡（属性页 + 图标页两 Tab）、复制/删除/重置。 |
| `android/.../RtsEditToolbar.java` | 229 | 编辑器顶部工具条（加键/删键/设置/图标/撤销/重做/完成/方案）。 |
| `android/.../RtsEditorWidgets.java` | 693 | 编辑器通用控件：滑块、分段选择、色板、开关等。 |
| `android/.../RtsIconPicker.java` | 357 | 六列图标库网格，支持自定义图库与删除回退。 |
| `android/.../RtsDialog.java` | 291 | 统一风格的列表/输入/确认对话框。 |
| `android/.../RtsLayoutDialogs.java` | 118 | 布局书的新建/重命名/删除/切换对话框。 |
| `android/.../RtsLayoutTransfer.java` | 181 | 布局导出/导入（`Download/Warsmash/rts`、分享、剪贴板）。 |

### `rts/` —— RTS 输入逻辑（与平台无关，可单测）

| 文件 | 行 | 职责 |
|---|---|---|
| `core/.../RtsTouchAdapter.java` | 625 | 把手势翻译成引擎事件：点击、双击右键、框选、平移、捏合缩放、**一键放置建筑**（`tap(x,y,pen,placeAtOnce)`）。 |
| `core/.../RtsGestureListener.java` | 242 | 单指拖动=平移、按住后拖=框选、单点=左/右键、双击同点=右键、双指=平移+缩放。 |
| `core/.../RtsKeyBinding.java` | 311 | 一个键 = 动作 + 修饰键 + 触发方式（Tap / Latch / Delay 150–600ms）。 |
| `core/.../RtsKeyCatalog.java` | 261 | 约 110 个动作，分九组（常用/字母/数字/F 键/方向/符号/小键盘/鼠标/编队）。 |
| `core/.../RtsKeyLayout.java` | 244 | 按键命中测试、分辨率无关（比例 + dp）、JSON 序列化（带版本）。 |
| `core/.../RtsKeySkin.java` | 226 | 五套内置主题 + 自定义配色。 |
| `core/.../RtsLayoutBook.java` | 304 | 最多 16 个具名布局的增删改切与整本存储。 |
| `core/.../RtsOverlayState.java` | 292 | 同 `floating-ball/`（两处同一文件，方便分组阅读）。 |

### `moba/` —— MOBA 操作界面

| 文件 | 行 | 职责 |
|---|---|---|
| `core/.../MeleeUIMoba.java` | 560 | MOBA 专属逻辑：镜头跟随（含瞄准偏移 `aimPanX/Y`）、编队快捷、技能/物品的键位映射、`update()`。 |
| `core/.../MobaControlAdapter.java` | 83 | 进入/退出、输入权限、中文词条、镜头速度、可见性、绘制前镜头同步、独立字体创建。 |
| `core/.../MeleeUIMobile.java` | 4437 | 移动 HUD 主体：摇杆、技能盘、拖拽瞄准、物品栏、命中与绘制。 |
| `core/.../MeleeUIMobileShop.java` | 2305 | 移动商店面板。 |
| `core/.../MobileAimShape.java` | 151 | 技能瞄准形状（线性/锥形/圆形/点）。 |
| `core/.../MobileButtonFeel.java` | 133 | 按钮手感（缩放、按压反馈）。 |
| `core/.../MobileHealthBars.java` | 170 | 移动端血条/蓝条。 |

### `rpg/` —— RPG 操作界面

| 文件 | 行 | 职责 |
|---|---|---|
| `core/.../MeleeUIRpg.java` | 3866 | RPG HUD 全部绘制与手势：摇杆、攻击球（含小兵/城门筛选）、四技能、外圈停止/守住/拾取/翻页、物品栏、属性栏、顶栏胶囊、拾取抽屉、Toast、自定义命令。含 `ensureLayout()` 布局公式与 `fillRoundRect`/`strokeRoundRect`/`drawPill`/`drawPlatedText` 绘制原语。 |
| `core/.../RpgControlAdapter.java` | 83 | RPG 生命周期与隔离策略（独立字体、资源进出、模式切换清场）。 |
| `core/.../RpgHudLayout.java` | 341 | **17 个可配置模块**（minimap/units/topActions/topResources/topMenu/inventory/pickup/stop/hold/npc/joystick/classicStats/combat/skill1–4），每模块 dx/dy/scale/alpha/visible；`skillGeometry()` 给出四技能圆心半径，游戏与安卓编辑器共用。 |
| `android/.../RpgLayoutEditorView.java` | 678 | 在悬浮球里直接拖拽 RPG HUD 模块的编辑器（坐标与 `ensureLayout()` 同步）。 |

### `shared/` —— 五模式共用的输入/设置底座

| 文件 | 行 | 职责 |
|---|---|---|
| `core/.../ControlScheme.java` | 43 | 五模式枚举与能力判定。 |
| `core/.../TouchSettings.java` | 209 | `[Touch]` 配置读写，含旧键 `TouchScheme` 回落。 |
| `core/.../TouchInputRouter.java` | 812 | **跨线程输入总线**：Overlay 在 Android UI 线程，引擎在渲染线程；`pressKey/releaseKey/clickMouse` 入队，引擎每帧开头应用；含最小按压时长（90ms，平移键 180ms）与 `scheme()`。 |
| `core/.../VirtualModifiers.java` | 110 | 三路修饰键通道（手指 / 笔 / 按键锁存），`MeleeUIInput` 统一查询。 |
| `core/.../GestureRecognizer.java` | 448 | 原生触控手势识别（上游）。 |
| `core/.../GestureListener.java` / `PointerEvent.java` / `TouchLayout.java` / `TapOrders.java` / `HeldTouchTarget.java` | 83/52/95/73/208 | 手势回调、指针事件、原生触控子布局、点击指令、按住目标。 |
| `core/.../MeleeUIInput.java` | 2505 | 引擎侧输入分发（按模式配置适配器）。 |
| `core/.../ControlGroupBar.java` | 386 | 原生命令组条，RTS 下可隐藏。 |
| `android/.../AndroidLauncher.java` | 1384 | `installRtsOverlay()`：创建 settings → `new RtsOverlay(...)` → 挂到 Activity 根布局；`Listener.onSchemeChanged` 回调引擎。 |
| `android/.../OptionsPage.java` | 1241 | 设置页“控制”项：五模式下拉、各模式快捷设置、布局文件入口。 |

### `docs/` 与 `tests/`

- `docs/rts-touch.md` —— RTS 悬浮层完整设计说明（球、控制台、手势、按键、布局、编辑器、限制）。
- `docs/moba-controls.md` —— MOBA 操作、模式互斥与退出清理、字体所有权、上游同步流程。
- `docs/releases/20261208-control-isolation-sync.md`、`20261207-moba-audit-fix.md`、`code-audit-20261207.md` —— 变更与审查记录。
- `tests/` —— `ControlSchemeTest`、`RtsKeyComboTest`、`RtsKeyLayoutTest`、`RpgHudLayoutTest`、`MobaControlAdapterTest`、`MobaFontOwnershipTest`、`RpgControlAdapterTest`、`ArenaModeIsolationTest`（无设备可跑的逻辑覆盖）。

---

## 3. 悬浮球实现要点（`RtsOverlay`）

### 3.1 结构

```
RtsOverlay (FrameLayout)
├─ ball      : BallView            球的绘制与触摸
├─ panelHolder/panelCard/panel    操作控制台（可滚动、上下渐隐、指向箭头）
├─ grid      : RtsGridBackdrop     编辑器网格背景
├─ keyLayer  : FrameLayout         虚拟按键层（仅 RTS）
├─ toolbar   : RtsEditToolbar      编辑器工具条
├─ editor    : RtsKeyEditor        按键属性卡
└─ rpgLayoutEditor : RpgLayoutEditorView   RPG HUD 编辑器
```

### 3.2 球体绘制（`BallView.onDraw`，自下而上）

1. **软阴影**：`BlurMaskFilter(4.5dp)`，按下时更深；因为模糊只在软件 Canvas 出效果，`setLayerType(LAYER_TYPE_SOFTWARE)`。
2. **盘面**：`0xF21D2629` 实心圆，半径 `BALL_DP(52dp)/2 - 1.5dp`。
3. **顶部高光弧**：`drawArc(200°,140°)`，白色 24% alpha，1px——让圆盘“凸起”而不是一块平色。
4. **状态环**：按下时环宽从 `r*0.085` 变 `r*0.17`；颜色 `ballRing` 向目标色缓动（面板/编辑器打开时转琥珀），不硬切。
5. **模式标记**：RTS 交叉剑、原生触控手指、键鼠鼠标；RPG/MOBA 用准星。标记与“收起双竖条”交叉淡入淡出，alpha 直接写进颜色（图标绘制会覆写 paint 颜色）。
6. **角标**：仅 RTS，画在朝向屏幕内侧的一角——鼠标图标上填充当前 `L/R` 键（`ACCENT` 青 / `WARN` 橙）；锁存键数量用小琥珀标签显示。

### 3.3 拖拽、吸附与收起

- 位置存**屏幕比例**（`ballX/ballY`），旋转/换分辨率不丢。
- 抬起后 `snapBall()`：吸附到最近的左/右边缘，`BALL_MARGIN_DP=6dp`；随后 `postDelayed(collapseRunnable, 3000)`。
- 3 秒无操作 `collapse()`：`ballTuck` 0→1 动画，只留 `BALL_TUCKED_VISIBLE=0.54` 的宽度在屏内，标记淡出、双竖条淡入（“拉我”）。再触摸立即 `setTucked(false)`。
- 球的“视觉中心”`ballCenterX()` 在“完全展开”和“收起”两个位置间按 `ballTuck` 插值，面板/箭头/避让都读这个值，所以收起时面板不会跟着跑。
- 按压缩小、拖动放大（按下态 + 拖动位移驱动），配 `COLLAPSE_DELAY_MS`、`BALL_MOVE_MS=160`、`PANEL_OPEN_MS=200`、`CONTROL_MS=160` 四条时长。

### 3.4 操作控制台（面板）

分段切五模式；`L/R` 切换落点鼠标键；锁存键列表 + “全部释放”；原生控件开关（命令组条 / Shift 键，RTS 专用）；按键层显示/布局/编辑；实时滑杆（平移速度、框选按住时长、视野缩放）；画面比例（铺满/16:9/16:10/4:3，仅收窄世界视口，UI 仍占满屏）；渲染倍率（100/85/75/60/50%，只降不升）；震动档位；布局文件导入导出。

面板打开时球环变琥珀，`closePanel()` 后重新计时收起。

### 3.5 RPG 避让（`clearRpgCombatZone()`）

RPG 战斗簇占右下角，球默认位置会压住技能键。首次切入 RPG 时若球在 `x>0.56 && y>0.40`，就用 260ms `DecelerateInterpolator` 把球移到左侧安全带 `(0.06, ≈0.595)`（竖屏/比例不同时按 `0.47+r`–`0.72-r` 取中）；之后球归玩家，不再自动搬。

### 3.6 模式切换（`chooseScheme` / `applyScheme`）

```
chooseScheme(target)
  ├─ releaseAll()                     释放所有锁存键
  ├─ settings.setScheme(target)       写 SharedPreferences
  ├─ listener.onSchemeChanged(target) → 引擎 router / MeleeUI.controlSchemeChanged()
  ├─ applyScheme(target)              清理旧模式视图、重建面板
  └─ closePanel() + Toast("已切换 …")
```

`applyScheme()` 的顺序是“先关旧、再开新”：非 RTS 时退出编辑、清空按键层；非 RPG 时关闭 RPG 布局编辑器，是 RPG 时执行一次避让；然后 `updateKeyLayerVisibility()` → `buildPanel()` → 重新安排收起计时。切回原模式不会恢复之前的操作（符合 `docs/moba-controls.md` 的隔离约定）。

---

## 4. RTS 操作

| 手势 | 结果 |
|---|---|
| 单指拖动 | 平移镜头（× 平移速度） |
| 单指按住→拖动 | 框选 |
| 单指点击 | 左键（层切到 `R` 则右键） |
| 同点双击 | 右键（“移动后攻击”“买后用”） |
| 双指 | 平移 + 捏合缩放 |

按键三要素：**动作**（约 110 个，九组）+ **修饰键**（Shift/Ctrl/Alt）+ **触发**（Tap 即按即放 / Latch 一次按住再点释放 / Delay 静止 150–600ms 才发）。鼠标键与 `L/R` 开关禁止 Latch（否则会一直点）。

锁存永不“隐形”：键点亮、球上角标计数、控制台列出全部并给“全部释放”、切模式/退出/开编辑器/暂停都强制释放。

跨线程：`TouchInputRouter.pressKey/releaseKey/clickMouse` 入队 → 引擎帧首应用；单帧内按放会被吞掉，所以最小按压 90ms（平移键 180ms）。修饰键统一走 `VirtualModifiers` 三通道（手指/笔/锁存），引擎只问一处。

放置建筑只需一次点击：`RtsTouchAdapter.tap(..., placeAtOnce=true)` 同帧放地基并确认；非法位置保留 ghost，可再点别处。

---

## 5. MOBA 操作

- 左摇杆移动英雄；右攻击键普攻，支持小兵/建筑目标筛选。
- 技能点击快捷施法，或拖动出现 `MobileAimShape` 瞄准、松手释放，拖到 X 取消；技能旁 `+` 学/升。
- 六格物品栏：使用、拖动、丢弃、给予；附近物品可拾取。
- 镜头跟随、滑屏查看、小地图、信使、移动商店；具体按钮由地图单位/技能/物品数据决定。
- 选中商店/酒馆/建筑时保留原生命令面板；菜单与脚本对话框优先吃输入。
- **字体所有权**：`MobaControlAdapter.createFont` → `GameUI.generateOwnedFont` → `FontGeneratorHolder.generateOwnedFont`，不借公共字号缓存，退出时释放；否则 MOBA→RTS→MOBA 会取到已释放字体（`MobaFontOwnershipTest` 覆盖）。

---

## 6. RPG 操作

- 左下摇杆（缩放 1.20–3.60，默认 2.63；死区 0–0.25，默认 0.02；松手后镜头继续跟随 0–10s，默认 3s）。
- 攻击球在右下 `(w-0.195s, 0.182s)`，半径 `0.098s`（`cSc` 为战斗簇缩放）；四技能绕球布在角度 `186°/154°/122°/88°`、半径 `0.302s`，技能半径 `0.058s`（第 4 个 `0.065s`），学/自动施法小圆在 `r*0.72` 对角。
- 第二圈 `outerR = 0.44s`：停止 154°、守住 122°、翻页 100°、拾取 186°、取消在左侧；拾取抽屉贴外圈底部。
- 物品栏 `0.068s` 槽、`invTop 0.070s`；属性栏宽度上限 `0.30w`、中心 `0.375w`，按摇杆右缘与拾取钮反向收缩（4:3 屏不重叠）。
- 配色收敛为四档语义色 `TINT_GOLD/TEAL/SLATE/DANGER`，文字统一 1px 以内的宽度自适应（超宽自动缩字号），压在图标上的标签用 `drawPlatedText` 铺底板。
- `RpgHudLayout` 把 17 个模块的 `dx/dy/scale/alpha/visible` 存成 JSON；游戏与 `RpgLayoutEditorView` 用同一套 `skillGeometry()`，所以编辑器里看到的就是实机位置。

---

## 7. 关键参数速查

| 参数 | 值 | 位置 |
|---|---|---|
| 球直径 / 边距 / 收起保留 | 52dp / 6dp / 54% | `RtsOverlay` |
| 收起延迟 / 球移动 / 面板动画 | 3000ms / 160ms / 200ms | `RtsOverlay` |
| 最小按压（普通 / 平移键） | 90ms / 180ms | `RtsOverlay`、`TouchInputRouter` |
| 平移速度 / 框选按住 / 视野缩放 | 0.5–2× / 120–500ms / 0.6–3× | `RtsOverlayState` |
| 震动档 | 0–3 | `RtsOverlayState` |
| 布局数量 | 16 | `RtsLayoutBook` |
| 撤销深度 | 40 | `RtsOverlay.HISTORY_LIMIT` |
| RPG 摇杆缩放 / 死区 / 跟随 | 2.63 / 0.02 / 3.0s | `RtsOverlayState` |
| RPG 技能角度 / 内半径 / 外半径 | 186,154,122,88° / 0.302s / 0.44s | `RpgHudLayout.skillGeometry`、`MeleeUIRpg` |

---

## 8. 怎么用这份代码

1. **只读/检索**：直接在本目录搜索，路径与仓库一致，方便对照 `git blame`。
2. **还原到工程**：把 `android/`、`core/` 覆盖回 `F:/War3 cn` 同名路径；这些文件就是提交 `07a8f7c9` 的内容，不会产生差异。
3. **编译验证**（本机经验）：
   ```bash
   env -i PATH="/mingw64/bin:/c/Program Files/Eclipse Adoptium/jdk-21.0.13.9-hotspot/bin:/usr/bin:/c/Windows/system32" \
     ./gradlew --no-daemon -Dorg.gradle.jvmargs=-Xmx1g :core:compileJava :android:compileDebugJavaWithJavac
   ```
   控制层相关单测：
   ```bash
   ./gradlew :core:test --tests "*Rts*" --tests "*Rpg*" --tests "*Moba*" --tests "*ControlScheme*"
   ```
4. **二次开发注意**：
   - `RtsOverlay`、`RtsOverlaySettings`、`MeleeUIMoba`、`MeleeUIRpg` 等都是**包私有**（package-private），外部复用必须放在同包或改可见性。
   - 悬浮球依赖 Android 视图体系；core 侧只能通过 `RtsOverlayState` 单例与 `TouchInputRouter` 交互，不要在 core 里反向 new Android 类。
   - 改 RPG 布局时，`ensureLayout()` 与 `RpgLayoutEditorView` 的预览坐标必须同步改，否则编辑器与实机不一致。
   - 维护上游时保留 MOBA 的 `createFont` 独立创建路径，不能改回 `rootFrame.generateFont()` 后再 `dispose()`。

---

## 9. 来源与许可

- 工程本体：W3AndroidEngine-KXXY-CN（Warsmash Reforged 分支），AGPL-3.0。
- MOBA 操控界面移植自 [Veigar890/Warsmash-Mobile-MOBA](https://github.com/Veigar890/Warsmash-Mobile-MOBA)，参考提交 `2252a8f13994403a5e47ff85a65d86df52a2a002`；`MeleeUIMoba`、`MeleeUIMobile`、`MeleeUIMobileShop`、`MobileAimShape`、`MobileButtonFeel`、`MobileHealthBars` 保留原作者实现与注释，并按本项目五模式切换、RTS 悬浮球、中文界面与画面比例逻辑适配。
- 上游跟随记录：`tools/moba-upstream/manifest.json` 与 `docs/moba-controls.md`。
