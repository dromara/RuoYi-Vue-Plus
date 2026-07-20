# GIS SCJ-RTU01 HTTP 设备接入设计

## 背景

GIS 三期实时监测与预警底座已完成，现有监测数据写入统一由 `IGisMonitorDataWriteService` 承接，负责原始数据、历史数据、最新数据、设备最新采集时间和预警计算。真实设备接入文档 `SCJ-RTU01 POST JSON格式说明.md` 已提供，设备以 HTTP POST JSON 主动上报，固定请求路径为 `/data/upload`。

本次接入只实现 SCJ-RTU01 的 HTTP JSON 协议适配层，不重建监测数据模型，不绕过现有统一写入服务。

## 目标

- 提供固定路径 `POST /data/upload`，接收 SCJ-RTU01 主动上报 JSON。
- 按设备文档要求返回 `ST`、`TM`、`MARK`、`SERIAL` 响应，`MARK` 固定为 `1`，`TM` 为服务器北京时间。
- 使用 `ST` 匹配 `gis_monitor_device.device_code`，找到已登记设备。
- 使用 `gis_device_metric_config.source_field` 映射设备原始字段，例如 `Z`、`Q`、`PH`、`DO`、`BAT`、`SIGNAL`。
- 对每个可识别指标调用 `IGisMonitorDataWriteService.write(...)`，复用历史数据、最新数据和预警链路。
- 对未知设备、无指标配置或部分指标写入失败尽量返回 ACK，避免设备触发重复重发；服务端记录失败原因。

## 非目标

- 不新增独立 SCJ 业务表。
- 不新增前端页面。
- 不实现 MQTT、Modbus、WebSocket 或 TCP 私有协议监听。
- 不修改真实 GIS 一张图、Mars3D/Cesium 或地图弹窗前端代码。
- 不新增设备自动注册；设备仍需先在监测设备管理中维护。
- 不新增字段映射硬编码配置表，优先复用现有 `gis_device_metric_config.source_field`。

## 方案比较

### 方案 A：新增 SCJ-RTU01 HTTP 适配器

新增固定回调入口 `/data/upload`，协议解析后调用统一写入服务。优点是符合设备固定 URL 要求，改动面小，并保持三期监测数据口径一致。缺点是需要补充设备编号和指标来源字段配置。

### 方案 B：复用现有手工/模拟接口

继续使用 `/gis/monitor-data/manual` 或 `/simulate` 写入。优点是无需新增入口。缺点是设备文档明确 URL 固定为 `/data/upload`，不能满足真实设备接入。

### 方案 C：为 SCJ-RTU01 新增独立数据表

为所有 SCJ 字段建专表后再二次同步到监测数据。优点是原始字段归档清晰。缺点是会引入双写和口径分裂，且违背三期“协议适配器必须调用统一写入服务”的约束。

本次采用方案 A。

## 接口设计

新增控制器：

- 路径：`POST /data/upload`
- 鉴权：`@SaIgnore`
- 请求体：`Map<String, Object>` 或原始 JSON 字符串解析后的键值对象
- Content-Type：`application/json; charset=UTF-8`
- 响应：普通 JSON 对象，不使用系统 `R<T>` 包装

响应字段：

| 字段 | 来源 | 说明 |
| --- | --- | --- |
| `ST` | 请求 `ST` | 与设备上传保持一致 |
| `TM` | 服务端当前时间 | 北京时间，格式 `yyyy-MM-dd HH:mm:ss` |
| `MARK` | 固定值 | 服务端响应固定为 `1` |
| `SERIAL` | 请求 `SERIAL` | 与设备上传保持一致 |

响应不使用 `R.ok(...)`，避免设备侧无法识别系统包装结构。

## 数据映射

设备基础字段：

| 设备字段 | 系统字段 | 说明 |
| --- | --- | --- |
| `ST` | `gis_monitor_device.device_code` | 测站唯一编码 |
| `TT` | `GisMonitorDataWriteBo.collectTime` | 数据采集时间 |
| `TM` | 原始报文字段 | 通讯时间，仅保留在 rawContent |
| `TYPE` | 原始报文字段 | 测站类型，仅保留在 rawContent |
| `SERIAL` | 响应字段和备注 | 数据包流水号 |

指标字段：

- 以 `gis_device_metric_config.device_type = 设备.device_type` 查找启用指标配置。
- 以 `source_field` 匹配设备 JSON 字段名。
- `metric_code`、`metric_name`、`unit` 来自指标配置。
- `metric_value` 使用原始字段值字符串化结果。
- `sourceType` 固定为 `HTTP`。
- `rawContent` 保存完整原始 JSON。

示例配置：

| 设备类型 | 指标编码 | 指标名称 | 来源字段 | 单位 |
| --- | --- | --- | --- | --- |
| `FLOW` | `FLOW` | 总瞬时流量 | `Q` | `m3/s` |
| `FLOW` | `LEVEL` | 水位 | `Z` | `m` |
| `WATER_QUALITY` | `PH` | pH | `PH` |  |
| `WATER_QUALITY` | `DO` | 溶解氧 | `DO` | `mg/L` |
| `OTHER` | `BATTERY` | 电池电量 | `BAT` | `%` |

## 异常与 ACK 口径

- JSON 结构合法且能读取 `ST`、`SERIAL` 时，尽量返回 ACK。
- 未知设备：返回 ACK，记录失败原始数据或日志，避免设备持续重发。
- 缺少非必填传感器字段：忽略，不报错。
- 某个指标无配置：忽略该字段，不影响其他指标写入。
- 部分指标写入失败：继续处理其他指标，最终返回 ACK，并记录失败指标和原因。
- 缺少必填字段或时间格式错误：能构造响应时仍返回 ACK，同时记录解析失败；无法构造协议响应时返回明确失败 JSON。
- 重复数据由 `IGisMonitorDataWriteService` 现有重复校验处理，适配层捕获后记录，不阻断 ACK。

## 测试范围

- 设备 ACK 响应字段和时间格式。
- `ST` 按设备编号匹配设备。
- `source_field` 将 SCJ 原始字段映射为系统指标。
- 一次上报多个指标时逐项调用统一写入服务。
- 未知设备仍返回 ACK。
- 无指标配置或字段缺失不抛出协议层异常。
- 单个指标写入失败不影响其他指标和 ACK。
- 控制器返回普通 JSON，不返回 `R<T>` 包装。

## 部署与配置

上线前需要在后台配置：

1. 监测设备：`device_code` 填写设备文档中的 `ST`。
2. 设备类型：选择与指标配置一致的 `device_type`。
3. 协议类型：建议填写 `HTTP`。
4. 指标配置：为该设备类型维护 `source_field` 到 `metric_code` 的映射。
5. 网络配置：将设备服务器地址配置到后端服务可访问的域名或 IP，路径固定 `/data/upload`。

## 验收标准

- 使用文档示例 JSON 请求 `/data/upload`，响应包含同一个 `ST` 和 `SERIAL`，`MARK=1`。
- 后端能将配置过 `source_field` 的指标写入历史数据。
- 正常数据能更新最新数据和设备最新采集时间。
- 超范围数据保留历史但不覆盖最新数据，沿用现有统一写入口径。
- 未知设备不会导致设备侧无限重发，服务端可追踪失败原因。
