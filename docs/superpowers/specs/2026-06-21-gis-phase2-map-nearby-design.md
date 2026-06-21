# GIS 二期第 6 步地图周边设施查询后端设计

## 背景

GIS 二期已完成地图底座、图层数据、全要素检索、统一要素详情、地图收藏和直接关联设施查询后端接口。需求中仍有“按半径查询周边设施”的能力，用于地图弹窗或移动端选点后查看附近排口、节点、应急池、设备等对象。

当前用户已明确要求 GIS 二期前端地图实现由人工处理，因此本步只建设后端周边查询接口，不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮或弹窗相关文件。

## 目标

- 新增地图周边设施查询接口，支持按源要素或显式经纬度作为中心点查询附近设施。
- 返回中心点信息、半径、总数和按业务类型分组的周边结果。
- 周边结果复用地图摘要字段，并额外返回距离米数，便于前端排序展示和快速定位。
- 覆盖当前已落地且具备点坐标的业务对象：
  - 企业
  - 排口
  - 应急池
  - 河道水利设施
  - 排水节点
  - 监测设备
- 保持数据权限边界：所有候选对象仍通过现有 Mapper 查询入口和部门数据权限过滤。

## 非目标

- 不实现前端周边设施面板、地图圆形范围、高亮或定位交互。
- 不引入 PostGIS、空间索引、`gis_topology_edge` 或复杂空间分析。
- 不把河道、管网等线要素作为周边结果；它们没有稳定点坐标，线段距离计算后续单独设计。
- 不实现用户标注点周边查询，标注点能力尚未落地。
- 不实现移动端页面、离线同步或图片上传。
- 不改变已有图层数据、检索、详情、收藏和关联设施接口协议。

## 接口设计

### 查询地图周边设施

`GET /gis/map/nearby`

权限：`gis:map:query`

请求参数：`GisMapNearbyBo`

- `bizType`：可选，源业务对象类型。与 `bizId` 同时传入时，先查询源要素详情并使用源要素经纬度作为中心点。
- `bizId`：可选，源业务对象 ID。
- `longitude`：可选，中心点经度。未传源要素时必填。
- `latitude`：可选，中心点纬度。未传源要素时必填。
- `radiusMeters`：可选，半径米数；默认 500，最大 3000。
- `bizTypes`：可选，结果业务类型过滤。
- `includeDisabled`：可选，是否包含禁用数据，默认 false。
- `limit`：可选，总结果数量上限，默认 100，最大 500。

返回：`GisMapNearbyResultVo`

- `source`：源要素摘要。按显式经纬度查询时为空。
- `centerLongitude`：中心点经度。
- `centerLatitude`：中心点纬度。
- `radiusMeters`：实际查询半径。
- `total`：返回结果总数。
- `groups`：周边结果分组列表，类型为 `List<GisMapNearbyGroupVo>`。

分组 `GisMapNearbyGroupVo` 字段：

- `bizType`：业务类型编码。
- `bizTypeName`：业务类型名称。
- `count`：分组结果数量。
- `items`：周边结果列表，类型为 `List<GisMapNearbyItemVo>`。

结果项 `GisMapNearbyItemVo` 字段：

- 复用 `GisMapSearchItemVo` 的地图摘要字段：`featureId`、`bizType`、`bizId`、`layerCode`、`name`、`code`、`status`、`longitude`、`latitude`、`geometryType`、`geometry`、`located`、`summary`。
- `distanceMeters`：距离中心点的米数，保留一位小数。

## 查询规则

1. 如果传入 `bizType + bizId`，先复用 `queryFeatureDetail` 校验源要素存在和权限。
2. 源要素必须具备经纬度。河道、管网等线要素如未显式传入 `longitude + latitude`，不推导中心点，抛出参数错误。
3. 如果未传源要素，必须传入合法经纬度。
4. 只查询点要素候选集，线要素暂不参与周边结果。
5. 默认只查询启用数据；`includeDisabled=true` 时包含禁用数据。
6. 如果候选项就是源要素本身，排除自身。
7. 按距离从近到远排序，再按业务类型分组。
8. `bizTypes` 为空时查询全部支持的点要素；不支持的类型过滤掉，不作为错误。

## 错误处理

- `bizType` 不支持：复用详情接口语义，抛出 `ServiceException("不支持的地图业务类型")`。
- `bizId` 为空且只传了 `bizType`：抛出 `ServiceException("业务对象ID不能为空")`。
- 源要素不存在或无权访问：复用详情接口语义，抛出 `ServiceException("地图要素不存在或无权访问")`。
- 中心经纬度缺失：抛出 `ServiceException("周边查询中心点不能为空")`。
- 中心经纬度超出范围：抛出 `ServiceException("周边查询中心点不正确")`。
- 半径小于等于 0：使用默认 500 米；半径大于 3000：限制为 3000 米。

## 验证策略

- 策略测试覆盖接口路径、权限、BO/VO 字段和 Service 方法签名。
- 服务测试覆盖：
  - 按企业源要素查询周边排口、应急池和设备，并排除源企业自身。
  - 按显式经纬度查询并按距离排序。
  - `bizTypes` 过滤和禁用数据过滤。
  - 源要素无经纬度、中心点缺失和非法业务类型异常。
- 最终运行 GIS 地图相关目标测试和 `git diff --check`。
