# 管线图层 SLD 分级显示优化

## 线样式（污水线/雨水线）规则结构

1. 远景（scale≥60000）：仅主干管（管径≥500）
2. 近景（scale<60000）：全部管线；`linejoin=bevel` + `linecap=square`
3. 流向箭头：**按管长分档出现**（`geomLength` 滤镜函数，避免箭头盖住短管、遮挡井/篦图标；每档保证线长≥2.5倍箭头尺寸）：
   - 长管 >20m：scale<4000
   - 中长管 10~20m：scale<2000
   - 中管 6~10m：scale<1000
   - 短管 0<长度≤6m：scale<500（退化 0m 线不画箭头）
4. 标注（4 条规则）：
   - 远档（scale 2000~4000）：仅 DN 单行，只标 >20m 长管，置于线上方
   - 近档（scale<2000，>6m）：DN+材质**两行合并为一个碰撞对象**（不会出现"一个显示一个被挤掉"），整组置于线下方
   - 字段缺失回退：仅 DN（线上方）/ 仅材质（线下方，低优先级）
   - 管径显示 `DN`+数值，用 `strReplace('\.0+$')` 去尾小数——**原 `strSubstring(0, strIndexOf('.'))` 在数值无小数点时 strIndexOf 返回 -1，导致管径标注整个消失**（实测确认的 bug）
   - 锚点：上标 (0.5,0)+disp 8 / 下标 (0.5,1)+disp -8，均与 12px 箭头保持 2px 间隙（原中心锚点+±10 与箭头重叠）
   - Halo 2.5px、`Priority`（管径 1000+d / 材质 100）、`conflictResolution`、文字防倒置（终点在起点左侧时 +180°）

> ⚠️ **geomLength 单位陷阱**：该函数返回图层原生 CRS 单位。`qj_*` 图层是 EPSG:4326 → 度（本地纬度 10m≈0.000107°，阈值按经向换算，经/纬向系数差约±8%）；同一样式还绑定在 `hxq_*`/`sty_*`（EPSG:4548，米）图层上——**米制下图长永远 >0.000107，分档退化为全部显示箭头（与旧版行为一致，无回归）**。若那些图层要启用分档，需复制一份把阈值改为米制（10 / 6）。

## 点样式（井/篦）规则结构

- 井：PNG 图标 + 同色实心圆 Mark 兜底，MaxScale **1000**
- 篦：同上，MaxScale **500**（数量多、重要性低，更近才显示）
- 兜底色：污水 `#209df3`、雨水 `#71e622`（与图标主色一致）+ 白描边

> ⚠️ 服务器上雨水篦的已发布样式名为 **`雨水点_簏`**（簏），与本地文件名"篦"不一致，重新上传时注意对准。

## 河道样式（河道.xml → 服务器样式 river_cyan）

- 两段式：窄河（Shape_Area/Shape_Leng < 0.0005）用 LinePlacement+followLine；面状（水库等）用 PointPlacement+maxDisplacement
- 标注 `repeat`：**1200**（原 150 导致一条河每 150px 重复一次同名标注，土桥河 23km 放大后满屏"土桥河"；1200 ≈ 每 1.5 屏一次，放大看局部仍有标注）
- 标注 `initialGap`：**600**（起点/源头位置不标注）
- ⚠️ **面要素标注陷阱**：TextSymbolizer 直接放在面要素上时不走线标注机制，`repeat`/`initialGap` 均无效——须加 `<Geometry><ogc:Function name="boundary">` 取边界线，这些选项才会生效

## 河道线样式（河道线.xml → 服务器样式 river_line）

线状河道图层（如 `nandaGIS:municipal_river`，源为 `海安市河道_track.shp` 等中心线数据）用，取色与面样式 `river_cyan` 对齐：

