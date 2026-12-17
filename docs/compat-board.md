# compat 板块 — 地图平台兼容的唯一落点

从 0.5.915 起，**所有为地图/平台做的兼容改动都放进这个板块**，不再散落到引擎各处。本文是这个板块的契约：
放什么、怎么加、什么留在外面、怎么验证。

- 代码：`core/src/com/etheller/warsmash/compat/`
- 离线部分：`tools/mapcompat/`（脚本还原与包检查，见该目录 README）
- 原图永不改写；一切产物落 `.cache/kk-map-compat/`；**不上传任何东西**

地图兼容工作按本板块追踪。注册、profile、报告、平台语义和离线地图工具属于本板块；
引擎原生数据读取器里的通用格式修复仍在读取器本身，并在本板块登记为底层适配。
接线代码只负责把本板块的行为接到 JASS、帧系统、输入系统或地图加载路径。

## 当前实现位置

| 位置 | 本板块中的职责 | 归类 |
|---|---|---|
| `core/src/com/etheller/warsmash/compat/` | 平台 native 家族、profile、空实现和缺口报告 | 核心实现 |
| `core/src/com/etheller/warsmash/parsers/jass/Jass2.java`、`MapScriptNatives.java` | 安装 compat 模块，并允许地图声明板块提供的 native | 接线 |
| `core/src/com/etheller/warsmash/parsers/jass/FrameNatives.java` | Dz 帧 ID 与 Blz 帧后端互通、平台帧事件和对齐值转换 | 帧宿主桥；注册及私有帧状态留在宿主 |
| `core/src/com/etheller/warsmash/parsers/jass/ReforgedInputNatives.java` | Dz 按键、鼠标、同步事件接到现有输入与玩家事件流 | 输入宿主桥 |
| `core/src/com/etheller/warsmash/viewer5/handlers/w3x/ui/MeleeUIInput.java` | 过场期间地图脚本对话框仍可接收点击 | UI 宿主桥 |
| `core/src/com/etheller/warsmash/viewer5/handlers/w3x/simulation/players/CPlayer.java`、`CPlayerMouseButtonEvent.java`、`CommonTriggerExecutionScope.java` | 鼠标按钮事件分发及触发器作用域 | 输入宿主桥 |
| `shared/src/com/etheller/warsmash/util/NativeGapSink.java`、`jassparser/.../NativeJassFunction.java` | 把“已声明但无实现”的调用转给地图报告 | 跨模块接线 |
| `core/src/com/etheller/warsmash/units/DataTable.java`、`StandardObjectData.java`、`viewer5/.../CUnitData.java`、`rendersim/ability/AbilityDataUI.java` | SLK 公式缓存、重复表头和 rawcode 索引的兼容读取 | 数据加载适配，保留在解析热点 |
| `core/src/com/etheller/warsmash/util/ArgbImage.java`、`ImageUtils.java` | Android 无 AWT 时读取 TGA 贴图 | 资源加载适配 |
| `core/src/mpq/MPQArchive.java` | 读取表位于头部之前的 MPQ 偏移 | 地图容器格式适配 |
| `android/.../OptionsPage.java`、`MapExtensions.java`、`AndroidLauncher.java` | 分别保存地图兼容与外置模组开关，进入游戏时读取，保留自动跑图参数 | 安卓设置与接线 |
| `tools/mapcompat/` | 地图脚本还原、包检查和源图台账 | 离线工具 |
| `core/test/.../compat/`、`parsers/jass/`、`units/`、`mpq/`、`simulation/` | 模块、桥接、数据表、MPQ 和地图 native 的回归覆盖 | 验证 |

新增地图兼容行为时先落在 `compat` 包或 `tools/mapcompat`，并更新本表；需要宿主私有状态时，
只在宿主保留接线和最小访问接口。数据格式修复继续留在对应读取器，避免把通用解析规则耦合到地图运行时。

## 目录与职责

