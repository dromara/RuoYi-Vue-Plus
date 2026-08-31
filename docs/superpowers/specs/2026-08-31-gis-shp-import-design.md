# 管网/管点 SHP 文件导入设计

- 日期：2026-08-31
- 分支：gis-v1.0.0
- 状态：已确认（方案+字典缺口方案均经用户确认）

## 1. 背景与目标

现有 GIS 数据导入入口 `/gis/layer/importAndPublish` 仅支持 Excel：Excel → GeoTools 生成 SHP → 发布 GeoServer → 写 `gis_layer`。业务库 `gis_pipeline` / `gis_pipeline_node` 是另一条独立 Excel 导入链路，与图层发布不联动。

本项目新增 **SHP ZIP 通用导入**能力：上传 shp（zip 打包），一次完成：

1. 解析 shp（含 dbf 属性、几何、Z 值）；
2. 批量写入业务库 `gis_pipeline` / `gis_pipeline_node`（供列表、详情、统计、地图点击出详情）；
3. 原始 ZIP 直接发布到 GeoServer 成图层并写 `gis_layer`（保留全部原始属性）；
4. 返回导入统计。

导入源数据：全椒县雨污水管网普查 shp（5 图层，约 5 万管点 + 5.4 万管线，WGS84/EPSG:4326，UTF-8）。已通过 GeoServer WFS `shape-zip&format_options=charset:UTF-8` 重新导出为中文完好版本，存放于 `南大GIS/南大gis数据/shp_zip_utf8/`。

### 非目标

- 不做 PostGIS/geometry 列存储（维持现有"经纬度 double + GeoServer SHP"双轨架构）。
- 不做导入断点续传/异步任务（数据量 10 万级，同步接口 + 批量插入可承受，沿用 120s 超时）。
- 不做 GeoJSON 导入（gt-geojson 依赖已在，可作后续扩展）。
- 井盖属性（cover_mate/cover_shap/cover_size）不入业务库（表无对应列），仅保留在发布的图层属性中。

## 2. 源数据分析

| 图层 | 几何 | 记录数 | 字段风格 |
|---|---|---|---|
| qj_wsj 污水检查井 | PointZ | 13,745 | `text`(编号)、`ground_ele`、`well_depth`、`appurtenan`(节点类)、`pipe_types`、`type`(SEWAGE_WELL) |
| qj_wsx 污水管线 | PolylineZ（另 433 条 Null） | 17,860 | `start_poin`/`end_point`、`material`、`pipe_diame`、`start_buri`/`end_burial`、`flow_direc`、`burial_typ`、`Shape_Leng` |
| qj_ysj 雨水检查井 | PointZ | 26,511 | `text`、`type`(节点类)、`ground_ele`、`road`、`cover_mate`/`cover_shap`/`cover_size`、`well_depth` |
| qj_ysl 雨水篦 | PointZ | 10,085 | `newtext`(编号)、`节点类`、`GRD_EL`、`COVER_MT`/`COVER_SH`/`COVER_SZ`、`DEPTH`（与其他图层命名不一致） |
| qj_ysx 雨水管线 | PolylineZ | 36,107 | 同 wsx 风格 + `order_asc`、`matching_t` |

数据特征与容错要求：

- 编号前缀区分管网类型：`WS*`→污水（SEWAGE），`YS*`→雨水（RAIN）。
- 管线起止节点编号（`start_poin`/`end_point`）与管点编号直接对应，可建立软关联（`gis_pipeline.start_node_id`/`end_node_id` 存节点编号字符串）。
- 脏值：空串、`#N/A`、占位数值 `0`（Excel join 痕迹）、误填编号前缀（`WS`/`YS`/`DN`）、`污水`/`雨水` 等文本，需按字段级规则清洗。
- 污水管线含 433 条 Null 几何记录，跳过并计数。
- `Shape_Leng` 单位是度，不可直接作长度；`total_length` 用几何测地线长度计算（米）。

## 3. 整体流程

