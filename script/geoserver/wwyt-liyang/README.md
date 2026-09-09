# wwyt（溧阳）智慧排水系统 管线/节点样式参考

来源网站：http://36.156.142.210:18080/wwyt/#/home （智慧排水综合管控GIS系统，上海启呈）
GeoServer：http://36.156.142.210:18080/geoserver （匿名可访问，SLD 原文件为 GBK 编码，已转 UTF-8）
工作区：`LYPS`（溧阳排水）

## 图层与样式对应

| 用途 | 图层 | 默认样式 | 本地文件 |
|---|---|---|---|
| 管线（线，低/中 zoom） | `sys_014_tancexbtjinfo_sde` | `tcgx-ly` | style/管线-tcgx-ly.sld |
| 管线视图（高 zoom ≥17，`lineView` 角色） | `sys_014_tancexbtjinfo_sde_mv`/`_view` | `tclx-ly` | style/管线视图-tclx-ly.sld |
| 管点（点，minZoom 17） | `sys_014_tancedbtjinfo_sde_mv` | `tcgd-ly` | style/节点-tcgd-ly.sld |
| 行政边界 | `sys_014_xzbj` | `bj` | 未导出 |
| 行政区划 | `sys_014_xzqh` | `xzqh` | 未导出 |

## 双样式分工架构（核心设计）

前端把管线拆成两个 WMS 图层，zoom 17 为切换点：

- **`tcgx-ly`（简化版）**：纯色线 + 箱涵加粗，无任何标注 → 低/中 zoom 瓦片渲染快、缓存友好
- **`tclx-ly`（详注版，54 规则）**：流向箭头 + DN/标高标注，只在 zoom ≥17 加载

## 层级显示规则（比例尺口径：GeoServer OGC 0.28mm 像素）

**管点（tcgd-ly）按重要性分档 MaxScaleDenominator：**

| 档位 | 类别 | MaxScale |
|---|---|---|
| 常显（无限制） | 雨水/污水排放口 | ∞ |
| 市政井类 | 雨水井/污水井/合流井 | 1000 |
| 小区井类 + 其余 | 井(小区)、篦、化粪池、预留口、进水口、其它点 | 500 |

**流向箭头（tclx-ly）按管段长度 gdcd 渐进出现：**

| 管长 | 市政 | 小区 |
|---|---|---|
| 长管（>10m / >5m） | 显示至 scale 4000 | 显示至 scale 2000 |
| 中管（6-10m / 3-5m） | 显示至 scale 1000 | 显示至 scale 500 |
| 短管（≤6m / ≤3m） | 显示至 scale 250 | 显示至 scale 125 |

**标注（tclx-ly）分 zoom 档、按管长门槛、字段缺失回退：**

| 比例尺档 | 市政 | 小区 |
|---|---|---|
| 1000~2000 (zoom19) | 仅 DN 单行，只标 >12m 长管 | （无） |
| 500~1000 (zoom20) | DN+bg 两行合并（>12m）；6-12m 仅 bg 单行；字段缺失回退单行 | 仅 DN 单行，>6m |
| <500 (zoom21+) | DN+bg 两行（>6m）+ 回退规则 | DN+bg 两行（>3m）+ 回退规则 |

## 线条样式

- 全部实线：普通管 width 1，**箱涵（gg 字段含 X）width 2** 表达粗细差异
- `stroke-linejoin=bevel` + `stroke-linecap=square`：多段衔接处方正无缺口

## 标注工程细节（重点可借鉴）

1. **DN 与 bg（标高）两行合并为一个 TextSymbolizer**（Concatenate + 空行控制间距）→ 作为一个碰撞对象，不会出现"DN 显示了、bg 被挤掉"的半残标注
2. **`<se:Priority>1000 + gdcd`**：碰撞时长管标注优先保留
3. **`conflictResolution=true`** 开启标注避让
4. **文字防倒置**：`if between(textrotate,90,270) then textrotate+180 else textrotate`
5. **旋转角/流向角是预计算字段**（`rotate`、`textrotate`，存在数据库视图里），SLD 里只做 `<Rotation><ogc:PropertyName>` 引用，不在渲染时算 atan2
6. Halo 2.5px 白色 + Arial 10 bold；锚点 (0.5, 0) 底部居中 + DisplacementY 7 上偏
7. 流向箭头：`equilateral_triangle` Mark，Size 8，`Rotation = rotate 字段`（PointSymbolizer 在线要素上自动落中点）

