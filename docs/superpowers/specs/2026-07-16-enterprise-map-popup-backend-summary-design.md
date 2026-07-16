# 排水户地图弹窗后端摘要补强设计

日期：2026-07-16

## 背景

排水户地图弹窗前端已按企业详情、排口、应急池、监测汇总、预警记录和操作按钮完成展示调整。现有后端已经具备地图详情 `/gis/map/feature-detail`、关联设施 `/gis/map/relations`、最新监测数据和预警记录列表能力，但企业详情摘要和企业关联设施摘要字段不足，前端只能展示空值或自行拼装。

## 目标

1. 企业地图详情 `summary` 返回 `outfallCount`、`emergencyPoolCount`，支撑弹窗信息区。
2. 企业关联排口摘要返回排口编号、排口类型、排放去向、GPS 坐标、设计排放量、当前实时流量、在线状态等前端卡片需要的字段。
3. 企业关联应急池摘要返回应急池编号、位置、总容量、可用容量、可用状态、GPS 坐标等前端卡片需要的字段。
4. 预警记录继续复用 `/gis/warning-record/list` 的 `enterpriseId`、`warningStatus`、`beginTime`、`endTime` 查询能力。
5. 监测汇总继续复用 `/gis/monitor-data/latest/list` 的 `enterpriseId`、`beginTime`、`endTime` 查询能力；地图关系摘要只做关联卡片字段补强。

## 非目标

- 不新增排水户弹窗聚合接口。
- 不改变 `/gis/map/feature-detail` 和 `/gis/map/relations` 响应结构，只补充 `summary` 字段。
- 不修改前端真实 GIS 地图目录。
- 不建设新的监测统计接口或预警聚合接口。

## 设计

### 企业详情摘要

`GisMapServiceImpl.enterpriseDetail` 在构造 `summary` 时，通过 `GisOutfallMapper.countByEnterpriseId` 和 `GisEmergencyPoolMapper.countByEnterpriseId` 补充企业排口数量和应急池数量：

- `outfallCount`
- `emergencyPoolCount`

### 企业关联排口摘要

`outfallSearchItem` 的 `summary` 增加以下字段：

- `outfallName`
- `outfallCode`
- `outfallType`
- `dischargeDestination`
- `designDischarge`
- `currentRealtimeFlow`
- `onlineStatus`

`currentRealtimeFlow` 从 `gis_monitor_data_latest` 中按 `targetType=OUTFALL`、`targetId=outfallId` 查询最近一条有数值的最新监测数据，取其 `metricValue`。`onlineStatus` 优先从排口绑定的监测设备健康状态推导：存在 `ONLINE` 设备则为 `ONLINE`；存在其他绑定设备但无在线设备则取第一台设备健康状态；没有绑定设备返回空。

### 企业关联应急池摘要

`emergencyPoolSearchItem` 的 `summary` 增加以下字段：

- `poolName`
- `poolCode`
- `address`
- `totalCapacity`
- `availableCapacity`
- `availableStatus`

### 测试

新增或扩展 `GisMapServiceImplTest`：

- 企业详情返回排口和应急池数量。
- 企业关联排口和应急池摘要包含前端卡片字段。
- 排口摘要能从最新监测数据和绑定设备推导实时流量与在线状态。

