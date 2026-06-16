# GIS 一期第 1 步基础主数据设计

## 背景

一期需求文档为 `docs/requirements/gis-backend-data-management-phase1.md`。本次只开发一期交付建议第 1 步：企业、河道、管网基础主数据。

当前 `ruoyi-modules/ruoyi-gis` 基本为空模块，`script/sql/gis.sql` 尚未落表。本次需要先建立 GIS 数据管理的最小后端闭环，为后续排口、应急池、水利设施、排水节点、设备绑定、导入导出、日志和权限隔离继续扩展。

## 范围

本次包含以下三个主数据资源：

- 企业：`gis_enterprise`
- 河道：`gis_river`
- 管网：`gis_pipeline`

每个资源支持：

- 分页查询
- 详情查询
- 新增
- 编辑
- 启用
- 禁用
- 逻辑删除
- 基础唯一性校验

本次不完整实现：

- Excel 模板、导入、导出
- 业务变更日志
- 导入导出日志
- 完整数据权限隔离
- 企业关联排口、河道关联排口、管网关联节点等后续资源查询
- 地图图层样式、实时监测、预警、拓扑、移动标注

上述能力保留字段和代码边界，后续按一期第 2 至第 6 步继续实现。

## 数据库设计

新增 SQL 写入 `script/sql/gis.sql`。

### `gis_enterprise`

企业基础信息表。关键字段包括企业编号、企业名称、统一社会信用代码、行业类型、所属区域、地址、联系人、排水许可、边界 GeoJSON、中心点经纬度、经营范围、运维单位、状态和备注。

约束：

- `enterprise_code` 唯一。
- `enterprise_name` 必填。
- `status` 默认启用。
- 经纬度使用 `double`。
- 逻辑删除使用 `del_flag`。

### `gis_river`

河道基础信息表。关键字段包括河道编号、河道名称、所属区域、河道等级、起止位置、长度、中心线 GeoJSON、流域面积、管理单位、联系人、状态和备注。

约束：

- `river_code` 唯一。
- `river_name` 必填。
- `length`、`basin_area` 使用 `double`。
- 逻辑删除使用 `del_flag`。

### `gis_pipeline`

管网基础信息表。关键字段包括管网编号、管网名称、管网类型、所属区域、起点节点、终点节点、总长度、管径、管材、埋设深度、流向、管线 GeoJSON、建设时间、验收时间、运维单位、状态和备注。

约束：

- `pipeline_code` 唯一。
- `pipeline_name` 必填。
- `total_length`、`pipe_diameter`、`buried_depth` 使用 `double`。
- `start_node_id`、`end_node_id` 预留给后续排水节点模块，当前可为空。
- 逻辑删除使用 `del_flag`。

所有表和字段添加中文注释，表名统一使用 `gis_` 前缀。

## 后端结构

新增包路径：`org.dromara.gis`。

每个资源按既有 RuoYi-Plus 风格创建：

- `controller`
- `domain`
- `domain.bo`
- `domain.vo`
- `enums`
- `mapper`
- `service`
- `service.impl`

三个 Controller 路径：

- `/gis/enterprise`
- `/gis/river`
- `/gis/pipeline`

通用接口：

- `GET /list`
- `GET /{id}`
- `POST`
- `PUT`
- `DELETE /{ids}`
- `PUT /status`

权限标识先按资源名预留：

- `gis:enterprise:list/query/add/edit/remove/status`
- `gis:river:list/query/add/edit/remove/status`
- `gis:pipeline:list/query/add/edit/remove/status`

## 枚举

本次至少新增：

- `GisBusinessStatusEnum`：通用业务状态，启用、禁用。
- `GisRiverLevelEnum`：河道等级。
- `GisPipelineTypeEnum`：管网类型，雨水、污水、合流、小区。

枚举字段使用字符串编码，便于前端、字典和导入导出展示扩展。枚举类和字段注释使用中文，并添加 `@author Liu Hao`。

## 校验与业务规则

新增和编辑时执行：

- 编号不能为空且唯一。
- 名称不能为空。
- 状态必须为合法枚举值。
- 经纬度成对出现。
- 经度范围为 -180 到 180。
- 纬度范围为 -90 到 90。
- 河道长度、流域面积、管网长度、管径、埋深不能为负数。

删除规则：

- 本次使用 MyBatis-Plus 逻辑删除。
- 后续依赖表尚未落地，因此企业关联排口、河道关联排口、管网关联节点的强校验暂不实现。
- Service 中保留删除前校验方法，后续第 2 步补入实际关联检查。

状态规则：

- 状态变更只允许启用、禁用。
- 已删除数据不作为默认有效数据展示。

## 测试策略

本次至少补充 Service 单元测试，覆盖：

- 新增时编号重复失败。
- 编辑时编号重复失败。
- 经纬度范围校验。
- 状态变更合法性。
- 删除前校验入口。

如当前测试基础设施不便直接跑数据库测试，则优先覆盖纯业务校验方法，并运行 `ruoyi-gis` 模块编译验证。

## 验收口径

本次完成后应满足：

- `gis_enterprise`、`gis_river`、`gis_pipeline` 三张表 SQL 完整。
- 三个资源后端 CRUD 和状态接口可编译通过。
- 逻辑删除、启用、禁用、唯一性校验和基础字段校验已实现。
- `ruoyi-gis` 模块可通过 Maven 编译。
- 导入导出、日志、权限隔离等后续能力未被错误实现为半成品，但代码结构允许继续扩展。
