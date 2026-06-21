# GIS 二期第 5 步地图关联设施查询后端设计

## 背景

GIS 二期已完成地图底座、图层数据、全要素检索、统一要素详情和地图收藏后端接口。二期需求中的“关联设施查看”要求用户在地图弹窗或检索定位后，能查看当前要素直接关联的企业、河道、排口、应急池、管网节点和绑定设备，并可继续定位关联对象。

当前用户已明确要求 GIS 二期前端地图实现由人工处理，因此本步只建设后端查询接口，不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮或弹窗相关文件。

## 目标

- 新增地图关联设施查询接口，统一通过 `bizType + bizId` 查询当前要素的直接关联设施。
- 返回源要素地图摘要，便于前端确认当前上下文。
- 返回分组后的关联要素摘要，关联项复用现有地图检索/定位字段结构。
- 覆盖二期需求中已具备数据关系的直接关联：
  - 排口关联企业、河道、同企业应急池、绑定设备。
  - 企业关联排口、应急池、绑定设备。
  - 河道关联排口、水利设施、绑定设备。
  - 管网关联排水节点、绑定设备。
  - 排水节点关联所属管网、绑定设备。
  - 监测设备关联已绑定业务对象。
- 保持数据权限边界：所有关联对象仍通过现有 Mapper 查询入口和部门数据权限过滤。

## 非目标

- 不实现前端关联设施面板、地图定位、高亮、弹窗打开或交互。
- 不实现半径周边查询，距离计算和空间索引后续单独设计。
- 不实现 `gis_topology_edge` 拓扑边维护，不推断复杂上下游。
- 不实现用户标注点关联，标注点能力尚未落地。
- 不新增独立菜单页面；本接口沿用 GIS 一张图查询权限。
- 不修改一期业务保存链路，也不恢复 `GisSpatialFeatureService`。

## 接口设计

### 查询地图关联设施

`GET /gis/map/relations`

权限：`gis:map:query`

请求参数：`GisMapRelationBo`

- `bizType`：必填，使用 `GisMapBizTypeEnum` 编码。
- `bizId`：必填，业务对象 ID。

返回：`GisMapRelationResultVo`

- `source`：源要素摘要，类型为 `GisMapSearchItemVo`。
- `groups`：关联分组列表，类型为 `List<GisMapRelationGroupVo>`。

关联分组 `GisMapRelationGroupVo` 字段：

- `relationType`：关联类型编码，例如 `ENTERPRISE`、`RIVER`、`OUTFALL`、`EMERGENCY_POOL`、`HYDRAULIC_FACILITY`、`PIPELINE`、`PIPELINE_NODE`、`MONITOR_DEVICE`。
- `relationName`：关联类型名称。
- `total`：关联项数量。
- `items`：关联项列表，类型为 `List<GisMapSearchItemVo>`。

关联项复用 `GisMapSearchItemVo` 字段：

- `featureId`、`bizType`、`bizTypeName`、`bizId`、`layerCode`、`name`、`code`、`status`、`longitude`、`latitude`、`geometryType`、`geometry`、`located`、`summary`。

## 关联规则

### 排口

- `enterpriseId` 不为空时返回所属企业。
- `riverId` 不为空时返回接入河道。
- `enterpriseId` 不为空时返回同企业应急池，作为排口周边应急资源的直接业务关联。
- 返回 `gis_device_bind` 中 `targetType = OUTFALL`、`targetId = outfallId`、`bindStatus = ENABLED` 的绑定设备。

### 企业

- 返回 `enterpriseId` 对应的排口列表。
- 返回 `enterpriseId` 对应的应急池列表。
- 返回 `gis_device_bind` 中绑定到企业的启用设备。

### 河道

- 返回 `riverId` 对应的排口列表。
- 返回 `riverId` 对应的水利设施列表。
- 返回 `gis_device_bind` 中绑定到河道的启用设备。

### 管网

- 返回 `pipelineId` 对应的排水节点列表。
- 返回 `gis_device_bind` 中绑定到管网的启用设备。

### 排水节点

- `pipelineId` 不为空时返回所属管网。
- 返回 `gis_device_bind` 中绑定到排水节点的启用设备。

### 监测设备

- 返回 `gis_device_bind` 中 `deviceId = 当前设备ID`、`bindStatus = ENABLED` 的绑定目标对象。
- 绑定目标为 `MEASURE_POINT` 时保持忽略，因为一期和当前二期尚无对应地图业务 VO。

## 错误处理

- `bizType` 不支持：抛出 `ServiceException("不支持的地图业务类型")`。
- `bizId` 为空：抛出 `ServiceException("业务对象ID不能为空")`。
- 源要素不存在或无权访问：复用要素详情接口语义，抛出 `ServiceException("地图要素不存在或无权访问")`。
- 某类关联对象不存在、被数据权限过滤或缺坐标时，不阻断接口；能查到的对象照常返回，缺坐标对象返回 `located=false`。

## 代码结构

新增：

- `domain/bo/GisMapRelationBo.java`
- `domain/vo/GisMapRelationGroupVo.java`
- `domain/vo/GisMapRelationResultVo.java`
- `test/java/org/dromara/gis/GisMapRelationPolicyTest.java`

修改：

- `controller/GisMapController.java`
- `service/IGisMapService.java`
- `service/impl/GisMapServiceImpl.java`
- `mapper/GisOutfallMapper.java`
- `mapper/GisEmergencyPoolMapper.java`
- `mapper/GisHydraulicFacilityMapper.java`
- `mapper/GisPipelineNodeMapper.java`
- `mapper/GisDeviceBindMapper.java`
- `test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- 二期台账、全局设计变更记录、GIS skill 复盘文档

## 验证策略

- 策略测试覆盖接口路径、权限、BO/VO 字段和 Service 方法签名。
- 服务测试覆盖：
  - 企业关联排口、应急池和绑定设备分组。
  - 排口关联企业、河道、同企业应急池和绑定设备分组。
  - 管网关联排水节点。
  - 监测设备反查绑定目标对象。
  - 不支持业务类型、空业务 ID 和查无源要素异常。
- 最终运行 GIS 地图相关目标测试和 `git diff --check`。
