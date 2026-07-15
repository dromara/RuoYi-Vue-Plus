# GIS 三期实时监测与预警全量底座设计

## 背景

GIS 一期已经完成企业、排口、应急池、河道、水利设施、管网、管网节点、监测设备和设备绑定等基础数据。二期已经完成地图查询、详情、关联、周边和后台地图弹窗模拟等后端能力。当前真实监测设备暂未到场，暂时无法完成 HTTP、MQTT、Modbus、视频平台和远程控制的端到端联调。

本次需求确认采用“三期全量底座”方案：先把实时监测、预警闭环、看板汇总、视频通道和远程控制指令的业务表、枚举、后端服务和接口边界实现好。设备到场后，只需要把真实采集结果接入同一套写入服务，不再重建业务模型。

## 目标

- 建立三期完整业务数据底座，覆盖设备接入配置、指标配置、采集任务、原始数据、最新数据、历史数据、状态日志、预警、通知、视频通道和控制指令。
- 在无真实设备阶段提供手工和模拟数据写入入口，支撑监测汇总、预警规则验证和后台演示。
- 后续真实协议接入统一复用监测数据写入服务，保证历史数据、最新数据、设备状态、预警计算和汇总接口的数据口径一致。
- 提供监测汇总/看板后端接口，数据来自业务表实时统计，不依赖前端硬编码。
- 预留真实采集、视频播放、云台控制和远程控制下发扩展点，但本轮不伪造已接入设备。

## 非目标

- 不实现真实 HTTP、MQTT、WebSocket、Modbus、GB28181 或第三方视频平台连接。
- 不下发真实远程控制指令，不控制泵站、闸门或应急池闸口。
- 不修改真实 GIS 一张图前端、Mars3D/Cesium 代码或 `views/gisControl/home`。
- 不建设大屏前端页面；本轮只提供后端接口和后台业务接口。
- 不引入独立时序数据库、消息队列或流处理平台。
- 不做 AI 预测、水力模型、视频智能识别或自动联动编排。

## 方案比较

### 方案 A：只做监测数据最小闭环

优点是实现快，能够先支持最新值、历史值和汇总统计。缺点是预警、视频、控制等三期后续模块仍需再次设计表结构和接口，设备到场后还会补大量底座能力。

### 方案 B：监测数据加预警闭环

优点是能覆盖最核心的“数据进入系统后产生告警和处置”链路。缺点是视频、控制、通知和采集任务仍缺少落库边界，三期整体结构不完整。

### 方案 C：三期全量底座

优点是一次性建立三期业务模型和接口边界，设备暂未接入也能通过手工/模拟数据走通业务逻辑，后续接入设备时只补协议适配层。缺点是首轮代码量较大，需要按模块分步实施和分步验收。

本次采用方案 C。

## 总体架构

三期后端按四层组织：

1. 设备与采集配置层：维护接入配置、指标配置、采集任务和视频通道。
2. 数据写入层：统一接收真实采集、手工录入、Excel 导入或模拟数据，保存原始报文、历史数据并更新最新数据。
3. 业务判定层：根据指标合法范围和预警规则计算数据状态、设备状态、预警记录和通知日志。
4. 汇总查询层：面向后台列表、历史趋势、预警处置、状态日志、控制记录和监测汇总接口提供查询。

真实设备接入后只新增协议适配器，例如 HTTP 拉取、MQTT 订阅或 Modbus 网关读取。适配器不得直接写多个业务表，必须调用统一写入服务。

## 数据模型

所有新增表继续写入 `script/sql/gis.sql`，表名使用 `gis_` 前缀，表和字段添加中文注释。除金额或高精度字段外，小数字段使用 `double`。日期时间字段使用 SQL `datetime` 和 Java `LocalDateTime`。

### 设备接入与指标配置

| 表 | 说明 | 关键约束 |
| --- | --- | --- |
| `gis_device_access_config` | 设备或平台接入配置 | `config_code` 唯一；认证配置按权限脱敏；只记录配置和测试结果，不在本轮真实连接设备 |
| `gis_device_metric_config` | 设备类型与标准指标映射 | `device_type + metric_code` 唯一；配置单位、数据类型、合法范围、是否参与预警和展示 |
| `gis_device_collect_task` | 设备采集任务 | 关联监测设备和接入配置；记录采集模式、间隔、最近结果和启用状态 |

