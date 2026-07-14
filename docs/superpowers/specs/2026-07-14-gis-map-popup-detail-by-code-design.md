# GIS 地图弹窗详情按业务编码查询设计

## 背景

后台“地图弹窗模拟”当前通过 `GET /gis/map/feature-detail` 加载统一地图要素详情，接口入参为 `bizType + bizId`。模拟页的检索结果、收藏和关联设施摘要都包含主键，因此现阶段可以正常打开弹窗。

真实地图图层点击场景不同：图层要素能够提供 `bizType` 和业务编码，但不提供数据库主键。继续强制使用 `bizId` 会导致真实地图无法直接复用模拟弹窗详情能力，需要先额外查询主键，增加耦合和请求次数。

GIS 九类业务表均已有独立业务编码字段和唯一索引，具备按 `bizType + bizCode` 精确查询详情的基础条件。

## 目标

- 扩展现有 `/gis/map/feature-detail`，支持通过 `bizType + bizCode` 查询地图要素详情。
- 保留 `bizType + bizId` 兼容能力，避免破坏收藏、关联、周边和其他既有内部调用。
- 后台地图弹窗模拟页统一使用业务编码执行首次详情加载，提前验证真实地图接入协议。
- 详情响应继续返回 `bizId`，详情加载后的收藏、关联、编辑、删除和导出等内部操作保持现有主键协议。
- 保持现有数据权限、标注可见范围和详情响应结构不变。

## 非目标

- 不新增 `/feature-detail-by-code` 等重复接口。
- 不修改数据库表结构、业务编码规则或唯一索引。
- 不把收藏、关联设施、周边设施、拓扑、业务 CRUD 等接口全部改成业务编码入参。
- 不修改真实地图渲染、图层点击或 Mars3D/Cesium 代码。
- 不改变企业、排口、管网等后台管理详情弹窗继续使用主键的现状。

## 方案比较

### 方案 A：扩展现有统一详情接口

在 `GisMapFeatureDetailBo` 增加 `bizCode`，同一个 `/gis/map/feature-detail` 同时兼容编码和主键查询。

优点：

- 真实地图和后台模拟页复用同一个详情协议。
- 现有调用保持兼容，不需要一次性重构关联和收藏接口。
- 详情组装、权限和异常语义仍集中在 `GisMapServiceImpl`。

缺点：

- 查询对象同时存在 `bizCode` 和 `bizId`，需要明确优先级。

### 方案 B：新增按编码详情接口

新增 `/gis/map/feature-detail-by-code`，只接收 `bizType + bizCode`。

优点：接口职责单一。

缺点：产生两套详情入口和重复测试，调用方需要选择接口，后续维护成本更高。

### 方案 C：前端先搜索编码再按主键查详情

真实地图先调用地图搜索或业务列表接口，通过编码换取主键，再调用现有详情接口。

优点：后端详情接口无需修改。

缺点：增加一次请求，搜索接口可能受分页、模糊匹配和筛选条件影响，不能保证编码精确命中。

本次采用方案 A。

## 接口契约

接口路径保持不变：

```text
GET /gis/map/feature-detail
```

支持两种调用方式：

```text
bizType=PIPELINE&bizCode=PIPE-001
bizType=PIPELINE&bizId=1001
```

参数规则：

1. `bizType` 必填，继续使用 `GisMapBizTypeEnum` 的编码。
2. `bizCode` 和 `bizId` 至少提供一个。
3. `bizCode` 非空时优先按业务编码查询；即使同时传入 `bizId`，也以 `bizCode` 对应对象为准。
4. `bizCode` 统一去除首尾空白后再查询，空字符串按未提供处理。
5. 编码或主键查不到、超出数据权限、标注点不可见时，统一返回现有“地图要素不存在或无权访问”业务异常。
6. 响应结构不变，仍返回统一详情壳、原始业务 VO、业务编码和数据库主键。

## 业务类型与编码字段映射

| `bizType` | 业务对象 | 编码字段 | 唯一索引 |
| --- | --- | --- | --- |
| `ENTERPRISE` | 企业/排水户 | `enterpriseCode` | `uk_gis_enterprise_code` |
| `OUTFALL` | 排口 | `outfallCode` | `uk_gis_outfall_code` |
| `EMERGENCY_POOL` | 应急池 | `poolCode` | `uk_gis_emergency_pool_code` |
| `RIVER` | 河道 | `riverCode` | `uk_gis_river_code` |
| `HYDRAULIC_FACILITY` | 水利设施 | `facilityCode` | `uk_gis_hydraulic_facility_code` |
| `PIPELINE` | 管网 | `pipelineCode` | `uk_gis_pipeline_code` |
| `PIPELINE_NODE` | 排水节点 | `nodeCode` | `uk_gis_pipeline_node_code` |
| `MONITOR_DEVICE` | 监测设备/实测点 | `deviceCode` | `uk_gis_monitor_device_code` |
| `MARKER` | 用户标注点 | `markerCode` | `uk_gis_marker_code` |

