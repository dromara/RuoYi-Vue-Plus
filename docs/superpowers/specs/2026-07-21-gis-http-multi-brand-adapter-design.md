# GIS HTTP多品牌设备接入兼容设计

## 背景

SCJ-RTU01 已通过固定 `POST /data/upload` 完成真实 HTTP JSON 接入。后续如果继续按品牌新增公网接口，会带来 Nginx 转发、接口命名、协议 ACK 和测试覆盖的重复成本。本设计将 HTTP 入口稳定为一个，对内通过适配器分发不同品牌或不同 JSON 格式。

## 目标

- 保留单一 HTTP 上报入口 `POST /data/upload`，支持 Nginx 将所有 HTTP 主动上报设备转发到该入口。
- 将 SCJ-RTU01 专用解析逻辑从入口层隔离到 HTTP 设备适配器。
- 新增通用 HTTP JSON 适配器：当设备可通过报文字段匹配到 `gis_monitor_device.device_code`，且指标通过 `gis_device_metric_config.source_field` 映射时，可以不新增品牌专用接口直接入库。
- 所有适配器最终仍调用 `IGisMonitorDataWriteService`，不直接写散表。
- 设备 ACK 与业务入库结果继续解耦，除认证或明确安全风险外不因单个品牌解析或单指标写入失败阻断响应。

## 非目标

- 本轮不新增 MQTT、WebSocket、Modbus、GB28181 接入实现。
- 本轮不新增前端页面。
- 本轮不新增数据库字段；品牌识别优先使用现有 `gis_monitor_device.device_brand`、`device_code`、`protocol_type` 和报文字段。
- 本轮不实现完全配置化表达式解析。复杂私有协议后续新增 adapter 类承载。

## 方案

采用“单入口 + Dispatcher + Adapter”结构。

`GisScjRtu01DataUploadController` 保留 `/data/upload`，但依赖调整为通用 HTTP 上传门面服务。Controller 只负责接收原始请求体并返回设备 ACK。

新增 HTTP 设备上传门面服务，负责解析原始 JSON 为大小写归一化字段，按顺序选择适配器：

1. SCJ-RTU01 adapter：识别包含 `ST`、`SERIAL`、`TT` 等 SCJ 协议特征的报文，保持当前 ACK 格式和字段语义。
2. Generic JSON adapter：识别可通过设备编号字段匹配设备的普通 JSON。默认候选设备编号字段为 `ST`、`deviceCode`、`device_code`、`MN`、`stationCode`，字段统一转大写匹配；默认采集时间字段为 `TT`、`collectTime`、`collect_time`、`TM`，能解析则使用设备采集时间，不能解析才使用服务端时间；指标仍按启用的 `source_field` 映射。

适配器输出统一的协议响应 `Map<String, Object>`，并负责把指标写入 `IGisMonitorDataWriteService`。通用 JSON adapter 的 ACK 默认返回 `ST/TM/MARK/SERIAL`，其中能从请求获取的字段尽量回显，不能获取时返回服务端时间和 `MARK=1`。

## 数据流

1. 设备或 Nginx 请求 `POST /data/upload`。
2. Controller 将原始请求体交给 HTTP 上传门面服务。
3. 门面服务构建请求上下文，遍历 adapter 并选择第一个可处理者。
4. adapter 解析设备编号，匹配 `gis_monitor_device.device_code` 且 `protocol_type=HTTP` 的设备。
5. adapter 一次报文保存一条 `gis_device_raw_data`，多指标共用同一个 `raw_data_id`。
6. adapter 根据 `gis_device_metric_config.source_field` 构造 `GisMonitorDataWriteBo` 并调用统一写入服务。
7. 统一写入服务负责 history、latest、设备采集时间和预警评估。

## 错误处理

- 非法 JSON：记录失败 raw，返回保底 ACK。
- 未匹配 adapter：记录失败 raw，返回保底 ACK。
- 未知设备：记录失败 raw，返回 ACK。
- 无指标配置或无可写指标：记录失败 raw，返回 ACK。
- 部分指标失败：同一条 raw 更新为 `PARTIAL_SUCCESS`，ACK 仍成功。

## 测试

- Controller 策略测试继续约束 `/data/upload` 单入口和 `@SaIgnore`。
- 门面服务测试覆盖 SCJ 报文优先路由到 SCJ adapter。
- 通用 JSON adapter 测试覆盖非 SCJ 报文按设备编号字段和 `source_field` 写入。
- 回归测试覆盖一次报文只插一条 raw、多指标共用 `raw_data_id`、部分失败更新同一条 raw。
- 目标 Maven 测试使用 JDK 25 执行 `GisHttpDeviceUploadServiceImplTest`、`GisScjRtu01UploadServiceImplTest`、`GisPhase3ControllerPolicyTest`、`GisMonitorDataWriteServiceImplTest`。