### 监测数据

| 表 | 说明 | 关键约束 |
| --- | --- | --- |
| `gis_device_raw_data` | 原始报文或模拟输入 | 保存来源、协议、原始内容、接收时间、解析状态和错误信息 |
| `gis_monitor_data_history` | 历史监测数据 | 按设备、指标和采集时间查询；保留数据来源和原始数据 ID |
| `gis_monitor_data_latest` | 最新监测数据 | 每个设备每个指标只保留一条最新值；唯一键建议为 `device_id + metric_code` |
| `gis_device_status_log` | 设备健康状态变化日志 | 设备状态发生变化时写入；人工标记也必须留痕 |

### 预警与通知

| 表 | 说明 | 关键约束 |
| --- | --- | --- |
| `gis_warning_rule` | 预警规则 | 支持按对象、设备类型、指标、条件和等级配置；规则编号唯一 |
| `gis_warning_record` | 预警记录 | 同一规则、设备、指标在未关闭前不重复生成，只更新最近触发时间和触发次数 |
| `gis_warning_process_record` | 预警处置记录 | 接收、处置、关闭、误报等状态变化均留痕 |
| `gis_notification_log` | 通知日志 | 本轮先记录通知意图、渠道、接收人、内容和发送状态；第三方通知后续接入 |

### 视频与远程控制

| 表 | 说明 | 关键约束 |
| --- | --- | --- |
| `gis_video_channel` | 视频通道 | 关联监测设备；记录通道编码、平台类型、流地址、录像和云台能力 |
| `gis_control_command` | 远程控制指令 | 只记录指令请求、认证状态、执行状态和回执；本轮不真实下发 |

## 枚举

本轮新增枚举类和系统字典：

- `GisDeviceAccessModeEnum`：平台对接、设备直连。
- `GisDeviceAccessProtocolEnum`：HTTP、HTTPS、MQTT、WebSocket、ModbusTCP、ModbusRTU、GB28181、Other。
- `GisDeviceAuthTypeEnum`：无认证、Token、Basic、签名、证书。
- `GisDeviceCollectModeEnum`：主动拉取、被动订阅、手工录入、Excel 导入、模拟数据。
- `GisDeviceCollectResultStatusEnum`：成功、失败、部分成功、未执行。
- `GisMetricDataTypeEnum`：数值、文本、布尔、JSON。
- `GisMonitorDataStatusEnum`：正常、超标、异常、无效。
- `GisMonitorDataSourceTypeEnum`：接口采集、MQTT、WebSocket、Modbus、手工录入、Excel 导入、模拟数据。
- `GisRawDataParseStatusEnum`：成功、失败、部分成功。
- `GisWarningConditionTypeEnum`：大于、小于、区间外、连续超标、持续超标、离线、故障、数据异常。
- `GisWarningLevelEnum`：一级、二级、三级。
- `GisWarningTypeEnum`：水质超标、液位超限、流量异常、雨量异常、设备离线、设备故障、数据异常、应急池容量不足。
- `GisWarningStatusEnum`：待处置、处理中、已处置、已关闭、误报。
- `GisWarningProcessActionEnum`：接收、派发、处置、关闭、标记误报。
- `GisNotificationChannelEnum`：系统消息、短信、邮件、企业微信、钉钉。
- `GisNotificationSendStatusEnum`：待发送、发送成功、发送失败、跳过。
- `GisVideoPlatformTypeEnum`：GB28181、海康平台、大华平台、直播流、其他。
- `GisControlCommandTypeEnum`：开启、关闭、启动、停止、开度调节、复位。
- `GisControlAuthStatusEnum`：待认证、认证通过、认证失败、无需认证。
- `GisControlExecuteStatusEnum`：待执行、执行中、成功、失败、超时、撤销。