```
前端 layer-import-modal 上传 SHP ZIP ──► POST /gis/layer/importShp (multipart)
                                              │
                                              ▼
                                  ShpFileParser（GeoTools，解压到临时目录）
                                  ├─ 识别几何类型：Point → 管点 / LineString → 管线
                                  ├─ 字段别名映射（见 §4）
                                  ├─ 坐标系：按 .prj，非 4326 自动重投影（gt-epsg-hsql）
                                  └─ 脏值清洗 + 字典值归一/转换（见 §5）
                                              │
                        ┌─────────────────────┴─────────────────────┐
                        ▼                                           ▼
               业务库批量入库                          GeoServer 发布
               gis_pipeline_node /                    原始 ZIP 直接 createShapefileDataStore
               gis_pipeline（分批 1000 条）            （不重新生成 shp，保留全部属性）
               编码已存在 → 跳过并计数                 写 gis_layer（geometryType 按实际、
                                                      srs 取 .prj、published=true）
                        └─────────────────────┬─────────────────────┘
                                              ▼
                            返回 ShpImportResultVo：
                            图层类型 / 总数 / 入库数 / 跳过数(重复编码、
                            空几何) / 发布结果(previewUrl) / 告警信息
```

发布失败不回滚入库（数据已在库，图层可重发）；入库失败整体回滚事务并返回错误。

## 4. 字段别名映射

通用化核心：目标字段 → 候选源字段名列表（按序取第一个存在的列）。同时覆盖英文缩写（qj_* 风格）、中文（`管线和管点` 文件夹风格）、qj_ysl 风格三套命名。

### 4.1 管点（Point → gis_pipeline_node）

| 目标字段 | 候选源字段 | 说明 |
|---|---|---|
| nodeCode | `text` / `newtext` / `Text` / `POINT_NO` | 必填，缺失则该条跳过并计数 |
| nodeType | `type` / `节点类` / `appurtenan` | 经字典归一（§5） |
| longitude / latitude | 几何 X/Y | PointZ 直接取 |
| groundElevation | `ground_ele` / `GRD_EL` | 为 0/空时兜底取几何 Z |
| wellDepth | `well_depth` / `DEPTH` | 脏值（0）置空 |
| pipelineType | 编号前缀推断 | `WS*`→SEWAGE、`YS*`→RAIN |

### 4.2 管线（LineString → gis_pipeline）

| 目标字段 | 候选源字段 | 说明 |
|---|---|---|
| startNodeId / endNodeId | `start_poin` / `起点`；`end_point` / `终点` | 存节点编号字符串（软关联） |
| pipeMaterial | `material` / `材质_1` | 经字典归一（§5） |
| pipeDiameter | `pipe_diame` / `管径_1` | 脏值（0）置空 |
| startBurialDepth / endBurialDepth | `start_buri` / `起点埋`；`end_burial` / `终点埋` | 脏值（0）置空 |
| flowDirection | `flow_direc` / `流向` | `顺`→1、`逆`→0、`0` 置空 |
| constructionMethod | `burial_typ` / `埋设类` | `直埋`→OPEN_CUT，`0` 置空 |
| totalLength | 几何测地线长度 | 米；GeoTools geodesic 计算 |
| pipelineCode | `start_poin`-`end_point` 拼接 | 唯一键，重复跳过 |
| pipelineType | 编号前缀推断 | 同上 |
| pipelineName | `{起点编号}-{终点编号}` | |

## 5. 字典处理

### 5.1 归一映射（数据值 → 系统字典值）

**gis_pipeline_node_type**：
- 直接命中：检查井、雨水井、污水井、雨水篦
- 归一：`雨篦`→RAIN_GRATE、`三通`→THREE_WAY_WELL、`SEWAGE_WELL`→SEWAGE_WELL
- 新增字典（11 项）：窨井=CELLAR_WELL、化粪池=SEPTIC_TANK、预留口=RESERVED_OUTLET、户出=HOUSEHOLD_OUTLET、泵站=PUMP_STATION、出水口=OUTLET、进水口=INLET、暗井=BLIND_WELL、排口=DISCHARGE_OUTLET、检修井=MAINTENANCE_WELL、立管=RISER

**gis_pipeline_material**：
- 直接命中：PVC、HDPE、砼、PE、钢
- 归一：`砖`→砖石、`PE拖拉管`→拖拉管
- 新增字典（6 项，dict_value 用中文，与既有 8 项及枚举 code 口径一致——pipeMaterial 有 @ExcelDictFormat 翻译，入库值是中文枚举 code）：铸铁、铁、拖拉管、方渠、渠、空管（枚举名 CAST_IRON/IRON/TRACTION_PIPE/SQUARE_CHANNEL/CHANNEL/EMPTY_PIPE，仅 code 为中文）
- 脏值置空：`WS`、`YS`、`DN`、`污水`、`雨水`、`PC`

**gis_pipeline_flow_direction**：`顺`→1、`逆`→0、`0` 置空。
**gis_pipeline_construction_method**：`直埋`→OPEN_CUT、`0` 置空。

### 5.2 补字典 SQL

