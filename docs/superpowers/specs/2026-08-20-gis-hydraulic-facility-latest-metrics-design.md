# 水利设施关联设备最新指标扩展设计

## 背景

现有水利设施详情接口已经按 `gis_device_bind` 返回关联泵站、电柜和视频设备，但设备对象中没有同时携带当前最新指标。调用方需要再次逐设备请求 latest，增加了请求次数和前端组装成本。

## 设计

设施详情接口保持原路径和权限不变：

```http
GET /gis/hydraulicFacility/{facilityId}/detail
```

三个设备分组由 `List<GisMonitorDeviceVo>` 调整为 `List<GisHydraulicFacilityDeviceVo>`，每项包含：

- `device`：完整监测设备对象；
- `metrics`：当前最新指标列表。

`metrics` 固定复用 `IGisMonitorDataLatestService.queryDeviceLatest(deviceId, null, "MINUTE")`，因此按设备启用指标配置返回完整指标列表；没有采集值的指标仍保留空值占位。

设备关系仍只查询 `gis_device_bind` 中 `target_type=HYDRAULIC_FACILITY`、对应 `target_id` 且 `bind_status=0` 的绑定；设备去重、启用状态过滤和设备类型分组规则不变。

## 取舍

不把指标字段直接追加到通用 `GisMonitorDeviceVo`，避免改变其他设备查询接口的响应契约；使用设施详情专用包装 VO 表达“设备 + 指标”聚合结果。当前不增加指标过滤参数，也不在设施详情中提供小时或日均值参数。

## 测试

- 设施详情测试断言每个设备包装对象包含对应设备和 latest 指标；
- 无指标数据时仍返回设备项及空值占位列表；
- 现有设施不存在、绑定过滤、去重、分组和 Controller 路由测试继续通过；
- 运行 `ruoyi-gis` 聚焦测试、全量测试和模块打包。

@author Liu Hao
