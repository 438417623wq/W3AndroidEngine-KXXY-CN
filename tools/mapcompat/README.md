# mapcompat — 地图脚本还原与包检查

这个目录是"让一张 KK 平台的图能在本引擎里跑起来"的离线部分：把图里真正执行的脚本还原成 JASS，写回一个副本，
再交给引擎去加载。**原图永远不会被改写**，产物全部落在 `.cache/kk-map-compat/`（不进版本库）。

引擎侧的兼容代码在 `core/src/com/etheller/warsmash/compat/`，说明见 `docs/compat-board.md`。两个目录的分工：
引擎管"这段脚本要的 native 有没有"，这里管"图的脚本长什么样、怎么取出来"。

## 目录

| 路径 | 作用 |
|---|---|
| `restore/convert.py` | 一张图的脚本还原驱动：按地图键（`west` / `zombie` / `legion`）找到源图，解包、还原脚本、写回新 MPQ |
| `restore/probe.py` | 探测图的包结构：列出 entry、打印每个候选脚本的头若干字节、展开僵尸岛的隐藏流 |
| `inspect/mpqr.js` | 自带哈希表解密的 MPQ 读取器（Node，无依赖），查单文件用 |
| `inspect/reader.cjs` | 另一个 MPQ 读取器，处理加密块的 4 字节对齐与 `FIX_KEY` |
| `inspect/check-pack.cjs` | 打印四张图的包头、表位置与脚本 entry 头，用于判断"这张图用的哪种打包" |
| `maps.json` | 台账：每张图的源文件哈希、还原方式、指令数、产物、验证到哪一步 |

## 依赖（都不入库）

1. **Python 3.8+**，带 `pathlib`。机器上 `PATH` 里的 python 是微软商店占位程序，必须用真实的解释器绝对路径调用，并加 `-X utf8`。
2. **`map-doctor-reference/`**：公开仓库 [`devoltzz/devos-map-doctor`](https://github.com/devoltzz/devos-map-doctor) 的只读 checkout，
   提供 `doctor.mpq.kk_mpqpack` / `doctor.mpq.mpqread` / `doctor.script.kkwe` / `doctor.script.j2b`。
   放进本目录（`tools/mapcompat/map-doctor-reference/`）即可，`convert.py` 会按相对路径找它。
   它是第三方代码，不复制进引擎，也不复制进这个仓库。
3. **Node 12+**，只给 `inspect/` 下的 `.cjs` / `.js` 用，不需要 `npm install`。

## 跑法

```bash
# 还原一张图（产物写到 .cache/kk-map-compat/<键>.w3x）
python -X utf8 tools/mapcompat/restore/convert.py west

# 先看一张图的包里有什么（会把候选脚本落成 <哈希>-<entry> 文件）
python -X utf8 tools/mapcompat/restore/probe.py

# 包结构一览（路径写在脚本顶部，改一行即可）
node tools/mapcompat/inspect/check-pack.cjs
```

`convert.py` 和 `probe.py` 里的源图根目录目前是写死的 `F:/KKKKKKKK/Warcraft III：Frozen Throne/Maps/dz/rpg`，
换机器时改这一行。参数化（`--root`）是下一步，改之前先在 `maps.json` 里对过一遍哈希。

## 还原方式速查

| 图 | 脚本在哪 | 怎么取 |
|---|---|---|
| 西方8 | `kkmap.jc` 字节码（`war3map.j` 只有一行注释） | `kkwe.bytecode` → `kkwe_decompile.recover` |
| 军团5 | `war3map?.bin`，2SAJ/j2b 字节码 | `j2b.bytecode` → 同一个 recover |
| 僵尸岛 | `kkmap.jc` 在 MPQ 之后的 XOR+LZMA 隐藏流里 | `kk_mpqpack.probe_map` / `unpack(every=True)` 再还原 |
| 刷魂环 | `war3map.j` 就是明文 JASS | 不需要还原 |

## 还原后的自检（不要跳过）

1. 从写出的 MPQ 里把 `war3map.j` **读回来，与生成的脚本逐字节比对**——这一步只保证封装写对了。
2. 用 headless 跑固定步数（`desktop` 的 `HeadlessLauncher`，见交接文档里的命令），确认推进到与上次相同的步数。
3. 装机实测。逐字节相等不等于语义等价：类型是推断出来的，`no_clash=True`、`proof=False`，**没有经过回编译证明**。

## 红线

- 不改原图；产物只写 `.cache/`。
- 不上传任何东西：不复刻、不提交、不推送。
- 不为了"能跑"去伪造平台权益（账户、商城、存档），也不做在线行为。
