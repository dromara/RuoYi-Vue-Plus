# GIS 二期第 11 步地图高级筛选后端设计

## 背景

GIS 二期已完成地图图层数据、全要素检索、要素详情、收藏、关联设施、周边设施和移动标注后端能力。二期需求中仍包含“高级筛选”，要求按要素类型、所属区域、企业、河道、状态、设备健康状态和标注点状态筛选地图结果，并同步影响地图展示和结果列表。

由于 GIS 二期前端地图实现已转人工处理，本步只建设后端筛选参数和服务过滤能力，不新增前端筛选面板，不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮或弹窗相关代码。

## 目标

- 扩展 `GET /gis/map/search`，让全要素检索支持高级筛选条件。
- 扩展 `GET /gis/map/layer-data`，让地图图层数据加载支持相同筛选口径。
- 保持旧调用兼容：不传新增筛选字段时，接口行为与第 10 步一致。
- 继续复用现有部门数据权限、标注可见范围和地图要素组装逻辑。

## 范围

### 包含

- `GisMapSearchBo` 新增高级筛选字段：
  - `statuses`：通用业务状态，多选。
  - `enterpriseIds`：企业关联过滤，多选。
  - `riverIds`：河道关联过滤，多选。
  - `deviceHealthStatuses`：监测设备健康状态，多选。
  - `markerProcessStatuses`：标注处理状态，多选。
- `GisMapLayerDataBo` 新增同名高级筛选字段。
- `GisMapServiceImpl` 在搜索和图层数据路径统一应用筛选。
- 单元测试覆盖搜索筛选、图层数据筛选和旧调用兼容。
- 文档台账记录第 11 步任务状态、设计变更和验收口径。

### 不包含

- 不新增 `/gis/map/search/advanced` 独立接口。
- 不新增数据库表或字段。
- 不修改 `nanda-gis-web` 前端地图代码。
- 不做复杂区域边界、多边形空间相交或行政区划树筛选。
- 不做实时设备数据接入；设备健康状态只基于现有监测设备主数据字段过滤。
- 不调整第 10 步标注可见范围策略。

## 接口设计

### `/gis/map/search`

沿用现有 `GisMapSearchBo` 接参。新增筛选参数与已有 `keyword`、`bizTypes`、`limit`、`includeDisabled` 组合生效：

- `bizTypes` 仍负责限制参与检索的业务类型。
- `statuses` 为空时沿用现有状态逻辑；非空时只返回状态命中的业务对象。
- `includeDisabled=false` 或未传时，仍默认排除禁用数据；如果 `statuses` 显式包含禁用状态，则以 `statuses` 为准。
- `enterpriseIds` 只作用于能明确归属企业的对象：
  - 企业：按 `enterpriseId`。
  - 排口、应急池、监测设备、标注点：按 `enterpriseId`。
  - 其他业务类型无企业归属字段时不返回。
- `riverIds` 只作用于能明确归属河道的对象：
  - 河道：按 `riverId`。
  - 排口、水利设施：按 `riverId`。
  - 其他业务类型无河道归属字段时不返回。
- `deviceHealthStatuses` 只作用于监测设备。
- `markerProcessStatuses` 只作用于用户标注点。

### `/gis/map/layer-data`

沿用现有 `GisMapLayerDataBo` 接参。新增字段与 `layerCodes`、视野范围共同生效。图层数据和搜索使用同一套筛选辅助方法，避免搜索结果和地图图层结果口径分裂。

## 后端设计

### 查询对象

`GisMapSearchBo` 和 `GisMapLayerDataBo` 都增加同名字段，并补充 JavaDoc。字段类型使用 `List<String>` 或 `List<Long>`，便于 GET 请求接收多值参数并与现有 BO 风格保持一致。

### 服务过滤

在 `GisMapServiceImpl` 内新增私有筛选辅助方法，按业务对象类型分别判断：

- `matchesCommonStatus(String status, GisMapFilterCriteria criteria)`：处理通用状态。
- `matchesEnterpriseFilter(Long enterpriseId, GisMapFilterCriteria criteria)`：处理企业过滤。
- `matchesRiverFilter(Long riverId, GisMapFilterCriteria criteria)`：处理河道过滤。
- `matchesDeviceHealth(String healthStatus, GisMapFilterCriteria criteria)`：处理设备健康状态。
- `matchesMarkerProcessStatus(String processStatus, GisMapFilterCriteria criteria)`：处理标注处理状态。

本步可在 `GisMapServiceImpl` 内使用私有静态筛选条件对象承接两个 BO 的公共字段，不新增公共 API 类型，避免扩大接口面。

### 状态兼容

旧逻辑通过 `includeDisabled` 控制是否只查询启用状态。新增 `statuses` 后：

- `statuses` 为空：保持旧逻辑。
- `statuses` 非空：以 `statuses` 为最终状态集合，允许前端显式查询禁用数据。

### 标注可见范围

标注点仍先经过第 10 步的 `canAccessMarker` 可见范围判断，再应用标注处理状态、企业和通用状态筛选。不可见标注不会因为高级筛选参数命中而泄露。

## 测试设计

- `GisMapServiceImplTest` 覆盖：
  - `search` 按 `enterpriseIds` 过滤排口或应急池结果。
  - `search` 按 `deviceHealthStatuses` 只返回指定健康状态设备。
  - `search` 按 `markerProcessStatuses` 只返回指定处理状态标注。
  - `queryLayerData` 按 `statuses` 和 `enterpriseIds` 过滤地图图层要素。
  - 不传新增字段时既有搜索和图层数据行为保持不变。
- `GisMapSearchPolicyTest` 或既有策略测试覆盖：
  - 不新增 `/gis/map/search/advanced` 路由。
  - 新增 BO 字段具备 JavaDoc 和接口参数可见性。

## 验收

- 目标测试通过：`GisMapServiceImplTest,GisMapSearchPolicyTest`。
- GIS 地图相关回归通过：地图服务、检索策略、详情、收藏、关联、周边、标注可见范围相关测试。
- `git diff --check` 无空白问题。
- 二期台账、全局设计变更和 GIS skill 复盘同步更新。
