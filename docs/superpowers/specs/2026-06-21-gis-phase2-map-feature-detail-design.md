# GIS 二期第 3 步地图要素详情接口设计

## 背景

GIS 二期第 1 步已完成地图配置、图层配置、用户图层偏好和一期 8 类业务对象图层数据接口；第 2 步已完成 `/gis/map/search` 全要素检索接口。前端地图展示和搜索定位已按用户要求转人工实现，AI 后续只处理后端地图接口、SQL、文档和后端验证。

当前人工前端仍需要一个稳定的“地图要素详情”后端接口：点击地图要素或搜索结果后，前端只持有 `bizType` 和 `bizId`，不应再按 8 类业务分别拼接后台详情接口。第 3 步收敛为后端统一详情接口，返回统一详情壳、地图定位字段、摘要字段和原始业务 VO，供人工前端弹窗直接消费。

## 目标

- 新增 `GET /gis/map/feature-detail` 后端接口。
- 入参使用 `bizType` 和 `bizId`，对应地图图层和搜索结果中的业务类型与业务 ID。
- 覆盖一期 8 类地图业务对象：企业、排口、应急池、河道、水利设施、管网、排水节点、监测设备。
- 返回统一详情结构，包含 `featureId`、`bizType`、`bizTypeName`、`bizId`、`layerCode`、`name`、`code`、`status`、坐标/geometry、`located`、`summary` 和 `detail`。
- `detail` 保留对应业务 VO 对象，字段按现有详情接口真实 VO 返回，不设计固定 `id/name/code` 摘要代替业务对象。
- 详情查询复用各业务 Mapper 的 `selectVoById`，不绕过既有数据权限 Mapper 入口。
- 缺坐标对象允许返回详情，`located=false`，前端可展示详情但不执行地图定位。
- 不修改 `nanda-gis-web` 地图展示、图层、搜索定位和高亮相关代码。

## 不在本步范围

- 不实现前端地图弹窗组件、标签页、样式或定位交互。
- 不实现关联设施拓扑、周边查询、收藏、测量、移动标注或实时监测数据区。
- 不恢复历史 `GisSpatialFeatureService` 或统一空间要素同步表。
- 不新增新的业务主数据详情字段；接口直接复用现有 VO。
- 不改变一期业务详情接口、导入导出、审计日志和数据权限策略。

## 方案比较

### 方案一：统一地图详情接口返回业务 VO

后端新增 `/gis/map/feature-detail`，根据 `bizType` 路由到对应 Mapper 查询业务 VO，再通过现有 `GisMapFeatureAssembler` 补齐地图定位和摘要字段。

优点：

- 前端地图只依赖一套详情协议，不需要理解 8 类业务详情路径差异。
- 后端复用已有 VO 和 Mapper 数据权限，不重复建一套详情模型。
- 与图层数据和搜索结果的 `bizType + bizId` 协议一致。

缺点：

- `detail` 是动态对象，前端需要按 `bizType` 选择展示字段。

### 方案二：前端分别调用 8 类业务详情接口

前端根据 `bizType` 自行映射到 `/gis/enterprise/{id}`、`/gis/outfall/{id}` 等接口。

优点：

- 后端新增代码少。

缺点：

- 前端地图要维护 8 类路由和返回结构，和图层/搜索统一协议割裂。
- 后续移动端或收藏详情会重复同一套映射。

### 方案三：先建设统一空间要素详情模型

先恢复或新建统一空间要素表，详情从空间要素读取。

优点：

- 空间模型最统一。

缺点：

- 需要处理存量同步、保存链路和一致性，不符合当前“只补后端详情接口”的边界。

推荐采用方案一。

## 后端接口设计

### 请求

```text
GET /gis/map/feature-detail
```

参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `bizType` | string | 是 | 业务类型，取值来自 `GisMapBizTypeEnum` |
| `bizId` | long | 是 | 业务对象 ID |

权限：

```text
gis:map:query
```

### 响应

新增 `GisMapFeatureDetailVo`：

| 字段 | 说明 |
| --- | --- |
| `featureId` | 地图要素 ID，格式与图层/搜索一致，例如 `ENTERPRISE:1` |
| `bizType` | 业务类型编码 |
| `bizTypeName` | 业务类型中文名称 |
| `bizId` | 业务对象 ID |
| `layerCode` | 默认图层编码 |
| `name` | 统一展示名称 |
| `code` | 统一展示编码 |
| `status` | 业务状态 |
| `longitude` | 经度 |
| `latitude` | 纬度 |
| `geometryType` | 几何类型 |
| `geometry` | 几何 JSON |
| `located` | 是否具备可定位坐标或 geometry |
| `summary` | 基础摘要，复用图层要素摘要 |
| `detail` | 原始业务 VO 对象 |

## 服务设计

`IGisMapService` 新增：

```java
GisMapFeatureDetailVo queryFeatureDetail(GisMapFeatureDetailBo bo);
```

`GisMapServiceImpl` 使用 `bizType` 分派：

- `ENTERPRISE` -> `enterpriseMapper.selectVoById(bizId)` -> `GisEnterpriseVo`
- `OUTFALL` -> `outfallMapper.selectVoById(bizId)` -> `GisOutfallVo`
- `EMERGENCY_POOL` -> `emergencyPoolMapper.selectVoById(bizId)` -> `GisEmergencyPoolVo`
- `RIVER` -> `riverMapper.selectVoById(bizId)` -> `GisRiverVo`
- `HYDRAULIC_FACILITY` -> `hydraulicFacilityMapper.selectVoById(bizId)` -> `GisHydraulicFacilityVo`
- `PIPELINE` -> `pipelineMapper.selectVoById(bizId)` -> `GisPipelineVo`
- `PIPELINE_NODE` -> `pipelineNodeMapper.selectVoById(bizId)` -> `GisPipelineNodeVo`
- `MONITOR_DEVICE` -> `monitorDeviceMapper.selectVoById(bizId)` -> `GisMonitorDeviceVo`

查询不到数据时抛出 `ServiceException("地图要素不存在或无权访问")`。`bizType` 不支持时抛出 `ServiceException("不支持的地图业务类型")`。`bizId` 为空时抛出 `ServiceException("业务对象ID不能为空")`。

## 权限和数据边界

- 入口权限沿用 `gis:map:query`。
- 业务详情查询通过各业务 Mapper 的 `selectVoById`，沿用一期已接入的数据权限注解。
- 不额外提供 `includeDisabled` 参数；详情可返回禁用对象，方便用户从搜索结果或已加载图层看到对象状态。已删除对象仍依赖业务表逻辑删除过滤。
- 不递归补全嵌套 VO 内部关联对象，避免响应体无限展开。

## 测试策略

- `GisMapFeatureDetailPolicyTest`：校验 Controller 路径、权限、BO/VO 字段和 Service 方法存在。
- `GisMapServiceImplTest`：覆盖企业详情正常返回、缺坐标返回 `located=false`、空 ID 拒绝、不支持业务类型拒绝、查询不到对象抛错。
- 目标 Maven 测试使用 JDK25 执行 `GisMapServiceImplTest,GisMapFeatureDetailPolicyTest`，并在最终回归中纳入既有地图目标测试。

## 验收口径

- `GET /gis/map/feature-detail?bizType=ENTERPRISE&bizId=1` 能返回统一详情结构和企业 VO。
- `bizType + bizId` 与图层数据、搜索结果协议一致。
- 缺坐标业务对象仍返回详情，但 `located=false`。
- 不支持的 `bizType`、空 `bizId`、查无数据均返回明确业务错误。
- 不修改前端地图代码。