已有 `GisDeviceTypeEnum`、`GisDeviceProtocolTypeEnum`、`GisDeviceHealthStatusEnum`、`GisDeviceBindTargetTypeEnum` 继续兼容一期设备档案和绑定关系。三期接入协议枚举可以比一期设备档案协议更细，但写入设备主表时仍保持兼容。

## 后端接口

后台管理接口按 RuoYi-Plus 标准 CRUD 风格实现，路径和权限使用 `gis:*` 前缀。

### 配置与任务

- `GET /gis/device-access-config/list`
- `GET /gis/device-access-config/{id}`
- `POST /gis/device-access-config`
- `PUT /gis/device-access-config`
- `PUT /gis/device-access-config/status`
- `DELETE /gis/device-access-config/{ids}`
- `POST /gis/device-access-config/{id}/test`
- `GET /gis/device-metric-config/list`
- `GET /gis/device-metric-config/{id}`
- `POST /gis/device-metric-config`
- `PUT /gis/device-metric-config`
- `PUT /gis/device-metric-config/status`
- `DELETE /gis/device-metric-config/{ids}`
- `GET /gis/device-collect-task/list`
- `GET /gis/device-collect-task/{id}`
- `POST /gis/device-collect-task`
- `PUT /gis/device-collect-task`
- `PUT /gis/device-collect-task/status`
- `POST /gis/device-collect-task/{id}/run`

`test` 和 `run` 在本轮只记录测试/采集尝试结果，不连接真实设备。模拟运行可以写入一条原始数据和监测数据，便于验证后续链路。

### 监测数据

- `GET /gis/monitor-data/latest/list`
- `GET /gis/monitor-data/history/list`
- `GET /gis/monitor-data/history/trend`
- `POST /gis/monitor-data/history/export`
- `GET /gis/monitor-data/raw/{id}`
- `POST /gis/monitor-data/manual`
- `POST /gis/monitor-data/simulate`

`manual` 与 `simulate` 共用统一写入服务。写入流程为：校验设备与指标、保存原始数据、写历史数据、更新最新数据、更新设备最新采集时间、必要时更新设备健康状态、计算预警规则。

### 设备状态

- `GET /gis/device-status/log/list`
- `POST /gis/device-status/{deviceId}/refresh`
- `PUT /gis/device-status/{deviceId}/manual`

`refresh` 在无设备阶段根据最近监测数据时间和采集任务配置计算在线/离线，不发起真实连接。

### 预警

- `GET /gis/warning-rule/list`
- `GET /gis/warning-rule/{id}`
- `POST /gis/warning-rule`
- `PUT /gis/warning-rule`
- `PUT /gis/warning-rule/status`
- `DELETE /gis/warning-rule/{ids}`
- `GET /gis/warning-record/list`
- `GET /gis/warning-record/{id}`
- `POST /gis/warning-record/{id}/accept`
- `POST /gis/warning-record/{id}/process`
- `POST /gis/warning-record/{id}/close`
- `POST /gis/warning-record/{id}/false-positive`

处置接口必须写入 `gis_warning_process_record`，并更新 `gis_warning_record.warning_status`。

### 看板汇总

- `GET /gis/dashboard/summary`
- `GET /gis/dashboard/map-status`
- `GET /gis/dashboard/warning-level`
- `GET /gis/dashboard/warning-trend`
- `GET /gis/dashboard/device-status`
- `GET /gis/dashboard/drainage-rank`
- `GET /gis/dashboard/realtime-events`

汇总接口支持时间范围、园区、企业、设备类型和预警等级筛选。首轮排水排行优先从历史监测数据中 `FLOW` 类指标汇总，若无数据返回空列表，不造假数据。

### 视频与控制

- `GET /gis/video-channel/list`
- `GET /gis/video-channel/{id}`
- `POST /gis/video-channel`
- `PUT /gis/video-channel`
- `PUT /gis/video-channel/status`
- `DELETE /gis/video-channel/{ids}`
- `GET /gis/video-channel/{id}/play-url`
- `GET /gis/video-channel/{id}/record-url`
- `POST /gis/video-channel/{id}/ptz`
- `POST /gis/control-command/precheck`
- `POST /gis/control-command/auth`
- `POST /gis/control-command/send`
- `GET /gis/control-command/{id}`
- `GET /gis/control-command/list`
- `POST /gis/control-command/{id}/cancel`