## 后端设计

### 查询对象

`GisMapFeatureDetailBo` 增加 `String bizCode`，保留 `Long bizId`。字段 JavaDoc 明确编码优先级和兼容用途。

### 服务分派

`GisMapServiceImpl.queryFeatureDetail` 的流程调整为：

1. 校验并解析 `bizType`。
2. 若 `bizCode` 非空，根据业务类型使用对应唯一编码字段精确查询当前用户可见对象。
3. 从编码查询结果取得真实业务主键，并复用现有按主键详情组装逻辑。
4. 若 `bizCode` 为空，则继续使用现有 `bizId` 分派逻辑。

编码解析必须通过带 GIS 部门数据权限的查询入口执行，不能使用绕过 `GisDeptDataPermissionMapper` 的无权限查询。标注点除部门数据权限外，仍继续执行现有 `ensureMarkerVisible` 可见范围校验。

复用现有按主键详情组装，可保持排口关联对象补齐、管网起终点补齐、标注企业补齐、地图几何、摘要和 `located` 计算逻辑不分叉。

### 内部调用兼容

`queryRelations`、`queryNearby`、收藏解析和其他服务内部构造的 `GisMapFeatureDetailBo` 可继续只传 `bizId`。本次不强制把后端内部链路全部改为编码，避免扩大回归范围。

## 前端设计

### API 参数

`mapPopupFeatureDetail` 调整为接收 `bizType + bizCode`，请求参数使用：

```ts
params: { bizCode, bizType }
```

`GisMapPopupDrawerContext` 将 `bizCode` 作为打开地图弹窗详情的必需字段；`bizId` 不再作为首次详情请求的必要条件。

### 模拟页入口

以下入口统一从摘要对象的 `code` 字段传入 `bizCode`：

- 检索结果打开弹窗。
- 我的收藏打开弹窗。
- 最近打开再次打开弹窗。
- 管网节点列表打开嵌套节点弹窗。
- 节点详情为了计算进出管网而加载关联管网详情。

摘要缺少 `code` 时不回退猜测数据库主键，直接提示“当前要素缺少业务编码，无法打开详情”。这样模拟页能够真实暴露未来图层接入时的数据质量问题。

### 详情加载后的操作

详情响应仍包含 `bizId`。下列操作继续使用响应中的主键：

- 收藏和取消收藏。
- 关联设施和周边设施查询。
- 打开后台业务详情弹窗。
- 管网编辑、删除和导出。
- 标注处理记录等主键型子资源。

附件面板继续使用业务编码，与当前通用附件协议一致。

## 数据流

```text
真实图层或模拟摘要
  -> bizType + bizCode
  -> GET /gis/map/feature-detail
  -> 按业务类型和唯一编码解析可见对象
  -> 复用现有详情组装
  -> 返回 bizId + code + detail
  -> 后续收藏/关联/编辑等内部操作继续使用 bizId
```

## 错误与降级处理

- `bizType` 不支持：返回“不支持的地图业务类型”。
- `bizCode` 和 `bizId` 均未提供：返回“业务对象编码或ID不能为空”。
- `bizCode` 为空白且未提供 `bizId`：按缺少标识处理。
- 编码不存在或无权限：返回“地图要素不存在或无权访问”。
- 前端摘要缺少编码：不发送详情请求，展示 warning。
- 编码查询成功但后续对象已被并发删除：沿用“地图要素不存在或无权访问”。

## 测试与验证

### 后端

- 策略测试确认 `GisMapFeatureDetailBo` 包含 `bizCode`。
- 服务测试覆盖至少企业、管网、节点和标注点按编码查询。
- 覆盖九类业务编码字段分派，防止类型和字段映射错位。
- 覆盖仅传 `bizId` 的兼容查询。
- 覆盖同时传 `bizCode + bizId` 时编码优先。
- 覆盖两个标识均为空、编码不存在、不支持业务类型和标注不可见。
- 使用 JDK 25 运行地图详情及相关地图接口回归测试。

### 前端

- API 测试确认详情请求提交 `bizCode`，不再以 `bizId` 作为首次详情参数。
- 模拟页源码测试确认检索、收藏、最近打开和嵌套节点弹窗传递业务编码。
- 抽屉测试确认关联管网详情使用关系摘要中的 `code`。
- 缺少业务编码时显示提示且不打开弹窗。
- 运行地图弹窗模拟页聚焦 Vitest、聚焦 ESLint、相关路径类型检查和前后端 `git diff --check`。

## 验收标准

- 使用 `bizType + bizCode` 可以查询九类地图业务对象详情。
- 原有 `bizType + bizId` 调用仍可正常返回详情。
- 后台模拟弹窗首次加载不依赖数据库主键。
- 详情加载后的收藏、关联和业务操作保持可用。
- 编码查询遵守 GIS 部门数据权限和标注可见范围。
- 不新增接口路径，不修改数据库结构，不改变详情响应协议。
