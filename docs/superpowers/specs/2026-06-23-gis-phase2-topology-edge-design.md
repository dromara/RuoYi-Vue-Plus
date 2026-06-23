# GIS 二期第 16 步轻量拓扑关系设计

## 背景

GIS 二期已经完成地图底座、检索定位、统一要素详情、收藏、关联设施、周边设施、移动标注后端能力、标注后台页面和核心业务详情地图辅助面板。当前仍未落地的二期能力是“轻量拓扑关系查看入口”。

需求明确二期只实现轻量拓扑查看，不实现复杂拓扑图编辑器；支持对象先聚焦排口、排水节点和管网。现有 `/gis/map/relations` 只能基于一期业务表查询固定直接关联，不能表达人工维护的上下游、接入、排向等有向关系。因此第 16 步新增 `gis_topology_edge` 拓扑边模型，提供后台维护入口和只读查询接口，为后续地图高亮或业务详情页签提供稳定数据来源。

## 目标

- 新增轻量拓扑边数据模型，支持排口、排水节点和管网之间的有向关系维护。
- 新增拓扑边后台 CRUD、状态修改和列表查询能力。
- 新增 `GET /gis/topology/{bizType}/{bizId}` 只读查询接口，按指定对象返回上游、下游、接入、排向和关联关系。
- 新增后台拓扑关系维护页面，采用表格、查询表单、新增/编辑表单和详情弹窗，不做图形化编辑器。
- 保持与 GIS 二期既有地图接口分层清晰，不修改前端地图展示目录。

## 范围

### 包含

- 后端新增 `gis_topology_edge` 表、实体、BO、VO、Mapper、Service 和 Controller。
- 后端新增拓扑关系查询接口：`GET /gis/topology/{bizType}/{bizId}`。
- 后端新增拓扑边维护接口：分页、详情、新增、修改、删除、状态修改和导出。
- 前端新增 `api/gis/topology-edge` 与 `views/gisControl/topology-edge` 后台页面。
- `script/sql/gis.sql` 新增表结构、菜单、按钮权限和拓扑关系类型字典。
- 目标测试覆盖接口策略、服务行为、前端 API 和页面源码约束。
- 同步维护全局设计变更、二期台账、实施计划和 GIS 复盘文档。

### 不包含