视频播放地址本轮只返回已配置的流地址或明确的未配置提示。云台和控制发送只记录请求和失败原因，不调用真实设备。

## 核心业务规则

### 监测数据写入

1. 设备必须存在且未删除。
2. 禁用设备允许查询历史，不允许写入新的有效监测数据。
3. 指标必须在设备指标配置中存在；未配置指标可作为无效数据写入原始表，但不更新最新表。
4. 数值类型指标必须能解析为数值，并校验合法范围。
5. `collect_time` 不能为空；为空时使用服务端当前时间。
6. 同一设备、指标、采集时间、来源的重复数据不重复写历史数据。
7. 历史写入成功后，只有采集时间不早于当前最新值时才更新最新表。

### 预警触发

1. 只有启用规则参与计算。
2. 规则可以按设备、绑定对象、设备类型或指标配置适用范围。
3. 单点阈值、区间外、离线、故障和数据异常在首轮实现。
4. 连续超标和持续超标可以先通过历史数据查询实现基础判断，复杂窗口计算后续优化。
5. 同一规则、设备、指标、目标对象在未关闭或误报前不重复生成新记录，只增加触发次数和最近触发时间。
6. 生成预警时同步写通知日志，发送状态默认为待发送或跳过。

### 设备状态

1. 设备健康状态变化时更新 `gis_monitor_device.health_status`。
2. 状态变化必须写入 `gis_device_status_log`。
3. 人工标记状态必须记录操作原因。
4. 离线和故障可以按预警规则生成设备类预警。

### 数据权限

查询和写入继续沿用 GIS 现有 `dept_id` 所属园区数据权限口径。监测数据、预警、视频通道和控制指令需要能从设备或绑定对象推导 `dept_id`，新增表中优先冗余 `dept_id`、`enterprise_id`、`target_type` 和 `target_id`，便于查询过滤和汇总统计。

### 敏感信息

设备认证配置、视频流地址、控制指令参数按权限脱敏。普通列表不返回完整认证配置；详情接口也应根据权限决定是否返回明文。

## 实施拆分

为降低一次性变更风险，后续实现计划应拆成可验收任务：

1. 数据库表、枚举、字典和菜单权限 SQL。
2. 设备接入配置、指标配置和采集任务 CRUD。
3. 原始数据、历史数据、最新数据和统一写入服务。
4. 设备状态日志和人工状态标记。
5. 预警规则、预警记录和处置闭环。
6. 通知日志、视频通道和远程控制指令记录。
7. 监测汇总/看板后端接口。
8. 后端目标测试、SQL 静态检查、主代码编译和文档复盘。

## 测试策略

- 枚举测试覆盖所有新增枚举 `isValid` 和字典值。
- 服务测试覆盖监测数据写入、最新值更新、重复数据、非法指标、越界数据和禁用设备。
- 预警服务测试覆盖阈值触发、不重复生成、处置状态流转和误报关闭。
- 设备状态测试覆盖人工标记、状态变化日志和离线判断。
- 汇总服务测试覆盖设备统计、预警统计、趋势、排行和空数据返回。
- SQL 契约测试覆盖表名前缀、中文注释、索引、唯一键、`double` 口径和菜单权限。
- 最终验证使用 JDK 25 运行 `ruoyi-gis` 目标测试，并执行 `git diff --check`。

## 验收标准

- 无真实设备时，可以通过手工/模拟接口写入监测数据，并在历史数据、最新数据和汇总接口中查询到。
- 指标越界或规则命中时，可以生成预警记录，并支持接收、处置、关闭和误报。
- 设备健康状态可以人工标记或按最近采集时间刷新，状态变化有日志。
- 视频通道和控制指令可维护、可查询、可记录操作请求，但不会误报为已完成真实设备控制。
- 看板汇总接口在空数据、模拟数据和过滤条件下返回稳定结构。
- 所有新增 GIS 表、字段、枚举、权限和字典有中文注释或中文说明。
- 后续真实设备接入只需要实现协议适配器并调用统一写入服务。
