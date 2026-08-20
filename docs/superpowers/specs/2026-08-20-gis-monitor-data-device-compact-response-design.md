# 监测指标设备信息精简响应设计

## 背景

监测数据最新、历史、设备维度 latest、多设备 latest 和水利设施关联设备响应复用了完整 `GisMonitorDeviceVo`。该对象包含接入配置、绑定信息、坐标、安装日期、运维单位和备注等设备管理字段。指标页面实际主要使用设备编号、名称、类型、健康状态和最新采集时间；在多设备和水利设施响应中，同一设备还会同时出现在分组外层和每条指标内层，形成重复响应。

## 目标

- 新增指标场景专用精简设备 VO，只返回 `deviceId/deviceCode/deviceName/deviceType/healthStatus/lastCollectTime`。
- 后台最新和历史列表继续通过 `device` 展示设备编号和名称，但 `device` 改为精简对象。
- `/gis/monitor-data/device/{deviceId}/latest` 和 `/gis/monitor-data/device/{deviceId}/history` 的指标项不再返回 `device`。
- `/gis/monitor-data/devices/latest` 和水利设施详情只在设备分组外层返回一次精简设备对象，内层 `metrics` 不重复返回设备对象。
- 通用设备管理接口继续使用完整 `GisMonitorDeviceVo`，不改变其契约。

## 响应设计

新增 `GisMonitorDeviceBriefVo`：

```text
deviceId
deviceCode
deviceName
deviceType
healthStatus
lastCollectTime
```

`GisMonitorDataLatestVo.device` 和 `GisMonitorDataHistoryVo.device` 改为该类型，并仅在后台通用列表和写入结果需要展示设备信息时赋值。字段使用非空序列化，设备维度接口不赋值时不输出 `device`。

`GisMonitorDeviceLatestGroupVo.device`、`GisHydraulicFacilityDeviceVo.device` 改为精简类型。服务内部仍使用完整 `GisMonitorDeviceVo` 完成品牌型号指标匹配、设备类型分组和状态过滤，输出阶段再转换为精简对象。

## 兼容性

- 保留 `deviceId`、`deviceCode` 和现有指标字段。
- 后台监测数据列表依赖的 `device.deviceCode/device.deviceName` 保持不变。
- 删除的仅是指标接口中未使用的设备管理字段，以及单设备/聚合指标项中的重复设备对象。
- 企业对象和其他指标字段本轮不调整。

## 测试

- 后台 latest/history 分页断言返回精简设备对象，且关键展示字段存在。
- 单设备 latest/history 的分钟、小时、日均响应断言 `device` 为空。
- 多设备 latest 和水利设施详情断言外层设备为精简对象、内层指标不携带设备。
- 前端模型断言监测数据使用精简设备类型，设备维度 API 返回类型与真实列表/分页结构一致。
- 运行后端聚焦测试、主代码编译、前端聚焦 Vitest、触达路径类型检查和双仓库 `git diff --check`。

@author Liu Hao
