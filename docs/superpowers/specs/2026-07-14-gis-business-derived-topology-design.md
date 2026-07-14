# GIS 业务表实时推导上下游拓扑设计

## 背景

GIS 二期第 16 步曾新增 `gis_topology_edge` 轻量拓扑边，用于人工维护排口、管网节点和管网之间的上下游、接入、排向和关联关系。该方案可以表达人工拓扑，但会带来一份独立拓扑事实表：当管网起终点、节点、排口、河道等业务数据变化时，还需要同步维护拓扑边，否则展示结果会和真实业务数据不一致。

本次需求明确：管网节点和排口的上下游拓扑展示不应依赖拓扑表，后续 `gis_topology_edge` 可能删除。拓扑展示应直接从原始业务表实时查询和推导，避免业务保存链路增加双写维护成本。

## 目标

- 保留现有只读拓扑查询入口语义，改为从原始业务表实时推导拓扑结果。
- 管网和节点拓扑以 `gis_pipeline.start_node_id/end_node_id` 与 `gis_pipeline_node.node_code` 为事实来源。
- 节点展示上游接入、下游接出管网；管网展示起点上游链路、终点下游链路和端点节点。
- 排口展示可由原始字段确认的关联企业、关联河道、同河道排口等信息。
- 河道展示接入排口，支持从排口详情反向查看关联河道。
- 前端详情页和后台地图弹窗模拟页展示真实推导结果，不再显示拓扑占位提示。
- 明确排口与管网/节点之间没有原始关联字段时，不做虚假连通推断。

## 非目标

- 不再将 `gis_topology_edge` 作为上下游展示的数据来源。
- 不要求本次删除 `gis_topology_edge` 表、维护页、菜单或历史接口；下线可以后续单独处理。
- 不从坐标贴近、名称相似、排放去向文本或 GeoJSON 空间相交推断排口接入哪个节点或管网。
- 不引入 PostGIS、空间索引或复杂水力模型。
- 不修改真实 GIS 一张图主页面、Mars3D/Cesium 代码或 `views/gisControl/home`。
- 不新增排口到管网节点的关系字段；如后续业务需要精确连通，需要单独设计字段或关系表。

## 方案比较

### 方案 A：继续使用拓扑表

优点：关系表达灵活，可以人工维护任何排口、节点、管网之间的有向边。

缺点：业务数据变化后需要额外维护拓扑表，容易产生双写不一致；如果拓扑表后续删除，展示能力会失效。

### 方案 B：从业务表实时推导

优点：数据来源单一，管网起终点、节点编号、排口河道关系变化后查询结果自然更新；不需要维护冗余拓扑边。

缺点：只能展示业务表明确表达的关系；当前表结构无法精确推导排口接入的节点或管网。

### 方案 C：业务表推导加空间近邻推断

优点：在无字段关系时也可能猜出排口附近管网或节点。

缺点：坐标质量、缓冲半径、管线几何精度都会影响结果，错误推断风险高；当前需求要求“合适算法查询关联信息”，不是空间猜测。

本次采用方案 B。

## 原始业务关系来源

| 关系 | 来源表字段 | 推导语义 |
| --- | --- | --- |
| 管网起点节点 | `gis_pipeline.start_node_id = gis_pipeline_node.node_code` | 管网从起点节点流出 |
| 管网终点节点 | `gis_pipeline.end_node_id = gis_pipeline_node.node_code` | 管网流入终点节点 |
| 节点上游接入管网 | `gis_pipeline.end_node_id = 当前节点 node_code` | 该管网接入当前节点 |
| 节点下游接出管网 | `gis_pipeline.start_node_id = 当前节点 node_code` | 当前节点接出该管网 |
| 排口所属企业 | `gis_outfall.enterprise_id = gis_enterprise.enterprise_id` | 排口关联排水户/企业 |
| 排口接入河道 | `gis_outfall.river_id = gis_river.river_id` | 排口排向或接入河道 |
| 河道关联排口 | `gis_outfall.river_id = 当前河道 river_id` | 排入该河道的排口集合 |
| 同河道排口 | 同一 `river_id` 的其他排口 | 与当前排口共享接入河道 |

当前没有可靠原始字段表达：

- `gis_outfall` 到 `gis_pipeline_node` 的精确关系。
- `gis_outfall` 到 `gis_pipeline` 的精确关系。
- `gis_river` 与 `gis_pipeline` 的直接上下游关系。

