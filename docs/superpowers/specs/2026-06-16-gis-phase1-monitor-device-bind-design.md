# GIS 一期第 3 步监测设备与设备绑定设计

## 背景

GIS 一期第 1 步已完成企业、河道、管网基础主数据，第 2 步已完成排口、应急池、河道水利设施、排水节点关联数据。第 3 步在这些业务点位之上补齐监测设备档案和设备点位绑定关系，为二期地图查看绑定设备、三期实时监测接入预留稳定的数据基础。

## 范围

本步新增两个 `gis_` 业务表和对应后端能力：

- `gis_monitor_device`：监测设备档案，支持分页查询、列表查询、详情、新增、修改、状态修改和逻辑删除。
- `gis_device_bind`：设备点位绑定关系，支持分页查询、列表查询、详情、新增绑定、按设备查询、按业务点位查询和批量解除绑定。

本步不实现 Excel 导入导出、变更日志、导入导出日志、物联协议接入、实时数据采集、远程控制和完整数据权限隔离，这些继续留到一期第 4 至第 6 步及后续阶段。

## 数据与枚举

两张表均保留项目基础审计字段：`create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`。经纬度使用 SQL `double` 和 Java `Double`，安装时间使用 `LocalDate`，最新采集时间、绑定时间、解绑时间使用 `LocalDateTime`。

新增枚举：

- `GisDeviceTypeEnum`：流量仪、水质仪、液位计、雨量计、视频、泵站设备、闸门设备、其他。
- `GisDeviceProtocolTypeEnum`：HTTP、MQTT、Modbus、WebSocket、GB28181、其他。
- `GisDeviceHealthStatusEnum`：在线、离线、异常、故障。
- `GisDeviceBindTargetTypeEnum`：企业、排口、应急池、河道、水利设施、管网、排水节点、实测点。
- `GisDeviceBindStatusEnum`：启用、解除。

## 校验规则

设备新增和修改时执行：

- 设备编号、设备名称不能为空，设备编号在设备表内唯一。
- `device_type`、`protocol_type`、`health_status`、`status` 如填写必须匹配枚举。
- 经度和纬度必须同时填写，且范围合法。

绑定新增时执行：

- `device_id`、`target_type`、`target_id` 必填。
- `target_type`、`bind_status` 如填写必须匹配枚举。
- 同一设备与同一业务点位不可重复建立有效绑定。
- 未传 `bind_time` 时由服务层填充当前时间。

解除绑定时执行：

- `DELETE /gis/device-bind/{ids}` 只将绑定状态改为解除，并写入 `unbind_time`，不物理删除绑定历史。
- 设备删除前若存在启用绑定，禁止删除。
- 企业删除前若存在面向企业的启用设备绑定，禁止删除。

## 接口

监测设备接口沿用现有资源风格：

- `GET /gis/monitor-device/list`
- `GET /gis/monitor-device/{deviceId}`
- `POST /gis/monitor-device`
- `PUT /gis/monitor-device`
- `PUT /gis/monitor-device/status`
- `DELETE /gis/monitor-device/{deviceIds}`
- `GET /gis/monitor-device/{deviceId}/binds`

设备绑定接口：

- `GET /gis/device-bind/list`
- `GET /gis/device-bind/{bindId}`
- `POST /gis/device-bind`
- `DELETE /gis/device-bind/{bindIds}`
- `GET /gis/device-bind/by-device/{deviceId}`
- `GET /gis/device-bind/by-target?targetType=...&targetId=...`

## 验证

本步至少验证：

- 服务测试覆盖设备编号唯一、设备枚举、经纬度成对、存在启用绑定禁止删除设备、重复有效绑定禁止新增、解除绑定写入状态和解绑时间。
- 枚举策略测试覆盖所有新增枚举。
- SQL 不出现 `decimal`。
- GIS 模块主代码编译通过。