- 不实现复杂拓扑图编辑器。
- 不实现自动拓扑推断，不从坐标、管线几何或命名规则推导上下游。
- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home`。
- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不实现地图高亮、地图跳转、地图弹窗、测距、测面积或移动端页面。
- 不在本步强制改造 8 类核心业务详情弹窗增加“拓扑关系”页签；该只读页签可在拓扑接口验收后单独接入。
- 不新增企业授权模型，查询和维护权限先沿用后台菜单权限与既有部门数据权限边界。

## 业务对象与关系类型

### 拓扑对象类型

第 16 步只允许以下对象类型进入拓扑边：

| 编码 | 名称 | 对应业务 |
| --- | --- | --- |
| `OUTFALL` | 排口 | `gis_outfall.outfall_id` |
| `PIPELINE_NODE` | 排水节点 | `gis_pipeline_node.node_id` |
| `PIPELINE` | 管网 | `gis_pipeline.pipeline_id` |

如果前端或接口提交其他对象类型，后端返回业务异常，不写入拓扑边。

### 拓扑关系类型

| 编码 | 名称 | 语义 |
| --- | --- | --- |
| `UPSTREAM` | 上游 | `source` 是 `target` 的上游对象 |
| `DOWNSTREAM` | 下游 | `source` 是 `target` 的下游对象 |
| `CONNECT_TO` | 接入 | `source` 接入 `target` |
| `DRAIN_TO` | 排向 | `source` 排向 `target` |
| `RELATED` | 关联 | 无明确流向的人工关联 |

`edgeType` 是业务关系分类，`flowDirection` 是可选展示字段，用于记录人工说明，例如“由北向南”“A 井至 B 井”。服务层不基于 `flowDirection` 做推断。

## 数据模型

新增表 `gis_topology_edge`。

核心字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `edge_id` | bigint | 主键 |
| `source_type` | varchar(32) | 起点对象类型 |
| `source_id` | bigint | 起点对象 ID |
| `target_type` | varchar(32) | 终点对象类型 |
| `target_id` | bigint | 终点对象 ID |
| `edge_type` | varchar(32) | 关系类型 |
| `flow_direction` | varchar(100) | 流向描述 |
| `status` | char(1) | 通用状态，`0` 启用、`1` 禁用 |
| `remark` | varchar(500) | 备注 |
| `dept_id` | bigint | 部门归属，用于后台数据权限 |
| `create_dept` | bigint | 创建部门 |
| `create_by` | bigint | 创建人 |
| `create_time` | datetime | 创建时间 |
| `update_by` | bigint | 更新人 |
| `update_time` | datetime | 更新时间 |
| `del_flag` | char(1) | 删除标志 |

索引：

- `idx_gis_topology_edge_source(source_type, source_id, status, del_flag)`
- `idx_gis_topology_edge_target(target_type, target_id, status, del_flag)`
- `idx_gis_topology_edge_type(edge_type, status, del_flag)`

唯一性：

- 同一条未删除拓扑边按 `source_type + source_id + target_type + target_id + edge_type` 保持唯一。
- 允许同一组对象存在不同 `edgeType`，例如同时记录 `CONNECT_TO` 和 `RELATED`。
- 禁止 `sourceType/sourceId` 与 `targetType/targetId` 完全相同的自环边。

## 后端接口设计

### 拓扑边维护接口

Controller：`GisTopologyEdgeController`

路径：`/gis/topology-edge`

权限码：

- `gis:topology-edge:list`
- `gis:topology-edge:query`
- `gis:topology-edge:add`
- `gis:topology-edge:edit`
- `gis:topology-edge:status`
- `gis:topology-edge:remove`
- `gis:topology-edge:export`

接口：

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/list` | 分页查询拓扑边 |
| `GET` | `/{edgeId}` | 查询拓扑边详情 |
| `POST` | `/export` | 导出拓扑边 |
| `POST` | 空路径 | 新增拓扑边 |
| `PUT` | 空路径 | 修改拓扑边 |
| `PUT` | `/status` | 修改拓扑边启停状态 |
| `DELETE` | `/{edgeIds}` | 删除拓扑边 |

查询条件：

- 起点对象类型 `sourceType`
- 起点对象 ID `sourceId`
- 终点对象类型 `targetType`
- 终点对象 ID `targetId`
- 关系类型 `edgeType`
- 通用状态 `status`
- 关键词 `keyword`：匹配起点或终点对象名称、编号。

列表和详情 VO 除 ID 字段外，返回展示字段：

- `sourceName`
- `sourceCode`
- `targetName`
- `targetCode`
- `sourceLocated`
- `targetLocated`

这些字段由服务层按 `sourceType/targetType` 查询真实业务对象补全；缺对象时保留 ID 回退，不递归展开业务 VO。

### 拓扑查询接口

Controller：`GisTopologyController`

路径：`/gis/topology`

接口：

```http
GET /gis/topology/{bizType}/{bizId}
```

权限码：`gis:topology:query`

返回结构：

- `source`：当前对象地图摘要，复用地图要素摘要语义。
- `groups`：按拓扑关系分组。
- `direction`：当前对象视角下的关系方向，取值 `OUTGOING`、`INCOMING`。
- `total`：拓扑边数量。

分组规则：

- 当前对象作为 `source` 的启用边归为 `OUTGOING`。
- 当前对象作为 `target` 的启用边归为 `INCOMING`。
- 禁用边默认不返回。
- 已删除边不返回。
- 缺失业务对象的边仍返回拓扑边基础信息，但目标摘要 `located=false`，名称使用 ID 回退。

该接口只读取 `gis_topology_edge`，不混入 `/gis/map/relations` 的固定直接关联结果，避免用户无法区分“业务表自然关联”和“人工维护拓扑边”。

## 服务校验

新增和修改拓扑边时执行：

- `sourceType`、`targetType` 必须属于 `OUTFALL`、`PIPELINE_NODE`、`PIPELINE`。
- `edgeType` 必须属于拓扑关系类型字典。
- `sourceId` 和 `targetId` 必填。
- 起点对象和终点对象必须存在。
- 禁止自环边。
- 禁止重复未删除边。
- 默认状态为启用。
- `deptId` 默认取起点对象部门；如果起点对象无部门，则取当前登录用户部门。