| 文件 | 职责 |
|---|---|
| `CompatModule` | 唯一入口。`Jass2` 只调一行；读属性、挑 profile、按家族注册、装报告 |
| `CompatContext` | 家族拿到的上下文：脚本程序、viewer、simulation、UI、`add()`、`stubNative()`、`silentNative()` |
| `NativeFamily` | 家族接口：`id()` / `provides(name)` / `register(ctx)`。家族是 profile 的开关单位 |
| `BitStringFamily` | `bits`：只做计算的调用——位运算、浮点位转换、`DzGetColor`、`JNString*` |
| `DzApiFamily` | `dz`：`Dz*` / `JN*`——账户与服务器值、sync、单位与选区、窗口与时钟、云端查询 |
| `ExFamily` | `ex`：`EX*`——平台 Lua 脚本入口与运行时写能力数据（都只能空实现，理由写在类注释里） |
| `XFamily` | `x`：`X_*` 白名单三件（不是整族放行） |
| `Stub` | 一次"没有实现但必须回答"的调用：原因、回答值、被调用次数。首次调用说一行日志 |
| `CompatReport` | 会话报告 `compat-report.json`：注册了哪些家族、哪些调用空实现、哪些声明了却没代码 |
| `MapProfile` / `CompatProfiles` | 地图档案：按地图名匹配，决定启用哪些家族、是否允许空实现 |
| `Arguments` | 读参数 / 造返回值的公共转换 |

## 一次调用怎么走

```
地图脚本声明 native
  → MapScriptNatives.refusal 用 CompatModule.provides 判断"是不是平台的调用"
  → 地图加载到第 8 片时 CompatModule.install(...)
      → 地图名（war3map.w3i）→ CompatProfiles.forMap → MapProfile
      → 四个家族按 profile 逐个 register(CompatContext)
          → ctx.add(name, fn)            真实现
          → ctx.stubNative(name, 值, 理由)  没有实现，回答声明类型需要的值
          → ctx.silentNative(name, 理由)   没有实现，也不需要返回值
      → CompatReport.install()：接上缺口记录、注册退出钩子、写第一份文件
  → 脚本调用时：有实现就走实现；没实现走 Stub（计数 + 首次一行日志）；
    根本没注册的名字走 jassparser 的告警路径 → NativeGapSink → 记进同一个报告
```

## 三个决策点

| 决策 | 怎么定 | 什么时候改 |
|---|---|---|
| 哪些家族启用 | `MapProfile`，缺省全开 | 某张图明确不需要某族时，给它一条自己的 profile |
| 空实现能不能接受 | `stubsAllowed`，缺省能 | 找缺口时用 `-Dwarsmash.compat=strict`，第一个空实现直接中断 |
| 地图怎么认 | 地图名包含片段（`CompatProfiles.ENTRIES`） | 新图跑通后加一条，报告里就能认出它 |

运行时开关：

```
-Dwarsmash.compat=off       跳过 bits、dz、ex、x 四个家族和本局报告，保留宿主帧、输入与数据读取功能
-Dwarsmash.compat=strict    第一个没有实现的调用直接抛错
-Dwarsmash.compat.profile=  按 id 指定 profile，忽略地图名
```

Android 从 0.5.923 起，在「选项设置 → 游戏数据 → 自定义内容」下方分别提供「地图兼容 (Compat)」和「外置模组资源包」。两项均默认关闭，首次升级也需要手动开启。启动器独立保存两项选择，下一次进入游戏时读取。需要平台扩展的跑图测试请先开启地图兼容。桌面端仍使用 JVM 参数，默认开启兼容。

旧版导入资源包时会自动写入 `[Mods] Enabled=1`。Android 加载配置时只在内存中用手动开关覆盖此字段，保留已选资源包、顺序与覆写优先级。导入资源包不会改变总开关。

## 加东西的三种场景

**1. 补一个平台的 native**

- 有语义 → 放进对应家族的 `register(...)`，用 `ctx.add`。
- 只能空实现 → `ctx.stubNative(name, 值, 一句话理由)`；理由要写"为什么这里做不到"，不是"TODO"。
- 需要引擎内部状态 → 在引擎类上**只加一个 public 访问器**（如 `MeleeUI.getSelectedUnitCount()`），逻辑仍写在本板块。