因此这些关系不在本次算法中推断。

## 后端接口设计

### 路径

优先复用现有只读入口：

```http
GET /gis/topology/{bizType}/{bizId}
```

权限码保持：

```text
gis:topology:query
```

`bizType` 支持：

| 编码 | 支持内容 |
| --- | --- |
| `PIPELINE_NODE` | 上游接入管网、下游接出管网、多级上游/下游链路 |
| `PIPELINE` | 起终点节点、起点上游链路、终点下游链路 |
| `OUTFALL` | 所属企业、关联河道、同河道排口 |
| `RIVER` | 接入排口 |

保留 `OUTFALL`、`PIPELINE_NODE`、`PIPELINE` 兼容现有拓扑查询；新增 `RIVER` 是为了支持“关联河道”反向展示。

### 响应结构

保留 `GisTopologyResultVo` 基本结构：

- `source`：当前对象摘要。
- `groups`：拓扑分组。
- `total`：分组项总数。

扩展分组语义：

| group 字段 | 说明 |
| --- | --- |
| `direction` | 当前对象视角方向，例如 `UPSTREAM`、`DOWNSTREAM`、`RELATED` |
| `directionName` | 中文方向名，例如“上游接入”“下游接出”“关联信息” |
| `edgeType` | 业务关系类型，例如 `PIPELINE_INLET`、`PIPELINE_OUTLET`、`OUTFALL_RIVER` |
| `edgeTypeName` | 中文关系名 |
| `items` | 关系项列表，继续复用现有拓扑边 VO 兼容前端，也可后续演进为专用项 VO |

为控制改造面，第一步可以继续使用 `GisTopologyEdgeVo` 承载结果项，但这些项是运行时构造的虚拟关系，不对应 `gis_topology_edge.edge_id`。虚拟项需要具备：

- `sourceType/sourceId/sourceName/sourceCode/sourceLocated`
- `targetType/targetId/targetName/targetCode/targetLocated`
- `edgeType`
- `flowDirection`
- `status`
- 可选 `depth`、`path` 字段如需展示层级时再补专用 VO。

## 推导算法

### 节点拓扑

输入：`PIPELINE_NODE + nodeId`。

1. 查询当前节点，取得 `nodeCode`。
2. 查询 `end_node_id = nodeCode` 的管网作为“上游接入”。
3. 查询 `start_node_id = nodeCode` 的管网作为“下游接出”。
4. 如需要多级链路，对上游管网的 `startNodeId` 继续查上游接入管网；对下游管网的 `endNodeId` 继续查下游接出管网。
5. 使用 visited 集合防止环路重复。

### 管网拓扑

输入：`PIPELINE + pipelineId`。

1. 查询当前管网，取得 `startNodeId` 和 `endNodeId`。
2. 通过节点编号查询起点节点和终点节点，作为端点信息。
3. 从起点节点向上递归查 `end_node_id = startNodeId` 的其他管网。
4. 从终点节点向下递归查 `start_node_id = endNodeId` 的其他管网。
5. 排除当前管网自身，使用管网 ID 或管网编号防环去重。

### 排口拓扑

输入：`OUTFALL + outfallId`。

1. 查询当前排口。
2. 若存在 `enterpriseId`，查询所属企业，归入“上游接入/排水户”或“关联企业”。
3. 若存在 `riverId`，查询接入河道，归入“下游排向/关联河道”。
4. 查询同一 `riverId` 下其他排口，归入“同河道排口”。
5. 不查管网和节点，因为当前业务表缺少排口与管网/节点的确定关系。

### 河道拓扑

输入：`RIVER + riverId`。

1. 查询当前河道。
2. 查询 `gis_outfall.river_id = riverId` 的排口集合，归入“上游接入排口”。
3. 不查管网和节点，因为当前业务表缺少河道与管网/节点的确定关系。

## 防环、深度和排序

- 默认最大递归深度建议为 5。
- 每类对象使用稳定 key 去重：
  - 管网：`PIPELINE:bizId`，bizId 缺失时用 `PIPELINE_CODE:pipelineCode`。
  - 节点：`PIPELINE_NODE:nodeCode`。
  - 排口和河道：`bizType:bizId`。
- 遇到已访问对象停止继续展开。
- 查询结果按递归深度、管网编号、节点编号稳定排序。
- 当前链路结果只返回启用和未删除业务数据；如后台管理需要查看禁用对象，可后续加 `includeDisabled` 参数。