- 双线模拟面的「填充 + 描边」观感：`river_line_casing` 深青 `#178A8B` / 5px 打底，`river_line_core` 亮青 `#21E0E1` / 3px 压在上层（对应面样式的 `stroke` 与 `fill`）
- 标注字体、字号、白字黑 halo、`followLine` 均沿用 `river_cyan`，`maxAngleDelta 90`
- `repeat` / `initialGap` 下调为 **250 / 30**（面样式是 1200 / 600）：本数据集单条河道 0.5~6.9km、平均 2.7km，沿用 600px 首标注间距会让屏幕长度不足 600px 的河段**一个标注都不出**
- ⚠️ **空格裁切陷阱**：`O_Name` 形如「九里河 北凌河二级 2.1」，取河名需
  `strSubstring(O_Name, 0, strIndexOf(O_Name, ' '))`，但 `<ogc:Literal> </ogc:Literal>` 里的单个空格会被 XML 解析器裁成空串 → `strIndexOf` 恒为 0 → 标注全空。**必须写成 `<ogc:Literal><![CDATA[ ]]></ogc:Literal>`**

## 部署依赖

- `install-fonts.sh`：GeoServer 字体一键安装脚本（自动识别宿主机 systemd 与 Docker 容器两种部署）。字体缺失有两种表现：**完全无字体时 SLD 文字静默不渲染**（2026-09-09 于 192.168.1.124 实测确认）；**只有西文字体时中文画成豆腐块「□□□」**（2026-12-14 同一环境实测：`fc-list` 有 577 个字体、`fc-list :lang=zh` 为空）。新环境部署必须先跑：
  ```bash
  ./install-fonts.sh              # 装字体 + 自动重启 GeoServer
  ./install-fonts.sh --no-restart # 只装字体
  ```
  - 宿主机部署需要 `sudo`；Docker 部署无需 sudo，脚本会 `docker exec` 进容器执行 `apt-get install fonts-noto-cjk`
  - 容器内安装的字体在**容器被重建后会丢失**（`compose up --force-recreate`、换镜像），需重跑脚本
  - 覆盖 `style/` 下全部样式的字体需求：污水线/雨水线（SansSerif）、河道/河道线（Noto Sans CJK SC / WenQuanYi Zen Hei）


管线 WMS 图层低缩放层级渲染慢的根治方案：远景只画主干管，近景画全部管线。
对应样式已保存在本目录：

| 文件 | GeoServer 样式名 | 作用图层 |
|---|---|---|
| `污水线.sld` | `nandaGIS:污水线` | `qj_wsx`（污水组 qj_wsz 成员）|
| `雨水线.sld` | `nandaGIS:雨水线` | `qj_ysx`（雨水组 qj_ysz 成员）|

## 分级规则

- `scale >= 60000`（约 z13 及更远）：只画 **管径 ≥ 500** 的主干管
- `scale < 60000`（约 z14 起）：画全部管线
- 箭头、管径/材质标注：沿用原有规则（scale ≤ 2000 才显示，未改动）
- 点样式（污水点_井 / 雨水点_井 / 雨水点_簏）已有 scale ≤ 2000 限制，**无需改动**

## 可调参数（SLD 内有注释标注）

- 主干管阈值：两处 `<ogc:Literal>500</ogc:Literal>`，想更稀改 600 / 800
- 远近景分界：`60000`（MinScaleDenominator / MaxScaleDenominator）

## 应用步骤（样式改动后必须清缓存重建）

1. GeoServer → 数据 → 样式 → 污水线 → 编辑 → 全选替换为本目录 `污水线.sld` 内容 → 保存
2. 同样操作 `雨水线.sld`
3. 验证：数据 → 图层预览 → qj_wsx OpenLayers 预览；远景应只有主干管，街道级全部管线+箭头+标注
4. **清缓存**：切片缓存 → 切片图层 → qj_wsz、qj_ysz → 生成/清除 → 任务类型 Truncate，Grid Set 选 `WebMercatorQuad`，格式 image/png，提交
5. **重新 Seed**：对 qj_wsz、qj_ysz 各提交 Seed（WebMercatorQuad / image/png / zoom 0~16 / 线程 2）

## 已知取舍

- 污水线有 ~1400 条管径为空（`''`）的管线：数值过滤不成立，**远景不显示，近景正常**
- 雨水线管径为 `0` 的 ~120 条同样远景不显示
- 相关背景：见 GWC 缓存优化方案（vite 代理 `gwc/service/wms` + WMS 1.1.1 + 逐图层 WmsLayer）