**2. 加一个家族**

实现 `NativeFamily`，在 `CompatModule.FAMILIES` 里登记，`provides` 写清它认哪些名字。
家族实例**按地图加载复用**，所以 `register()` 开头要清自己的状态。

**3. 加一张地图**

先直接跑（generic profile），拿到 `compat-report.json`；再决定要不要写实现；
最后在 `CompatProfiles.ENTRIES` 加一条名字片段，并在 `tools/mapcompat/maps.json` 记一笔。

## 留在板块外的东西（例外清单）

下面这些实现文件不在 `compat/` 包里，但它们仍属于本板块的登记范围。它们依赖宿主类的私有状态；
新增同类改动时按同样方式处理并更新此表：

| 位置 | 为什么不能搬 | 搬动前置条件 |
|---|---|---|
| `FrameNatives.registerPlatformFrames`（Dz 帧 15 个 + `platformAlias`） | 直接操作 Blz 帧注册表、`Registration` 内部类的存档字段、渲染队列 | 先把帧注册表抽成 host 接口，且不动存档语义 |
| `ReforgedInputNatives` 的 `Dz` 按键/鼠标注册 | 与 Blz 输入注册共用事件作用域与按键表 | 先抽输入 host |
| `MeleeUIInput.scriptDialogClick` | 需要 `rootFrame` 命中测试与 `mouseDownUIFrame` 状态机 | 抽一个"对话框点击"入口 |
| `CPlayer.fireFrameButtonEvents` + `CommonTriggerExecutionScope.frameMouseScope` | 事件列表与作用域是玩家的私有结构 | 同上 |
| 数据层：`DataTable.slkCellValue`、`StandardObjectData`/`CUnitData` 的 rawcode 过滤、`MPQArchive.tableOffset`、`ImageUtils` 的 TGA 分支 | 解析器热点路径，抽出去只会多一层调用 | 不需要搬；保持"就地修 + 专属测试类" |

规则：**语义在板块内，访问器在宿主里，一行一个**。不要往宿主类里塞业务逻辑。

## 报告

开启地图兼容后，加载地图会写 `compat-report.json`（Android 在应用 files 目录，桌面在 `Gdx.files.local`，
取不到时落系统临时目录；路径会在日志里打一行 `compat report: ...`）。

```json
{
  "map": "军团战争 5",
  "profile": "kk-legion",
  "families": { "bits": 23, "dz": 44, "ex": 6, "x": 3 },
  "stubs": [ { "name": "EXExecuteScript", "calls": 2730, "reason": "..." } ],
  "gaps":  [ { "name": "DzAPI_Map_GetPlayerMmr", "calls": 12 } ]
}
```

- `stubs`：说明过的空实现，**只列这张图真的调用过的**，按名字计数。数量大 = 这张图真的靠它。
  注册了但没被调用的不列，否则每张图都会看到一堆与它无关的条目。
- `gaps`：脚本声明了、但没有任何家族注册的名字。**这是下一个要写的实现**。
- 文件在第一次遇到空实现时就写一次，进程被杀也留得下；正常退出再写最终计数。

## 验收

```bash
# 单元（板块自身 + 输入桥 + 帧桥）
<gradle> :core:test --tests '*CompatModuleTest' --tests '*PlatformInputTest' --tests '*PlatformFramesTest'
# 全量回归 + 产物
<gradle> :core:test --tests '*PlatformInputTest' --tests '*PlatformFramesTest' --tests '*CPlayerMouseEventTest' \
  --tests '*FrameUnregisterTest' --tests '*FrameNativesSaveTest' --tests '*MPQArchiveTest' --tests '*DataTableSlkTest' \
  --tests '*MapScriptNativesTest' --tests '*CUnitDataHeaderTest' --tests '*MpqDataSourceReadTest' :core:jar :android:assembleDebug
```

装机判定：进图后 `logcat` 里除"这一局第一次遇到某空实现"的说明行外，不应出现新的
`had no native implementation`；`compat-report.json` 的 `gaps` 应为空或只含已知的云端类调用。
