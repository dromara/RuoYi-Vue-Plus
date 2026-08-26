# 管网与节点基础信息字段补充设计

## 1. 需求概述

用户要求在系统现有字段基础上补齐两类主数据的基础信息：

**管线节点（`gis_pipeline_node`）新增：**

- 归属信息（市政）；
- 材质；
- 井室类型：三通井；
- 是否满水：满水 / 不满水；
- 探测单位；
- 探测日期。

同时“三通井”需要作为节点类型可选值补充到节点类型枚举与字典。

**管网（`gis_pipeline`）新增：**

- 归属信息（市政）；
- 施工方式：明挖 / 顶管 / 拖拉管。

新增字段同时落在后端实体/BO/VO、数据库全量与增量 SQL、前端表单/详情/地图弹窗展示，保证录入、存储和展示闭环。

## 2. 字段设计

### 2.1 管线节点新增字段

| 字段 | 列名 | 类型 | 字典/枚举 | 说明 |
| --- | --- | --- | --- | --- |
| 归属信息 | `owner_type` | varchar(32) | `gis_pipeline_owner_type` | `MUNICIPAL`=市政 |
| 材质 | `material` | varchar(64) | `gis_pipeline_material` | 与管网管材共用字典（PVC/HDPE/砼/波纹管/钢/PE/砖石/玻璃钢） |
| 井室类型 | `chamber_type` | varchar(32) | `gis_pipeline_chamber_type` | `THREE_WAY_WELL`=三通井 |
| 是否满水 | `full_water` | varchar(32) | `gis_pipeline_full_water` | `FULL`=满水、`NOT_FULL`=不满水 |
| 探测单位 | `survey_unit` | varchar(128) | 自由文本 | 物探/探测单位名称 |
| 探测日期 | `survey_date` | date | - | 使用 `java.time.LocalDate` |

节点类型枚举 `GisPipelineNodeTypeEnum` 与字典 `gis_pipeline_node_type` 同步新增 `THREE_WAY_WELL`=三通井。

### 2.2 管网新增字段

| 字段 | 列名 | 类型 | 字典/枚举 | 说明 |
| --- | --- | --- | --- | --- |
| 归属信息 | `owner_type` | varchar(32) | `gis_pipeline_owner_type` | 与节点共用同一字典 |
| 施工方式 | `construction_method` | varchar(32) | `gis_pipeline_construction_method` | `OPEN_CUT`=明挖、`PIPE_JACKING`=顶管、`DIRECTIONAL_DRILLING`=拖拉管 |

## 3. 枚举与字典

按项目规范，所有枚举性质字段均新建/复用枚举类：

- 新增 `GisPipelineOwnerTypeEnum`：市政 `MUNICIPAL`；
- 新增 `GisPipelineChamberTypeEnum`：三通井 `THREE_WAY_WELL`；
- 新增 `GisPipelineFullWaterEnum`：满水 `FULL`、不满水 `NOT_FULL`；
- 新增 `GisPipelineConstructionMethodEnum`：明挖 `OPEN_CUT`、顶管 `PIPE_JACKING`、拖拉管 `DIRECTIONAL_DRILLING`；
- 修改 `GisPipelineNodeTypeEnum`：新增三通井 `THREE_WAY_WELL`；
- 节点材质复用 `GisPipelineMaterialEnum`。

字典统一维护在 `script/sql/gis.sql` 全量脚本与增量脚本 `script/sql/update/2026-08-26-gis-pipeline-basic-fields.sql`：

| 字典类型 | 说明 |
| --- | --- |
| `gis_pipeline_owner_type` | 归属信息（市政） |
| `gis_pipeline_chamber_type` | 井室类型（三通井） |
| `gis_pipeline_full_water` | 是否满水（满水/不满水） |
| `gis_pipeline_construction_method` | 施工方式（明挖/顶管/拖拉管） |

## 4. 前后端改动范围

### 4.1 后端

- `GisPipelineNode`/`GisPipelineNodeBo`/`GisPipelineNodeVo`：新增 6 个字段，枚举字段接入 `ExcelDictConvert` + `@ExcelDictFormat`；
- `GisPipeline`/`GisPipelineBo`/`GisPipelineVo`：新增 2 个字段，接入字典转换；
- 新增 4 个枚举类，调整 `GisPipelineNodeTypeEnum`；
- 全量 `script/sql/gis.sql` 与增量 `script/sql/update/2026-08-26-gis-pipeline-basic-fields.sql` 同步加列和字典；
- 新增 `GisPipelineBasicFieldsPolicyTest` 策略测试，防止字段、枚举和 SQL 契约回退。

### 4.2 前端

- `src/constants/dict-enum.ts`：新增 4 个字典常量；
- `src/views/gisControl/_shared/options.ts`：新增对应 options；
- `src/api/gis/pipeline-node/model.d.ts`、`src/api/gis/pipeline/model.d.ts`：新增字段类型；
- 节点 `data.tsx`、`pipeline-node-detail-modal.vue`：新增/编辑表单与详情展示补充字段；
- 管网 `data.tsx`、`pipeline-detail-modal.vue`：新增/编辑表单与详情展示补充字段；
- 地图弹窗 `pipepoint.tsx`、`pipeline.tsx`：补齐原先 `field: ''` 的展示项并接入字典渲染；
- 补充前端 schema 契约测试。

## 5. 兼容性与边界

- 新增字段全部可空，存量数据不受影响，不做数据迁移；
- 节点为 `PIPELINE_ENDPOINT`（纯管网端点）时不展示井类业务字段，维持现有 `nonEndpointNodeFieldDependencies` 联动；
- 归属信息、材质、井室类型、是否满水、施工方式为枚举下拉；探测单位/探测日期为文本与日期输入；
- 增量 SQL 按 `information_schema.columns` 判重、字典按 `dict_type + dict_value` 幂等插入，可重复执行。

## 6. 验收口径

- 后端实体/BO/VO 字段与数据库列、字典一一对应，JDK 25 聚焦测试通过；
- 前端节点、管网新增/编辑表单、详情弹窗和地图弹窗可正确录入与展示新字段；
- 前端聚焦测试与修改路径 typecheck 无新增诊断。