删除前不做业务引用阻断；拓扑边属于辅助关系，允许后台按权限删除。

## 前端后台页面设计

新增菜单组件路径：

```text
gisControl/topology-edge/index
```

前端文件：

- `apps/web-antd/src/api/gis/topology-edge/index.ts`
- `apps/web-antd/src/api/gis/topology-edge/model.d.ts`
- `apps/web-antd/src/views/gisControl/topology-edge/index.vue`
- `apps/web-antd/src/views/gisControl/topology-edge/data.tsx`
- `apps/web-antd/src/views/gisControl/topology-edge/topology-edge-modal.vue`
- `apps/web-antd/src/views/gisControl/topology-edge/topology-edge-detail-modal.vue`
- `apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-api.test.ts`
- `apps/web-antd/src/views/gisControl/topology-edge/__tests__/topology-edge-schema.test.ts`

查询区：

- 起点类型
- 起点对象
- 终点类型
- 终点对象
- 关系类型
- 状态
- 关键词

起点对象和终点对象选择复用 `GisRelationSelector`，根据所选对象类型动态切换资源，不允许手输 ID。

列表列：

- 起点类型
- 起点对象
- 关系类型
- 终点类型
- 终点对象
- 流向描述
- 状态
- 更新时间
- 操作

操作列保持和 GIS 后台页面一致：详情、编辑、删除。状态修改通过状态列 `ApiSwitch` 调用 `/gis/topology-edge/status`。

详情弹窗只读展示拓扑边基本信息、起点对象、终点对象、关系类型、流向描述、状态、创建信息和备注。

## 字典和菜单

新增系统字典：

- `gis_topology_object_type`
- `gis_topology_edge_type`

`gis_topology_object_type` 包含 `OUTFALL`、`PIPELINE_NODE`、`PIPELINE`。

`gis_topology_edge_type` 包含 `UPSTREAM`、`DOWNSTREAM`、`CONNECT_TO`、`DRAIN_TO`、`RELATED`。

`gis_common_status` 继续复用，不新增状态字典。

新增菜单：

- 菜单名称：拓扑关系维护
- 组件路径：`gisControl/topology-edge/index`
- 权限前缀：`gis:topology-edge`
- `gis:topology:query` 可作为按钮权限或接口权限挂在拓扑关系维护菜单下。

## 测试与验证

后端目标测试：

- `GisTopologyEdgePolicyTest`：约束 Controller 路径、权限码、BO/VO 字段、字典枚举和 SQL 菜单。
- `GisTopologyEdgeServiceImplTest`：覆盖新增、修改、重复边、自环边、不支持对象类型、对象不存在、状态修改和删除。
- `GisTopologyServiceImplTest`：覆盖指定对象的 `OUTGOING`、`INCOMING` 分组、禁用边过滤、缺对象降级和不混入固定直接关联。

前端目标测试：

- `topology-edge-api.test.ts`：约束 API 路径、函数名、类型字段和禁止导入地图展示目录。
- `topology-edge-schema.test.ts`：约束查询项、列表列、表单字段、详情弹窗、权限码、动态对象选择和状态列。

验证命令：

- 后端目标测试使用 JDK25 运行 `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisTopologyEdgePolicyTest,GisTopologyEdgeServiceImplTest,GisTopologyServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`。
- 前端目标测试在 `nanda-gis-web` 运行拓扑页面测试和必要的 GIS 共享测试。
- 前后端分别运行 `git diff --check`。

## 验收口径

- 后端存在 `gis_topology_edge` 表、字典和菜单初始化 SQL。
- 拓扑边支持分页、详情、新增、修改、删除、状态修改和导出。
- 拓扑边保存时校验对象类型、对象存在性、自环和重复边。
- `GET /gis/topology/{bizType}/{bizId}` 能返回当前对象作为起点和终点的启用拓扑边，并按关系类型与方向分组。
- 后台“拓扑关系维护”页面可通过表格和表单维护拓扑边。
- 起点对象和终点对象通过关联选择器选择，不手输 ID。
- 不修改 GIS 地图页和地图 API 前端目录。
- 设计变更、二期台账、实施计划和复盘文档同步更新。