新增 `script/sql/update/2026-08-31-gis-shp-import-dict.sql`：17 条 `sys_dict_data` INSERT（node_type 11 + material 6）。ID 用 1762520000000000251-0267 段（081-087/221-228 之后的顺延段已被 gis_device_type/gis_attachment_type 占用，实施时已核改）。node_type dict_value 用英文枚举；material dict_value 用中文（同既有口径）。dict_type 已存在无需新增 sys_dict_type。

### 5.3 映射执行顺序

归一表 → 字典命中（存 dict_value）→ 未命中且非脏值存原文（不阻塞导入）→ 脏值表命中置空。未命中原文的条目计入返回结果的告警信息（去重列表）。

## 6. 接口设计

### 后端

`POST /gis/layer/importShp`（multipart/form-data），权限 `gis:layer:publish`：

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| file | File | 是 | ZIP（内含 .shp/.shx/.dbf/.prj，可选 .cpg） |
| layerName | String | 是 | 图层名（GeoServer layer 与 gis_layer.layer_name） |
| layerCode | String | 是 | 图层编码 |
| workspace | String | 否 | 默认 nandaGIS |
| regionName | String | 否 | 回填 region_name（如"全椒县"） |

返回 `ShpImportResultVo`：`dataType`(point/pipeline)、`total`、`imported`、`skippedDuplicate`、`skippedNoGeometry`、`skippedNoCode`、`publishUrl`、`warnings`(List<String>，去重后的未映射值等)。

### 新增代码

| 文件 | 职责 |
|---|---|
| `ruoyi-gis/.../util/ShpFileParser.java` | 解 ZIP、GeoTools 读 shp、几何类型识别、坐标重投影、属性读取（含脏值清洗） |
| `ruoyi-gis/.../service/impl/GisLayerServiceImpl.java` | 新增 `importShpAndPublish`：解析→入库→发布→统计；入库复用既有批量插入模式 |
| `ruoyi-gis/.../controller/GisLayerController.java` | 新增 importShp 端点 |
| `ruoyi-gis/.../domain/vo/ShpImportResultVo.java` | 返回统计 |
| `script/sql/update/2026-08-31-gis-shp-import-dict.sql` | 补字典 |

发布直接复用 `GeoServerRestClient.ensureWorkspaceExists` / `createShapefileDataStore` / `buildPreviewUrl` 与 `layerCacheService` 缓存清理。

### 前端（nanda-gis-web）

- `src/views/gisControl/layer/layer-import-modal.vue`：文件格式增加"SHP"选项；选 SHP 时隐藏 dataType/wellType（后端按几何自动识别），新增可选 `regionName` 输入；accept 增加 `.zip`。
- `src/api/gis/layer/index.ts`：新增 `layerImportShp(params, file)`。

### 待实测核对项

前端 `layer.js` `renderSingleLayer` WMS `crs` 写死 EPSG:4548；本批数据为 4326。发布后实测 GeoServer 是否自动重投影，若异常则前端改为按 `gis_layer.srs` 传 crs。

## 7. 测试

1. **ShpFileParser 单测**：别名命中顺序、三套命名风格、脏值清洗（`#N/A`/`0`/`WS`）、字典归一、EPSG:4326 直读、非 4326 重投影、Null 几容错。
2. **Service 单测**：沿用 `@SpringJUnitConfig` + TestConfig mock 模式（mock GeoServerRestClient、mapper），覆盖：管点/管线入库、编码重复跳过、发布失败不回滚入库、统计数正确。
3. **字典 SQL**：以本地库执行验证 17 条插入不与现有冲突。
4. **实测**：用 `shp_zip_utf8` 全量 5 图层走一遍导入，验证库内记录数（13,745+26,511+10,085 管点、17,427+36,107 管线，扣除跳过数）、地图 WMS 渲染与点击详情。

## 8. 风险与对策

| 风险 | 对策 |
|---|---|
| 10 万级同步导入超时 | 批量插入分批 1000；实测计时；超时则前端已提示用户等待 |
| 编码重复（雨水检查井与雨水篦同 `YS` 前缀编号空间） | 以"编码已存在跳过"为准，结果里给出跳过数 |
| 字典缺失值未枚举全 | 未命中存原文 + warnings 返回，人工事后补字典 |
| GeoServer ZIP 含中文字段/文件名 | 发布用原始 ZIP（导出时已 UTF-8）；若非 UTF-8 的 ZIP 由 GeoTools 按 .cpg/.cst 读取，读取失败给出明确错误提示 |