## 后端实现边界

- `GisTopologyServiceImpl` 不再调用 `GisTopologyEdgeMapper` 构造展示结果。
- 新增或复用 Mapper 默认方法：
  - `GisPipelineMapper.selectByStartNodeCode(String nodeCode)`
  - `GisPipelineMapper.selectByEndNodeCode(String nodeCode)`
  - `GisPipelineMapper.selectByEndpointNodeCode(String nodeCode)` 可继续服务关联设施。
  - `GisOutfallMapper.selectByRiverId(Long riverId)` 已存在。
  - `GisOutfallMapper.selectByEnterpriseId(Long enterpriseId)` 已存在。
- 源对象和关系对象摘要建议复用地图摘要构造口径，确保名称、编码、坐标、geometry、located 语义一致。
- 数据权限继续依赖各业务 Mapper 现有 `GisDeptDataPermissionMapper` 能力，不绕过权限查询。
- `GisTopologyEdgeController` 和拓扑边维护页可以暂时保留，但新展示组件不再依赖它们。

## 前端设计

### 共享拓扑面板

新增共享只读面板：

```text
src/views/gisControl/_shared/topology-panel.vue
```

输入：

- `bizType`
- `bizId`

行为：

- 调用 `topologyQuery(bizType, bizId)`。
- 展示源要素摘要。
- 按分组展示上游接入、下游接出、关联企业、关联河道、同河道排口等结果。
- 空结果显示“暂无拓扑关系”。
- 加载失败显示错误和重试按钮。

### 详情页接入

管网节点详情：

- 在“基础信息”后增加“上下游拓扑”页签。
- 继续保留“关联设施”和“周边设施”页签。

排口详情：

- 在“基础信息”后增加“上下游拓扑”页签。
- 展示企业、河道、同河道排口等业务表推导关系。

管网详情：

- 增加“管网拓扑”页签。
- 展示起点/终点节点和上下游管网链路。

河道详情：

- 可增加“关联排口”或“上下游拓扑”页签，展示接入排口。

### 后台地图弹窗模拟页

当前 `topology` 标签仍是占位提示。本次应：

- `OUTFALL` 的“上下游拓扑”调用共享拓扑面板。
- `PIPELINE` 的“管网拓扑”调用共享拓扑面板。
- `PIPELINE_NODE` 的“上下游拓扑”调用共享拓扑面板。
- 不改真实地图页。

## 错误与降级

- 业务对象不存在或无权限：返回业务异常，前端显示加载失败。
- 管网端点节点编号为空：该方向端点分组为空，不报错。
- 管网端点节点编号找不到节点：可返回管网链路，但端点节点标记为不可定位或缺失。
- 递归遇到环：停止继续展开，已访问对象不重复返回。
- 排口缺 `riverId`：不展示关联河道和同河道排口。
- 排口缺 `enterpriseId`：不展示关联企业。

## 测试与验证

### 后端

- 服务测试覆盖节点上游接入和下游接出。
- 服务测试覆盖管网从起点向上、从终点向下递归。
- 服务测试覆盖环路防护和最大深度限制。
- 服务测试覆盖排口关联企业、河道和同河道排口。
- 服务测试覆盖河道接入排口。
- 策略测试确认 `GisTopologyServiceImpl` 不依赖 `GisTopologyEdgeMapper` 查询结果作为展示来源。
- 回归地图关联、管网节点和排口既有服务测试。

### 前端

- API 测试确认拓扑查询路径不变。
- 共享面板测试覆盖加载、空状态、错误重试和分组展示。
- 管网节点、排口、管网详情源码测试确认接入共享拓扑面板。
- 地图弹窗模拟页测试确认 `topology` 标签不再显示占位提示。
- 运行 GIS 聚焦 Vitest、相关路径类型过滤、聚焦 ESLint 和前后端 `git diff --check`。

## 验收标准

- 管网节点详情能展示上游接入管网和下游接出管网。
- 管网详情能展示起终点节点，以及由起终点推导出的上下游管网。
- 排口详情能展示所属企业、关联河道和同河道排口。
- 河道详情能展示接入排口。
- 拓扑展示结果不读取 `gis_topology_edge`。
- 修改管网起终点、节点编号、排口河道或企业关系后，拓扑查询无需维护额外表即可反映最新业务数据。
- 排口到管网/节点没有字段关系时，不展示臆测连接。
- 真实 GIS 地图展示目录不被修改。