## 前端加载方式（供参考）

- WMS 端点：`/geoserver/LYPS/wms`，`FORMAT=image/png8`，WMS 1.1.1，EPSG:4326，`gutter:40`
- 前端用 **CQL_FILTER** 控制显隐/过滤（而非多图层）：
  - 线：`gwlx in ('雨水管','污水管','合流管') and gs in ('市政','小区','单位','企业')`
  - 点：`lbmc in (...) and gsxx in (...)`，且点图层 `minZoom: 17` 才加载
- 行政边界走 GWC WMTS（`/geoserver/LYPS/gwc/service/wmts`，EPSG:4326 栅格）

## 管线样式要点（tcgx-ly，12 条规则）

按 **归属(gs) × 管类型(gwlx) × 是否箱涵(gg 含 X)** 组合渲染，纯色实线，`linejoin=bevel`、`linecap=square`：

| 归属 | 类型 | 颜色 | 宽 |
|---|---|---|---|
| 市政 | 雨水管 | `#002673` | 1 |
| 市政 | 污水管 | `#734c00` | 1 |
| 市政 | 合流管 | `#780c6f` | 1 |
| 小区/单位/企业 | 雨水管 | `#005ce6` | 1 |
| 小区/单位/企业 | 污水管 | `#a87000` | 1 |
| 小区/单位/企业 | 合流管 | `#e600d3` | 1 |
| 箱涵（gg 含 X） | 雨水/污水/合流 | `#064ca3` / `#6b4a06` / `#4d1247` | 2 |

> 箱涵规则不分市政/小区（两端值相同），仅加粗到 2。

## 管点样式要点（tcgd-ly，26 条规则）

按 **归属(gsxx) × 类别(lbmc)** 组合，每个 PointSymbolizer 采用
**ExternalGraphic（icons/*.svg）+ Mark（兜底方块）+ Size 12** 双保险结构：

| 类别 | 图标 | 兜底 fill | MaxScale |
|---|---|---|---|
| 雨水井 | YSJ.svg | `#ff9e17` | 市政 1000，小区 500 |
| 污水井 | WSJ.svg | `#d5b43c` | 市政 1000，小区 500 |
| 合流井 | HLJ.svg | `#780c6f` | 市政 1000，小区 500 |
| 雨篦 | YB.svg | `#e77148` | 500 |
| 污篦 | WB.svg | `#e77148` | 500 |
| 化粪池 | HFC.svg | `#8d5a99` | 500 |
| 雨水/污水排放口 | YSPFK/WSPFK.svg | `#becf50` / `#beb297` | 无限制 |
| 雨水/污水进水口 | YSJSK/WSJSK.svg | `#cfd0d0` / `#e6e7e7`（circle） | 500 |
| 雨水/污水预留口 | YSYLK/WSYLK.svg | `#ff9e17` / `#e8718d` | 500 |
| 其它/探测点/非普查区 | XGD.svg | `#002673` | 500 |

> 原始 SLD 注释说明：比例尺口径按 GeoServer OGC 0.28mm 像素；图标不含 -ZJG 版本，沿用溧阳老版 GD 样式。

## 其他可用的该站样式（未导出，可按需拉取）

`/geoserver/styles/<名称>.sld` 可直接匿名下载：
`tclx-ly`（管线上视图版，186KB）、`TCGX`、`TYGD`、`tcgd-ly`、`wsbz0421`、`wsline`、`QXJB`、`YLD`、`bj`、`xzqh`、`syzt_gaoliang1` 等。
